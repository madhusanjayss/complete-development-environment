package com.example.backup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.data.SettingsDataStore
import com.example.model.BackupTriggerType
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Unencrypted envelope header metadata that allows backup discovery, history display,
 * and compatibility checks before the user enters their recovery passphrase.
 */
data class EncryptedEnvelopeMetadata(
    val envelopeVersion: Int,
    val appId: String,
    val appVersion: String,
    val schemaVersion: Int,
    val backupId: String,
    val backupType: BackupTriggerType,
    val createdAtMillis: Long,
    val sessionCount: Int?,
    val totalRecordCount: Int?,
    val deviceName: String?,
    val payloadSha256: String?
)

/**
 * Portable AES-256-GCM authenticated encryption engine for cloud backups.
 *
 * Security design:
 * - Derives a unique 256-bit key per backup via PBKDF2WithHmacSHA256 (120,000 iterations, random 16-byte salt).
 * - Encrypts the canonical JSON payload with AES/GCM/NoPadding (random 12-byte IV, 128-bit auth tag).
 * - Binds envelope header metadata via GCM Additional Authenticated Data (AAD) to prevent header tampering.
 * - Uses a self-contained RFC-4648 Base64 codec so it runs identically on API 24+ and JVM unit tests.
 */
object BackupEncryptionManager {

    const val ENVELOPE_TYPE = "life_progress_encrypted_backup"
    const val ENVELOPE_VERSION = 1
    const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val KDF_ITERATIONS = 120_000
    const val KEY_BITS = 256
    const val SALT_BYTES = 16
    const val IV_BYTES = 12
    const val GCM_TAG_BITS = 128
    const val MIN_PASSPHRASE_LENGTH = 6

    private val secureRandom = SecureRandom()

