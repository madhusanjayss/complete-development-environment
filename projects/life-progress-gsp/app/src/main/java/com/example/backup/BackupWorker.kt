package com.example.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppDatabase
import com.example.data.SessionRepository
import com.example.data.SettingsDataStore
import com.example.model.BackupTriggerType
import kotlinx.coroutines.flow.first

/**
 * WorkManager background worker that executes scheduled automatic Google Drive backups,
 * applies retention cleanup after confirmed upload, retries transient network failures,
 * and schedules the next occurrence cleanly.
 */
class BackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val db = AppDatabase.getInstance(context)
        val settingsDataStore = SettingsDataStore(context)
        val sessionRepository = SessionRepository(db.sessionDao(), db.economyDao(), settingsDataStore)
        val backupRepository = BackupRepository.create(context, db, sessionRepository, settingsDataStore)

        val settings = settingsDataStore.cloudBackupSettingsFlow.first()
        val account = settingsDataStore.googleAccountFlow.first()

        if (!settings.autoBackupEnabled || !account.isConnected) {
            BackupScheduler(context).cancelScheduledBackups()
            settingsDataStore.updateNextScheduledBackup(null)
            return Result.success()
        }

        val outcome = backupRepository.performBackup(
            triggerType = BackupTriggerType.AUTOMATIC,
            explicitPassphrase = null,
            forceOverwriteNewerCloud = true,
            onProgress = { _, _ -> }
        )

        return when (outcome) {
            is BackupRunOutcome.Success -> {
                rescheduleNext(context, settingsDataStore)
                Result.success()
            }

            is BackupRunOutcome.NeedsReauth -> {
                settingsDataStore.setGoogleNeedsReauth(true)
                settingsDataStore.recordBackupFailure(
                    status = "Reconnect Required",
                    errorMessage = "Google Drive authorization expired. Open Settings to reconnect."
                )
                // Keep schedule alive so once user reconnects, auto-backups resume seamlessly
                rescheduleNext(context, settingsDataStore)
                Result.success()
            }

            is BackupRunOutcome.PassphraseRequired -> {
                settingsDataStore.recordBackupFailure(
                    status = "Passphrase Required",
                    errorMessage = "Save your recovery passphrase in Backup Settings to enable encrypted automatic backups."
                )
                rescheduleNext(context, settingsDataStore)
                Result.success()
            }

            is BackupRunOutcome.ConflictDetected -> {
                rescheduleNext(context, settingsDataStore)
                Result.success()
            }

            is BackupRunOutcome.Error -> {
                if ((outcome.isOffline || outcome.isRetryable) && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    settingsDataStore.recordBackupFailure(
                        status = "Retrying",
                        errorMessage = outcome.message
                    )
                    Result.retry()
                } else {
                    settingsDataStore.recordBackupFailure(
                        status = "Failed",
                        errorMessage = outcome.message
                    )
                    rescheduleNext(context, settingsDataStore)
                    Result.success()
                }
            }
        }
    }

    private suspend fun rescheduleNext(context: Context, settingsDataStore: SettingsDataStore) {
        val refreshed = settingsDataStore.cloudBackupSettingsFlow.first()
        if (refreshed.autoBackupEnabled) {
            val next = BackupScheduler(context).scheduleFromSettings(refreshed)
            settingsDataStore.updateNextScheduledBackup(next)
        }
    }

    companion object {
        private const val MAX_RETRY_ATTEMPTS = 4
    }
}
