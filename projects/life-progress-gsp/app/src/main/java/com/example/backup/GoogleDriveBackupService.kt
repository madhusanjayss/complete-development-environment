package com.example.backup

import com.example.domain.BackupSerializer
import com.example.model.BackupTriggerType
import com.example.model.CloudBackupFile
import com.example.model.DriveStorageLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class DriveApiException(
    message: String,
    val isUnauthorized: Boolean = false,
    val isQuotaExceeded: Boolean = false,
    val isNotFound: Boolean = false,
    val isRetryable: Boolean = false,
    val httpCode: Int? = null
) : IOException(message) {
    class Unauthorized(message: String = "Google Drive access expired. Please reconnect your Google account.") :
        DriveApiException(message, isUnauthorized = true, httpCode = 401)

    class QuotaExceeded(message: String = "Your Google Drive storage quota is full. Free up space and try again.") :
        DriveApiException(message, isQuotaExceeded = true, httpCode = 403)

    class NotFound(message: String = "The requested backup file was not found on Google Drive.") :
        DriveApiException(message, isNotFound = true, httpCode = 404)

    class ServerError(httpCode: Int, message: String) :
        DriveApiException(message, isRetryable = true, httpCode = httpCode)

    class NetworkError(message: String) :
        DriveApiException(message, isRetryable = true)
}

data class DriveUploadMetadata(
    val fileName: String,
    val appId: String,
    val appVersion: String,
    val schemaVersion: Int,
    val backupId: String,
    val backupType: BackupTriggerType,
    val encrypted: Boolean,
    val sessionCount: Int,
    val deviceName: String,
    val createdAtMillis: Long
)

/**
 * Abstraction over Google Drive REST API v3 for testability and clean separation of concerns.
 */
interface DriveApiClient {
    suspend fun ensureVisibleBackupFolder(
        accessToken: String,
        cachedFolderId: String?
    ): String

    suspend fun listBackupFiles(
        accessToken: String,
        storageLocation: DriveStorageLocation,
        visibleFolderId: String?,
        accountEmail: String?
    ): List<CloudBackupFile>

    suspend fun uploadBackupFile(
        accessToken: String,
        metadata: DriveUploadMetadata,
        payloadBytes: ByteArray,
        storageLocation: DriveStorageLocation,
        visibleFolderId: String?,
        accountEmail: String?,
        onProgress: (Float) -> Unit
    ): CloudBackupFile

    suspend fun downloadBackupFile(
        accessToken: String,
        fileId: String,
        expectedSizeBytes: Long,
        onProgress: (Float) -> Unit
    ): String

    suspend fun deleteBackupFile(
        accessToken: String,
        fileId: String
    )
}

/**
 * Production Google Drive REST API v3 client built on OkHttp.
 *
 * Supports:
 * - Private `appDataFolder` (`drive.appdata` scope, default)
 * - Optional dedicated visible `Life Progress Backups` folder (`drive.file` scope)
 * - Multipart upload with deterministic appProperties metadata and streaming progress callbacks
 * - Streaming download with byte-level progress callbacks
 * - Automatic exponential backoff retry on HTTP 429 / 5xx and transient network I/O errors
 * - Strict hardcoded Google API endpoints (never accepts untrusted URLs)
 */