    fun validatePassphrase(passphrase: String): String? {
        if (passphrase.isBlank()) return "Please enter a backup recovery passphrase."
        if (passphrase.length < MIN_PASSPHRASE_LENGTH) {
            return "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }
        if (passphrase.length > 128) {
            return "Passphrase must be 128 characters or fewer."
        }
        return null
    }

    fun computeSha256Hex(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(content.toByteArray(StandardCharsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_CHARS[v ushr 4])
            sb.append(HEX_CHARS[v and 0x0F])
        }
        return sb.toString()
    }

    fun isEncryptedEnvelope(rawContent: String): Boolean {
        val trimmed = rawContent.trim()
        if (!trimmed.startsWith("{")) return false
        return runCatching {
            val obj = JSONObject(trimmed)
            obj.optString("envelope_type") == ENVELOPE_TYPE
        }.getOrDefault(false)
    }

    fun peekEnvelopeMetadata(rawContent: String): EncryptedEnvelopeMetadata? {
        val trimmed = rawContent.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            if (obj.optString("envelope_type") != ENVELOPE_TYPE) return null
            EncryptedEnvelopeMetadata(
                envelopeVersion = obj.optInt("envelope_version", 1),
                appId = obj.optString("app_id", ""),
                appVersion = obj.optString("app_version", "1.0"),
                schemaVersion = obj.optInt("schema_version", 6),
                backupId = obj.optString("backup_id", ""),
                backupType = BackupTriggerType.fromKey(obj.optString("backup_type", "MANUAL")),
                createdAtMillis = obj.optLong("created_at", 0L),
                sessionCount = if (obj.has("session_count") && !obj.isNull("session_count")) obj.optInt("session_count") else null,
                totalRecordCount = if (obj.has("total_record_count") && !obj.isNull("total_record_count")) obj.optInt("total_record_count") else null,
                deviceName = obj.optString("device_name").takeIf { it.isNotBlank() },
                payloadSha256 = obj.optString("plaintext_sha256").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    fun encryptBackupJson(
        plainJson: String,
        passphrase: String,
        appId: String,
        appVersion: String,
        schemaVersion: Int,
        backupId: String,
        backupType: BackupTriggerType,
        createdAtMillis: Long,
        sessionCount: Int,
        totalRecordCount: Int,
        deviceName: String
    ): String {
        val validationError = validatePassphrase(passphrase)
        require(validationError == null) { validationError ?: "Invalid passphrase." }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveKey(passphrase, salt, KDF_ITERATIONS)
        val aad = buildAad(appId, schemaVersion, createdAtMillis, backupId)

        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))

        val plaintextSha256 = computeSha256Hex(plainJson)

        val envelope = JSONObject().apply {
            put("envelope_type", ENVELOPE_TYPE)
            put("envelope_version", ENVELOPE_VERSION)
            put("cipher", CIPHER_TRANSFORMATION)
            put("kdf", KDF_ALGORITHM)
            put("kdf_iterations", KDF_ITERATIONS)
            put("app_id", appId)
            put("app_version", appVersion)
            put("schema_version", schemaVersion)
            put("backup_id", backupId)
            put("backup_type", backupType.storageKey)
            put("created_at", createdAtMillis)
            put("session_count", sessionCount)
            put("total_record_count", totalRecordCount)
            put("device_name", deviceName)
            put("plaintext_sha256", plaintextSha256)
            put("salt_b64", Base64Codec.encode(salt))
            put("iv_b64", Base64Codec.encode(iv))
            put("ciphertext_b64", Base64Codec.encode(ciphertext))
        }
        return envelope.toString()
    }

    fun decryptBackupEnvelope(
        envelopeJson: String,
        passphrase: String
    ): Result<String> = runCatching {
        if (passphrase.isBlank()) {
            throw IllegalArgumentException("Recovery passphrase is required to decrypt this backup.")
        }
        val obj = JSONObject(envelopeJson.trim())
        if (obj.optString("envelope_type") != ENVELOPE_TYPE) {
            throw IllegalArgumentException("File is not a recognized encrypted backup envelope.")
        }
        val envelopeVersion = obj.optInt("envelope_version", 1)
        if (envelopeVersion > ENVELOPE_VERSION) {
            throw IllegalArgumentException("This encrypted backup requires a newer version of Life Progress.")
        }

        val iterations = obj.optInt("kdf_iterations", KDF_ITERATIONS).coerceIn(10_000, 600_000)
        val salt = Base64Codec.decode(obj.getString("salt_b64"))
        val iv = Base64Codec.decode(obj.getString("iv_b64"))
        val ciphertext = Base64Codec.decode(obj.getString("ciphertext_b64"))
        if (salt.size < 8 || iv.size != IV_BYTES || ciphertext.size < 16) {
            throw IllegalArgumentException("Encrypted backup structure is corrupted or truncated.")
        }

        val appId = obj.optString("app_id", "")
        val schemaVersion = obj.optInt("schema_version", 6)
        val createdAtMillis = obj.optLong("created_at", 0L)
        val backupId = obj.optString("backup_id", "")
        val aad = buildAad(appId, schemaVersion, createdAtMillis, backupId)

        val key = deriveKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val plainBytes = try {
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw SecurityException("Incorrect recovery passphrase or tampered backup file.")
        }

        val plainJson = String(plainBytes, StandardCharsets.UTF_8)
        val expectedSha = obj.optString("plaintext_sha256", "")
        if (expectedSha.isNotBlank()) {
            val actualSha = computeSha256Hex(plainJson)
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                throw SecurityException("Backup integrity check failed after decryption.")
            }
        }
        plainJson
    }

