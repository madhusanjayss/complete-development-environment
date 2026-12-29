package com.example.backup

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.AppDatabase
import com.example.data.SessionRepository
import com.example.data.SettingsDataStore
import com.example.domain.BackupSerializer
import com.example.model.BackupConflictDirection
import com.example.model.BackupConflictInfo
import com.example.model.BackupDiscoveryResult
import com.example.model.BackupFrequency
import com.example.model.BackupTriggerType
import com.example.model.CloudBackupFile
import com.example.model.CloudBackupSettings
import com.example.model.DriveStorageLocation
import com.example.model.GoogleAccountInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

sealed interface BackupRunOutcome {
    data class Success(
        val uploadedFile: CloudBackupFile,
        val prunedOldCount: Int
    ) : BackupRunOutcome

    data class ConflictDetected(
        val conflict: BackupConflictInfo
    ) : BackupRunOutcome

    data class NeedsReauth(val message: String) : BackupRunOutcome
    data class PassphraseRequired(val message: String) : BackupRunOutcome
    data class Error(
        val message: String,
        val isOffline: Boolean = false,
        val isRetryable: Boolean = false
    ) : BackupRunOutcome
}

sealed interface RestoreRunOutcome {
    data class Success(val summary: RestoreSummary) : RestoreRunOutcome
    data class NeedsReauth(val message: String) : RestoreRunOutcome
    data class PassphraseRequired(val file: CloudBackupFile, val message: String) : RestoreRunOutcome
    data class Error(val message: String, val isOffline: Boolean = false) : RestoreRunOutcome
}

/**
 * Central orchestrator for Google Drive authentication, backup discovery, encrypted snapshot upload,
 * atomic restoration, retention cleanup, and WorkManager scheduling.
 */
class BackupRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val authManager: GoogleAuthManager,
    private val driveService: DriveApiClient,
    private val restoreManager: BackupRestoreManager,
    private val passphraseVault: AndroidKeyStorePassphraseVault,
    private val scheduler: BackupScheduler
) {
    val googleAccount: Flow<GoogleAccountInfo> = settingsDataStore.googleAccountFlow
    val cloudBackupSettings: Flow<CloudBackupSettings> = settingsDataStore.cloudBackupSettingsFlow

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun getAppVersionName(): String {
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        }.getOrDefault("1.0")
    }

    // --- Authentication ---

    suspend fun startGoogleSignIn(
        storageLocation: DriveStorageLocation? = null,
        activityContext: Context? = null,
        forceAccountSelection: Boolean = false
    ): GoogleAuthOutcome {
        val loc = storageLocation ?: settingsDataStore.googleAccountFlow.first().storageLocation
        return authManager.authorizeInteractive(
            storageLocation = loc,
            activityContext = activityContext,
            forceAccountSelection = forceAccountSelection
        )
    }

    suspend fun completeGoogleSignIn(
        intentData: Intent?,
        storageLocation: DriveStorageLocation? = null
    ): GoogleAuthOutcome {
        val loc = storageLocation ?: settingsDataStore.googleAccountFlow.first().storageLocation
        return authManager.handleAuthorizationIntentResult(intentData, loc)
    }

    suspend fun disconnectGoogleAccount() {
        scheduler.cancelScheduledBackups()
        authManager.disconnect()
    }

    // --- Discovery & Listing ---

    suspend fun discoverCloudBackups(
        explicitAccessToken: String? = null
    ): Result<BackupDiscoveryResult> = withContext(Dispatchers.IO) {
        if (!isNetworkConnected()) {
            return@withContext Result.failure(DriveApiException.NetworkError("You appear to be offline. Connect to the internet to check Google Drive backups."))
        }
        val account = settingsDataStore.googleAccountFlow.first()
        if (!account.isConnected && explicitAccessToken.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Google Drive is not connected."))
        }
        val token = explicitAccessToken ?: authManager.acquireAccessTokenSilently(account.storageLocation)
            .getOrElse { return@withContext Result.failure(it) }

        val cloudSettings = settingsDataStore.cloudBackupSettingsFlow.first()
        val localSessionCount = database.sessionDao().getAllSessionsOnce().size

        runCatching {
            var folderId = account.visibleFolderId
            if (account.storageLocation == DriveStorageLocation.VISIBLE_BACKUP_FOLDER && folderId.isNullOrBlank()) {
                folderId = driveService.ensureVisibleBackupFolder(token, null)
                settingsDataStore.setDriveStorageLocation(account.storageLocation, folderId)
            }

            val rawFiles = driveService.listBackupFiles(
                accessToken = token,
                storageLocation = account.storageLocation,
                visibleFolderId = folderId,
                accountEmail = account.email
            )

            val annotated = rawFiles.map { file ->
                val isNewer = file.createdAtMillis > cloudSettings.localDataModifiedAtMillis + 60_000L
                file.copy(isNewerThanLocal = isNewer)
            }
            val latestValid = annotated.firstOrNull { it.isRestorable }

            BackupDiscoveryResult(
                accountEmail = account.email,
                backups = annotated,
                latestValidBackup = latestValid,
                localDataModifiedAtMillis = cloudSettings.localDataModifiedAtMillis,
                localSessionCount = localSessionCount
            )
        }.onFailure { err ->
            if (err is DriveApiException && err.isUnauthorized) {
                settingsDataStore.setGoogleNeedsReauth(true)
            }
        }
    }

    // --- Upload & Retention ---

    suspend fun performBackup(
        triggerType: BackupTriggerType,
        explicitPassphrase: String? = null,
        forceOverwriteNewerCloud: Boolean = false,
        onProgress: (stage: String, fraction: Float?) -> Unit = { _, _ -> }
    ): BackupRunOutcome = withContext(Dispatchers.IO) {
        if (!isNetworkConnected()) {
            return@withContext BackupRunOutcome.Error(
                message = "No internet connection. Your backup will retry once you are back online.",
                isOffline = true,
                isRetryable = true
            )
        }

        val account = settingsDataStore.googleAccountFlow.first()
        if (!account.isConnected) {
            return@withContext BackupRunOutcome.Error("Connect a Google account first to back up to Google Drive.")
        }

        val cloudSettings = settingsDataStore.cloudBackupSettingsFlow.first()
        val encryptionEnabled = cloudSettings.encryptionEnabled
        val effectivePassphrase: String? = if (encryptionEnabled) {
            val candidate = explicitPassphrase?.takeIf { it.isNotBlank() } ?: passphraseVault.loadPassphrase()
            if (candidate.isNullOrBlank()) {
                return@withContext BackupRunOutcome.PassphraseRequired(
                    "Set a backup recovery passphrase to encrypt your Google Drive backup."
                )
            }
            candidate
        } else {
            null
        }

        onProgress("Authenticating with Google Drive...", null)
        val token = authManager.acquireAccessTokenSilently(account.storageLocation).getOrElse { err ->
            return@withContext if (err is ReauthRequiredException) {
                BackupRunOutcome.NeedsReauth(err.message ?: "Reconnect Google Drive to continue.")
            } else {
                BackupRunOutcome.Error(err.message ?: "Unable to authorize Google Drive.", isRetryable = true)
            }
        }

        // Conflict check for manual backups: warn if cloud already has a newer valid backup than local data
        if (!forceOverwriteNewerCloud) {
            onProgress("Checking cloud sync state...", null)
            val existingBackups = runCatching {
                driveService.listBackupFiles(
                    accessToken = token,
                    storageLocation = account.storageLocation,
                    visibleFolderId = account.visibleFolderId,
                    accountEmail = account.email
                )
            }.getOrNull()

            val latestCloud = existingBackups?.firstOrNull { it.isRestorable }
            val localCount = database.sessionDao().getAllSessionsOnce().size
            val conflict = BackupRestoreManager.detectConflict(
                latestCloudBackup = latestCloud,
                localModifiedAtMillis = cloudSettings.localDataModifiedAtMillis,
                localSessionCount = localCount
            )
            if (conflict.direction == BackupConflictDirection.CLOUD_NEWER_THAN_LOCAL && latestCloud != null) {
                return@withContext BackupRunOutcome.ConflictDetected(conflict)
            }
        }

        onProgress("Preparing full data snapshot...", 0.1f)
        val appVersion = getAppVersionName()
        val snapshot = try {
            restoreManager.createSnapshot(triggerType = triggerType, appVersion = appVersion)
        } catch (e: Exception) {
            return@withContext BackupRunOutcome.Error("Failed to prepare local backup snapshot: ${e.message}")
        }

        onProgress(if (encryptionEnabled) "Encrypting backup (AES-256-GCM)..." else "Verifying backup integrity...", 0.25f)
        val finalPayload: String = if (encryptionEnabled && effectivePassphrase != null) {
            try {
                BackupEncryptionManager.encryptBackupJson(
                    plainJson = snapshot.plainJson,
                    passphrase = effectivePassphrase,
                    appId = BackupSerializer.APP_IDENTIFIER,
                    appVersion = snapshot.appVersion,
                    schemaVersion = snapshot.schemaVersion,
                    backupId = snapshot.backupId,
                    backupType = triggerType,
                    createdAtMillis = snapshot.createdAtMillis,
                    sessionCount = snapshot.sessionCount,
                    totalRecordCount = snapshot.totalRecordCount,
                    deviceName = snapshot.deviceName
                )
            } catch (e: Exception) {
                return@withContext BackupRunOutcome.Error("Backup encryption failed: ${e.message}")
            }
        } else {
            snapshot.plainJson
        }

        val payloadBytes = finalPayload.toByteArray(StandardCharsets.UTF_8)
        val fileName = OkHttpGoogleDriveService.buildBackupFileName(
            timestampMillis = snapshot.createdAtMillis,
            encrypted = encryptionEnabled
        )

        var folderId = account.visibleFolderId
        if (account.storageLocation == DriveStorageLocation.VISIBLE_BACKUP_FOLDER && folderId.isNullOrBlank()) {
            folderId = try {
                val created = driveService.ensureVisibleBackupFolder(token, null)
                settingsDataStore.setDriveStorageLocation(account.storageLocation, created)
                created
            } catch (e: Exception) {
                return@withContext mapDriveFailureToBackupOutcome(e)
            }
        }

        onProgress("Uploading to Google Drive...", 0.35f)
        val uploadedFile = try {
            driveService.uploadBackupFile(
                accessToken = token,
                metadata = DriveUploadMetadata(
                    fileName = fileName,
                    appId = BackupSerializer.APP_IDENTIFIER,
                    appVersion = snapshot.appVersion,
                    schemaVersion = snapshot.schemaVersion,
                    backupId = snapshot.backupId,
                    backupType = triggerType,
                    encrypted = encryptionEnabled,
                    sessionCount = snapshot.sessionCount,
                    deviceName = snapshot.deviceName,
                    createdAtMillis = snapshot.createdAtMillis
                ),
                payloadBytes = payloadBytes,
                storageLocation = account.storageLocation,
                visibleFolderId = folderId,
                accountEmail = account.email,
                onProgress = { uploadFraction ->
                    onProgress("Uploading to Google Drive...", 0.35f + (uploadFraction * 0.55f))
                }
            )
        } catch (e: Exception) {
            return@withContext mapDriveFailureToBackupOutcome(e)
        }

        // Persist confirmed backup success before applying retention policy
        settingsDataStore.recordBackupSuccess(
            timestampMillis = snapshot.createdAtMillis,
            sizeBytes = uploadedFile.sizeBytes,
            fileName = uploadedFile.fileName,
            triggerType = triggerType
        )
        settingsDataStore.setGoogleNeedsReauth(false)

        // Retention cleanup runs ONLY after the new backup upload is confirmed
        onProgress("Applying retention policy...", 0.94f)
        val prunedCount = runCatching {
            val allAfterUpload = driveService.listBackupFiles(
                accessToken = token,
                storageLocation = account.storageLocation,
                visibleFolderId = folderId,
                accountEmail = account.email
            )
            val toDelete = BackupRetentionPolicy.selectFilesToDelete(
                backups = allAfterUpload,
                retainDaily = cloudSettings.retainDailyCount,
                retainWeekly = cloudSettings.retainWeeklyCount,
                retainMonthly = cloudSettings.retainMonthlyCount
            )
            var deleted = 0
            for (old in toDelete) {
                if (old.fileId == uploadedFile.fileId) continue
                runCatching {
                    driveService.deleteBackupFile(token, old.fileId)
                    deleted++
                }
            }
            deleted
        }.getOrDefault(0)

        onProgress("Backup complete", 1f)
        BackupRunOutcome.Success(uploadedFile = uploadedFile, prunedOldCount = prunedCount)
    }

    // --- Restore & Delete ---

    suspend fun restoreFromCloudBackup(
        file: CloudBackupFile,
        explicitPassphrase: String? = null,
        onProgress: (stage: String, fraction: Float?) -> Unit = { _, _ -> }
    ): RestoreRunOutcome = withContext(Dispatchers.IO) {
        if (!isNetworkConnected()) {
            return@withContext RestoreRunOutcome.Error(
                "No internet connection. Connect to the internet to download your backup.",
                isOffline = true
            )
        }

        val account = settingsDataStore.googleAccountFlow.first()
        if (!account.isConnected) {
            return@withContext RestoreRunOutcome.Error("Google Drive is not connected.")
        }

        onProgress("Authenticating with Google Drive...", null)
        val token = authManager.acquireAccessTokenSilently(account.storageLocation).getOrElse { err ->
            return@withContext if (err is ReauthRequiredException) {
                RestoreRunOutcome.NeedsReauth(err.message ?: "Reconnect Google Drive to restore.")
            } else {
                RestoreRunOutcome.Error(err.message ?: "Google Drive authorization failed.")
            }
        }

        onProgress("Downloading backup from Google Drive...", 0.1f)
        val rawContent = try {
            driveService.downloadBackupFile(
                accessToken = token,
                fileId = file.fileId,
                expectedSizeBytes = file.sizeBytes,
                onProgress = { dl ->
                    onProgress("Downloading backup from Google Drive...", 0.1f + (dl * 0.6f))
                }
            )
        } catch (e: DriveApiException) {
            if (e.isUnauthorized) {
                settingsDataStore.setGoogleNeedsReauth(true)
                return@withContext RestoreRunOutcome.NeedsReauth(e.message ?: "Please reconnect Google Drive.")
            }
            return@withContext RestoreRunOutcome.Error(e.message ?: "Download failed.")
        } catch (e: Exception) {
            return@withContext RestoreRunOutcome.Error("Download failed: ${e.message}")
        }

        // Resolve recovery passphrase if encrypted
        val isEncrypted = BackupEncryptionManager.isEncryptedEnvelope(rawContent)
        val effectivePassphrase: String? = if (isEncrypted) {
            val candidate = explicitPassphrase?.takeIf { it.isNotBlank() } ?: passphraseVault.loadPassphrase()
            if (candidate.isNullOrBlank()) {
                return@withContext RestoreRunOutcome.PassphraseRequired(
                    file = file,
                    message = "Enter the recovery passphrase used to encrypt this backup."
                )
            }
            // Verify passphrase early so a stale saved passphrase prompts cleanly instead of showing a hard error
            val check = BackupEncryptionManager.decryptBackupEnvelope(rawContent, candidate)
            if (check.isFailure && explicitPassphrase.isNullOrBlank()) {
                return@withContext RestoreRunOutcome.PassphraseRequired(
                    file = file,
                    message = "Your saved passphrase did not unlock this backup. Please enter the passphrase used when it was created."
                )
            }
            candidate
        } else {
            null
        }

        onProgress("Verifying & restoring data atomically...", 0.8f)
        val restoreResult = restoreManager.restoreAtomically(
            rawContent = rawContent,
            passphrase = effectivePassphrase,
            replaceExisting = true,
            appVersion = getAppVersionName()
        )

        restoreResult.fold(
            onSuccess = { summary ->
                // Save verified passphrase locally if user entered one during restore
                if (isEncrypted && !explicitPassphrase.isNullOrBlank()) {
                    passphraseVault.savePassphrase(explicitPassphrase)
                }
                onProgress("Restore complete", 1f)
                RestoreRunOutcome.Success(summary)
            },
            onFailure = { err ->
                if (err is PassphraseRequiredException) {
                    RestoreRunOutcome.PassphraseRequired(file, err.message ?: "Recovery passphrase required.")
                } else {
                    RestoreRunOutcome.Error(err.message ?: "Restore failed.")
                }
            }
        )
    }

    suspend fun deleteCloudBackup(
        file: CloudBackupFile,
        currentBackups: List<CloudBackupFile>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val restorableCount = currentBackups.count { it.isRestorable }
        if (file.isRestorable && restorableCount <= 1) {
            return@withContext Result.failure(
                IllegalStateException("Cannot delete your only valid cloud backup. Create a new backup first.")
            )
        }
        if (!isNetworkConnected()) {
            return@withContext Result.failure(DriveApiException.NetworkError("Internet connection is required to delete a cloud backup."))
        }
        val account = settingsDataStore.googleAccountFlow.first()
        val token = authManager.acquireAccessTokenSilently(account.storageLocation)
            .getOrElse { return@withContext Result.failure(it) }

        runCatching {
            driveService.deleteBackupFile(token, file.fileId)
        }
    }

    // --- Schedule, Retention & Encryption Passphrase ---

    suspend fun updateAutoBackupSchedule(
        autoBackupEnabled: Boolean,
        frequency: BackupFrequency,
        hour: Int,
        minute: Int,
        weeklyDayOfWeek: Int,
        monthlyDayOfMonth: Int,
        wifiOnly: Boolean
    ): Long? {
        val nextMillis = if (autoBackupEnabled) {
            scheduler.scheduleNextBackup(
                frequency = frequency,
                hour = hour,
                minute = minute,
                weeklyIsoDayOfWeek = weeklyDayOfWeek,
                monthlyDayOfMonth = monthlyDayOfMonth,
                wifiOnly = wifiOnly
            )
        } else {
            scheduler.cancelScheduledBackups()
            null
        }

        settingsDataStore.updateCloudBackupSchedule(
            autoBackupEnabled = autoBackupEnabled,
            frequency = frequency,
            hour = hour,
            minute = minute,
            weeklyDayOfWeek = weeklyDayOfWeek,
            monthlyDayOfMonth = monthlyDayOfMonth,
            wifiOnly = wifiOnly,
            nextScheduledMillis = nextMillis
        )
        return nextMillis
    }

    suspend fun updateRetentionPolicy(daily: Int, weekly: Int, monthly: Int) {
        settingsDataStore.updateRetentionPolicy(daily, weekly, monthly)
    }

    suspend fun setEncryptionEnabled(enabled: Boolean) {
        settingsDataStore.setBackupEncryptionEnabled(enabled)
    }

    suspend fun saveRecoveryPassphrase(passphrase: String): Result<Unit> {
        return passphraseVault.savePassphrase(passphrase)
    }

    suspend fun clearRecoveryPassphrase() {
        passphraseVault.clearPassphrase()
    }

    suspend fun setDriveStorageLocation(location: DriveStorageLocation) {
        settingsDataStore.setDriveStorageLocation(location, visibleFolderId = null)
    }

    private suspend fun mapDriveFailureToBackupOutcome(e: Exception): BackupRunOutcome {
        return when (e) {
            is DriveApiException -> {
                if (e.isUnauthorized) {
                    settingsDataStore.setGoogleNeedsReauth(true)
                    BackupRunOutcome.NeedsReauth(e.message ?: "Google Drive session expired. Please reconnect.")
                } else {
                    BackupRunOutcome.Error(
                        message = e.message ?: "Google Drive upload failed.",
                        isOffline = e is DriveApiException.NetworkError,
                        isRetryable = e.isRetryable
                    )
                }
            }
            else -> BackupRunOutcome.Error(
                message = e.message ?: "Unexpected backup error.",
                isRetryable = true
            )
        }
    }

    companion object {
        fun create(
            context: Context,
            database: AppDatabase,
            sessionRepository: SessionRepository,
            settingsDataStore: SettingsDataStore
        ): BackupRepository {
            val appCtx = context.applicationContext
            return BackupRepository(
                context = appCtx,
                database = database,
                settingsDataStore = settingsDataStore,
                authManager = GoogleAuthManager(appCtx, settingsDataStore),
                driveService = OkHttpGoogleDriveService(),
                restoreManager = BackupRestoreManager(appCtx, database, sessionRepository, settingsDataStore),
                passphraseVault = AndroidKeyStorePassphraseVault(settingsDataStore),
                scheduler = BackupScheduler(appCtx)
            )
        }
    }
}