class OkHttpGoogleDriveService(
    private val httpClient: OkHttpClient = defaultDriveHttpClient()
) : DriveApiClient {

    override suspend fun ensureVisibleBackupFolder(
        accessToken: String,
        cachedFolderId: String?
    ): String = withContext(Dispatchers.IO) {
        if (!cachedFolderId.isNullOrBlank()) {
            val verifyUrl = DRIVE_FILES_URL.toHttpUrl().newBuilder()
                .addPathSegment(cachedFolderId)
                .addQueryParameter("fields", "id,trashed,mimeType")
                .build()
            val exists = runCatching {
                executeWithRetry(accessToken) {
                    Request.Builder().url(verifyUrl).get().build()
                }.use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    !obj.optBoolean("trashed", false) &&
                        obj.optString("mimeType") == FOLDER_MIME_TYPE
                }
            }.getOrDefault(false)
            if (exists) return@withContext cachedFolderId
        }

        val queryUrl = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter(
                "q",
                "name = '$VISIBLE_FOLDER_NAME' and mimeType = '$FOLDER_MIME_TYPE' and trashed = false"
            )
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("pageSize", "1")
            .build()

        val existingId = executeWithRetry(accessToken) {
            Request.Builder().url(queryUrl).get().build()
        }.use { response ->
            val root = JSONObject(response.body?.string().orEmpty())
            val files = root.optJSONArray("files") ?: JSONArray()
            if (files.length() > 0) files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() } else null
        }
        if (existingId != null) return@withContext existingId

        val createMeta = JSONObject().apply {
            put("name", VISIBLE_FOLDER_NAME)
            put("mimeType", FOLDER_MIME_TYPE)
        }
        val createUrl = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter("fields", "id")
            .build()

        executeWithRetry(accessToken) {
            val body = createMeta.toString().toRequestBody(JSON_MEDIA_TYPE)
            Request.Builder().url(createUrl).post(body).build()
        }.use { response ->
            val created = JSONObject(response.body?.string().orEmpty())
            created.optString("id").takeIf { it.isNotBlank() }
                ?: throw DriveApiException.ServerError(500, "Failed to create backup folder on Google Drive.")
        }
    }

    override suspend fun listBackupFiles(
        accessToken: String,
        storageLocation: DriveStorageLocation,
        visibleFolderId: String?,
        accountEmail: String?
    ): List<CloudBackupFile> = withContext(Dispatchers.IO) {
        val urlBuilder = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter(
                "fields",
                "files(id,name,size,createdTime,modifiedTime,appProperties,mimeType)"
            )
            .addQueryParameter("orderBy", "createdTime desc")
            .addQueryParameter("pageSize", "100")

        if (storageLocation == DriveStorageLocation.APP_DATA_FOLDER) {
            urlBuilder
                .addQueryParameter("spaces", "appDataFolder")
                .addQueryParameter("q", "trashed = false")
        } else {
            val folderId = ensureVisibleBackupFolder(accessToken, visibleFolderId)
            urlBuilder
                .addQueryParameter("spaces", "drive")
                .addQueryParameter("q", "'$folderId' in parents and trashed = false")
        }

        val listUrl = urlBuilder.build()
        val rawBody = executeWithRetry(accessToken) {
            Request.Builder().url(listUrl).get().build()
        }.use { response ->
            response.body?.string().orEmpty()
        }

        val root = JSONObject(rawBody)
        val filesArr = root.optJSONArray("files") ?: JSONArray()
        val result = mutableListOf<CloudBackupFile>()

        for (i in 0 until filesArr.length()) {
            val f = filesArr.getJSONObject(i)
            val fileId = f.optString("id")
            val name = f.optString("name")
            if (fileId.isBlank() || name.isBlank()) continue

            val appProps = f.optJSONObject("appProperties")
            val propAppId = appProps?.optString("app_id")?.takeIf { it.isNotBlank() }
            // Ignore unrelated files in the Drive folder
            val isLifeProgressFile = propAppId?.startsWith("com.aistudio.lifeprogress") == true ||
                BackupValidator.isRecognizedBackupFileName(name)
            if (!isLifeProgressFile) continue

            val sizeBytes = f.optString("size", "0").toLongOrNull() ?: f.optLong("size", 0L)
            val createdMs = appProps?.optString("created_at")?.toLongOrNull()
                ?: parseRfc3339Millis(f.optString("createdTime"))
            val modifiedMs = parseRfc3339Millis(f.optString("modifiedTime")).takeIf { it > 0L } ?: createdMs
            val schemaVersion = appProps?.optString("schema_version")?.toIntOrNull()
                ?: if (name.endsWith(".json", ignoreCase = true)) 5 else 6
            val encrypted = appProps?.optString("encrypted")?.toBooleanStrictOrNull()
                ?: name.endsWith(".lpbak", ignoreCase = true) || name.endsWith(".enc.json", ignoreCase = true)
            val appVersion = appProps?.optString("app_version")?.takeIf { it.isNotBlank() } ?: "1.0"
            val backupType = BackupTriggerType.fromKey(appProps?.optString("backup_type"))
            val sessionCount = appProps?.optString("session_count")?.toIntOrNull()
            val deviceName = appProps?.optString("device_name")?.takeIf { it.isNotBlank() }

            val (status, validationMsg) = BackupValidator.classifyDriveMetadata(
                schemaVersion = schemaVersion,
                encrypted = encrypted,
                appId = propAppId,
                sizeBytes = sizeBytes
            )

            result += CloudBackupFile(
                fileId = fileId,
                fileName = name,
                createdAtMillis = createdMs,
                modifiedAtMillis = modifiedMs,
                sizeBytes = sizeBytes,
                appVersion = appVersion,
                schemaVersion = schemaVersion,
                backupType = backupType,
                encrypted = encrypted,
                sessionCount = sessionCount,
                deviceName = deviceName,
                status = status,
                validationMessage = validationMsg,
                accountEmail = accountEmail,
                storageLocation = storageLocation
            )
        }
        result.sortedByDescending { it.createdAtMillis }
    }

    override suspend fun uploadBackupFile(
        accessToken: String,
        metadata: DriveUploadMetadata,
        payloadBytes: ByteArray,
        storageLocation: DriveStorageLocation,
        visibleFolderId: String?,
        accountEmail: String?,
        onProgress: (Float) -> Unit
    ): CloudBackupFile = withContext(Dispatchers.IO) {
        val parentId = if (storageLocation == DriveStorageLocation.APP_DATA_FOLDER) {
            "appDataFolder"
        } else {
            ensureVisibleBackupFolder(accessToken, visibleFolderId)
        }

        val driveMeta = JSONObject().apply {
            put("name", metadata.fileName)
            put("mimeType", "application/json")
            put("parents", JSONArray().put(parentId))
            put(
                "appProperties",
                JSONObject().apply {
                    put("app_id", metadata.appId)
                    put("app_version", metadata.appVersion)
                    put("schema_version", metadata.schemaVersion.toString())
                    put("backup_id", metadata.backupId)
                    put("backup_type", metadata.backupType.storageKey)
                    put("encrypted", metadata.encrypted.toString())
                    put("session_count", metadata.sessionCount.toString())
                    put("device_name", metadata.deviceName.take(64))
                    put("created_at", metadata.createdAtMillis.toString())
                }
            )
        }

        val boundary = "lp_boundary_${UUID.randomUUID().toString().replace("-", "")}"
        val uploadUrl = DRIVE_UPLOAD_URL.toHttpUrl().newBuilder()
            .addQueryParameter("uploadType", "multipart")
            .addQueryParameter("fields", "id,name,size,createdTime,modifiedTime,appProperties")
            .build()

        val responseJson = executeWithRetry(accessToken) {
            val multipartBody = ProgressMultipartBackupBody(
                boundary = boundary,
                metadataJson = driveMeta.toString(),
                payloadBytes = payloadBytes,
                onProgress = onProgress
            )
            Request.Builder()
                .url(uploadUrl)
                .post(multipartBody)
                .build()
        }.use { response ->
            JSONObject(response.body?.string().orEmpty())
        }

        onProgress(1f)
        val fileId = responseJson.optString("id")
        val uploadedSize = responseJson.optString("size").toLongOrNull() ?: payloadBytes.size.toLong()
        val (status, validationMsg) = BackupValidator.classifyDriveMetadata(
            schemaVersion = metadata.schemaVersion,
            encrypted = metadata.encrypted,
            appId = metadata.appId,
            sizeBytes = uploadedSize
        )

        CloudBackupFile(
            fileId = fileId,
            fileName = responseJson.optString("name", metadata.fileName),
            createdAtMillis = metadata.createdAtMillis,
            modifiedAtMillis = metadata.createdAtMillis,
            sizeBytes = uploadedSize,
            appVersion = metadata.appVersion,
            schemaVersion = metadata.schemaVersion,
            backupType = metadata.backupType,
            encrypted = metadata.encrypted,
            sessionCount = metadata.sessionCount,
            deviceName = metadata.deviceName,
            status = status,
            validationMessage = validationMsg,
            accountEmail = accountEmail,
            storageLocation = storageLocation
        )
    }

    override suspend fun downloadBackupFile(
        accessToken: String,
        fileId: String,
        expectedSizeBytes: Long,
        onProgress: (Float) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val downloadUrl = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addPathSegment(fileId)
            .addQueryParameter("alt", "media")
            .build()

        executeWithRetry(accessToken) {
            Request.Builder().url(downloadUrl).get().build()
        }.use { response ->
            val body = response.body
                ?: throw DriveApiException.ServerError(500, "Downloaded backup file had an empty body.")
            val totalBytes = body.contentLength().takeIf { it > 0L } ?: expectedSizeBytes.coerceAtLeast(1L)
            val buffer = ByteArray(8 * 1024)
            val out = ByteArrayOutputStream()
            var downloaded = 0L
            body.byteStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    out.write(buffer, 0, read)
                    downloaded += read
                    onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
            }
            onProgress(1f)
            String(out.toByteArray(), StandardCharsets.UTF_8)
        }
    }

    override suspend fun deleteBackupFile(
        accessToken: String,
        fileId: String
    ) = withContext(Dispatchers.IO) {
        val deleteUrl = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addPathSegment(fileId)
            .build()

        executeWithRetry(accessToken) {
            Request.Builder().url(deleteUrl).delete().build()
        }.close()
    }

    private suspend fun executeWithRetry(
        accessToken: String,
        maxRetries: Int = 3,
        requestFactory: () -> Request
    ): okhttp3.Response {
        var attempt = 0
        var backoffMs = 600L
        var lastError: Exception? = null

        while (attempt <= maxRetries) {
            try {
                val request = requestFactory()
                    .newBuilder()
                    .header("Authorization", "Bearer $accessToken")
                    .build()

                val response = httpClient.newCall(request).execute()
                if (response.isSuccessful) {
                    return response
                }

                val code = response.code
                val errBody = response.body?.string().orEmpty()
                response.close()

                when (code) {
                    401 -> throw DriveApiException.Unauthorized()
                    403 -> {
                        if (errBody.contains("storageQuotaExceeded", ignoreCase = true) ||
                            errBody.contains("quotaExceeded", ignoreCase = true)
                        ) {
                            throw DriveApiException.QuotaExceeded()
                        }
                        if (errBody.contains("rateLimitExceeded", ignoreCase = true) ||
                            errBody.contains("userRateLimitExceeded", ignoreCase = true)
                        ) {
                            throw DriveApiException.ServerError(403, "Google Drive rate limit reached. Retrying...")
                        }
                        throw DriveApiException.Unauthorized(
                            "Google Drive permission was denied. Please reconnect your account."
                        )
                    }
                    404 -> throw DriveApiException.NotFound()
                    429, in 500..599 -> {
                        throw DriveApiException.ServerError(
                            code,
                            "Google Drive service temporarily unavailable (HTTP $code)."
                        )
                    }
                    else -> {
                        throw DriveApiException.ServerError(
                            code,
                            "Google Drive request failed (HTTP $code)."
                        )
                    }
                }
            } catch (e: DriveApiException) {
                lastError = e
                if (!e.isRetryable || attempt >= maxRetries) throw e
            } catch (e: IOException) {
                lastError = DriveApiException.NetworkError(
                    "Network error while communicating with Google Drive. Check your internet connection."
                )
                if (attempt >= maxRetries) throw lastError
            }

            delay(backoffMs)
            backoffMs *= 2
            attempt++
        }

        throw lastError ?: DriveApiException.NetworkError("Google Drive request failed.")
    }

    private fun parseRfc3339Millis(value: String?): Long {
        if (value.isNullOrBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(value)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }

    companion object {
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        const val VISIBLE_FOLDER_NAME = "Life Progress Backups"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun buildBackupFileName(timestampMillis: Long, encrypted: Boolean): String {
            val stamp = SimpleDateFormat("yyyy_MM_dd_HHmmss", Locale.US).format(Date(timestampMillis))
            val ext = if (encrypted) "lpbak" else "json"
            return "life_progress_backup_${stamp}.$ext"
        }

        fun defaultDriveHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}

private class ProgressMultipartBackupBody(
    private val boundary: String,
    metadataJson: String,
    private val payloadBytes: ByteArray,
    private val onProgress: (Float) -> Unit
) : RequestBody() {

    private val prefixBytes: ByteArray = buildString {
        append("--").append(boundary).append("\r\n")
        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        append(metadataJson).append("\r\n")
        append("--").append(boundary).append("\r\n")
        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
    }.toByteArray(StandardCharsets.UTF_8)

    private val suffixBytes: ByteArray = "\r\n--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8)

    override fun contentType(): MediaType = "multipart/related; boundary=$boundary".toMediaType()

    override fun contentLength(): Long =
        prefixBytes.size.toLong() + payloadBytes.size.toLong() + suffixBytes.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        val total = contentLength().coerceAtLeast(1L)
        var written = 0L

        sink.write(prefixBytes)
        written += prefixBytes.size
        onProgress((written.toFloat() / total.toFloat()).coerceIn(0f, 0.99f))

        val chunkSize = 8 * 1024
        var offset = 0
        while (offset < payloadBytes.size) {
            val len = minOf(chunkSize, payloadBytes.size - offset)
            sink.write(payloadBytes, offset, len)
            offset += len
            written += len
            onProgress((written.toFloat() / total.toFloat()).coerceIn(0f, 0.99f))
        }

        sink.write(suffixBytes)
        sink.flush()
    }
}
