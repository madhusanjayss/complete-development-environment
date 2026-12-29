package com.example.backup

import com.example.domain.BackupSerializer
import com.example.domain.ParsedBackup
import com.example.model.CloudBackupStatus
import org.json.JSONObject

sealed interface BackupValidationResult {
    data class Valid(
        val parsed: ParsedBackup,
        val isLegacy: Boolean
    ) : BackupValidationResult

    data class EncryptedRequiresPassphrase(
        val metadata: EncryptedEnvelopeMetadata
    ) : BackupValidationResult

    data class UnsupportedVersion(
        val foundVersion: Int,
        val maxSupportedVersion: Int,
        val reason: String
    ) : BackupValidationResult

    data class Corrupted(
        val reason: String
    ) : BackupValidationResult
}

/**
 * Validates backup files (encrypted envelopes, v6 canonical JSON, legacy v1–v5 JSON, and CSV)
 * before any restore operation touches the local Room database.
 */
object BackupValidator {

    private const val BACKUP_FILENAME_PREFIX = "life_progress_backup_"

    fun isRecognizedBackupFileName(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.startsWith(BACKUP_FILENAME_PREFIX) &&
            (lower.endsWith(".json") || lower.endsWith(".lpbak") || lower.endsWith(".enc.json"))
    }

    fun inspectRawBackup(rawContent: String, passphrase: String? = null): BackupValidationResult {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return BackupValidationResult.Corrupted("Backup file is empty.")
        }

        // Case 1: AES-256-GCM Encrypted Envelope
        if (BackupEncryptionManager.isEncryptedEnvelope(trimmed)) {
            val meta = BackupEncryptionManager.peekEnvelopeMetadata(trimmed)
                ?: return BackupValidationResult.Corrupted("Encrypted backup header is unreadable.")

            if (meta.schemaVersion > BackupSerializer.CURRENT_SCHEMA_VERSION) {
                return BackupValidationResult.UnsupportedVersion(
                    foundVersion = meta.schemaVersion,
                    maxSupportedVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
                    reason = "Backup schema v${meta.schemaVersion} requires a newer version of Life Progress."
                )
            }
            if (passphrase.isNullOrBlank()) {
                return BackupValidationResult.EncryptedRequiresPassphrase(meta)
            }

            val decrypted = BackupEncryptionManager.decryptBackupEnvelope(trimmed, passphrase)
            val plainJson = decrypted.getOrElse { err ->
                return BackupValidationResult.Corrupted(
                    err.message ?: "Unable to decrypt backup with the provided passphrase."
                )
            }
            return validatePlainContent(plainJson)
        }

        // Case 2: Unencrypted JSON or CSV
        return validatePlainContent(trimmed)
    }

    fun validatePlainContent(plainContent: String): BackupValidationResult {
        val trimmed = plainContent.trim()
        if (trimmed.startsWith("{")) {
            val quickCheck = runCatching {
                val obj = JSONObject(trimmed)
                val schemaVersion = obj.optInt("schema_version", 1)
                if (schemaVersion > BackupSerializer.CURRENT_SCHEMA_VERSION) {
                    return BackupValidationResult.UnsupportedVersion(
                        foundVersion = schemaVersion,
                        maxSupportedVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
                        reason = "Backup schema v$schemaVersion is newer than supported v${BackupSerializer.CURRENT_SCHEMA_VERSION}."
                    )
                }
            }
            if (quickCheck.isFailure) {
                return BackupValidationResult.Corrupted("Invalid JSON syntax in backup file.")
            }
        }

        val parsedResult = BackupSerializer.parseBackup(trimmed)
        return parsedResult.fold(
            onSuccess = { parsed ->
                val isLegacy = parsed.schemaVersion < BackupSerializer.CURRENT_SCHEMA_VERSION
                BackupValidationResult.Valid(parsed = parsed, isLegacy = isLegacy)
            },
            onFailure = { err ->
                val msg = err.message ?: "Backup validation failed."
                if (msg.contains("newer than supported", ignoreCase = true)) {
                    BackupValidationResult.UnsupportedVersion(
                        foundVersion = BackupSerializer.CURRENT_SCHEMA_VERSION + 1,
                        maxSupportedVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
                        reason = msg
                    )
                } else {
                    BackupValidationResult.Corrupted(msg)
                }
            }
        )
    }

    fun classifyDriveMetadata(
        schemaVersion: Int,
        encrypted: Boolean,
        appId: String?,
        sizeBytes: Long
    ): Pair<CloudBackupStatus, String?> {
        if (sizeBytes <= 0L) {
            return CloudBackupStatus.CORRUPTED to "Backup file is empty (0 bytes)."
        }
        if (!appId.isNullOrBlank() &&
            appId != BackupSerializer.APP_IDENTIFIER &&
            !appId.startsWith("com.aistudio.lifeprogress")
        ) {
            return CloudBackupStatus.CORRUPTED to "Backup belongs to another app."
        }
        if (schemaVersion > BackupSerializer.CURRENT_SCHEMA_VERSION) {
            return CloudBackupStatus.UNSUPPORTED_VERSION to
                "Created by a newer version of Life Progress (schema v$schemaVersion)."
        }
        if (encrypted) {
            return CloudBackupStatus.ENCRYPTED to "AES-256-GCM encrypted backup"
        }
        if (schemaVersion < BackupSerializer.CURRENT_SCHEMA_VERSION) {
            return CloudBackupStatus.LEGACY to "Compatible legacy backup (schema v$schemaVersion)"
        }
        return CloudBackupStatus.VALID to "Verified schema v$schemaVersion backup"
    }
}