    private fun buildAad(
        appId: String,
        schemaVersion: Int,
        createdAtMillis: Long,
        backupId: String
    ): ByteArray {
        return "$ENVELOPE_TYPE|$ENVELOPE_VERSION|$appId|$schemaVersion|$createdAtMillis|$backupId"
            .toByteArray(StandardCharsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        try {
            val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
            val keyBytes = factory.generateSecret(spec).encoded
            return SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private val HEX_CHARS = "0123456789abcdef".toCharArray()
}

/**
 * Wraps and unwraps the user's backup recovery passphrase using a hardware-backed
 * AndroidKeyStore AES-256-GCM key so scheduled background backups can run encrypted
 * without ever storing the plaintext passphrase on disk.
 */
class AndroidKeyStorePassphraseVault(
    private val settingsDataStore: SettingsDataStore
) {
    private val keyAlias = "life_progress_backup_passphrase_key_v1"

    suspend fun savePassphrase(passphrase: String): Result<Unit> = runCatching {
        val err = BackupEncryptionManager.validatePassphrase(passphrase)
        require(err == null) { err ?: "Invalid passphrase." }

        val key = getOrCreateKeyStoreKey()
        val cipher = Cipher.getInstance(BackupEncryptionManager.CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(passphrase.toByteArray(StandardCharsets.UTF_8))

        settingsDataStore.saveWrappedPassphrase(
            ciphertextB64 = Base64Codec.encode(ciphertext),
            ivB64 = Base64Codec.encode(iv)
        )
    }

    suspend fun loadPassphrase(): String? {
        val wrapped = settingsDataStore.getWrappedPassphrase() ?: return null
        return runCatching {
            val key = getExistingKeyStoreKey() ?: return null
            val ciphertext = Base64Codec.decode(wrapped.first)
            val iv = Base64Codec.decode(wrapped.second)
            val cipher = Cipher.getInstance(BackupEncryptionManager.CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(BackupEncryptionManager.GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    suspend fun clearPassphrase() {
        settingsDataStore.clearWrappedPassphrase()
    }

    private fun getExistingKeyStoreKey(): SecretKey? {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
    }

    private fun getOrCreateKeyStoreKey(): SecretKey {
        getExistingKeyStoreKey()?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}

/**
 * Pure-Kotlin RFC-4648 Base64 codec (no line breaks) compatible with Android API 24+ and JVM unit tests.
 */
internal object Base64Codec {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val DECODE_TABLE = IntArray(128) { -1 }.apply {
        for (i in ALPHABET.indices) this[ALPHABET[i].code] = i
    }

    fun encode(data: ByteArray): String {
        if (data.isEmpty()) return ""
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i++].toInt() and 0xFF
            val hasB1 = i < data.size
            val b1 = if (hasB1) data[i++].toInt() and 0xFF else 0
            val hasB2 = i < data.size
            val b2 = if (hasB2) data[i++].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(ALPHABET[(triple ushr 18) and 0x3F])
            out.append(ALPHABET[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) ALPHABET[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) ALPHABET[triple and 0x3F] else '=')
        }
        return out.toString()
    }

    fun decode(input: String): ByteArray {
        val cleaned = input.filterNot { it.isWhitespace() }
        if (cleaned.isEmpty()) return ByteArray(0)
        require(cleaned.length % 4 == 0) { "Invalid Base64 length." }
        val padding = when {
            cleaned.endsWith("==") -> 2
            cleaned.endsWith("=") -> 1
            else -> 0
        }
        val outLen = (cleaned.length / 4) * 3 - padding
        val out = ByteArray(outLen)
        var outIdx = 0
        var i = 0
        while (i < cleaned.length) {
            val c0 = decodeChar(cleaned[i])
            val c1 = decodeChar(cleaned[i + 1])
            val c2 = if (cleaned[i + 2] == '=') 0 else decodeChar(cleaned[i + 2])
            val c3 = if (cleaned[i + 3] == '=') 0 else decodeChar(cleaned[i + 3])
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (outIdx < outLen) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            if (outIdx < outLen) out[outIdx++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun decodeChar(c: Char): Int {
        val code = c.code
        if (code >= 128 || DECODE_TABLE[code] < 0) {
            throw IllegalArgumentException("Invalid Base64 character.")
        }
        return DECODE_TABLE[code]
    }
}
