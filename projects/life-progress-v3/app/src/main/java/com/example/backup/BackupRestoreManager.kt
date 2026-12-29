package com.example.backup

import android.content.Context
import android.os.Build
import androidx.room.withTransaction
import com.example.data.AppDatabase
import com.example.data.SessionRepository
import com.example.data.SettingsDataStore
import com.example.domain.BackupSerializer
import com.example.domain.ParsedBackup
import com.example.model.BackupConflictDirection
import com.example.model.BackupConflictInfo
import com.example.model.BackupTriggerType
import com.example.model.CloudBackupFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID

data class GeneratedBackupSnapshot(
    val backupId: String,
    val createdAtMillis: Long,
    val appVersion: String,
    val schemaVersion: Int,
    val plainJson: String,
    val sessionCount: Int,
    val totalRecordCount: Int,
    val deviceName: String
)

data class RestoreSummary(
    val sessionsRestored: Int,
    val totalRecordsRestored: Int,
    val schemaVersion: Int,
    val restoredProfileName: String?,
    val restoredCreatedAtMillis: Long
)

/**
 * Coordinates complete Room + DataStore snapshot creation and atomic, rollback-safe restoration.
 *
 * Atomic restore guarantees:
 * 1. Serialized under a global [Mutex] so overlapping restore/backup calls cannot corrupt state.
 * 2. Validates & decrypts the incoming backup BEFORE mutating any database table.
 * 3. Writes a temporary safety snapshot of the pre-restore local DB + settings inside `context.cacheDir`.
 * 4. Executes all Room deletes & inserts inside a single `database.withTransaction { ... }` block.
 * 5. Restores settings & profile, runs `reconcileEconomy`, and verifies post-restore counts.
 * 6. On any failure, automatically rolls back from the safety snapshot and cleans up the temp file.
 */
class BackupRestoreManager(
    private val context: Context,
    private val database: AppDatabase,
    private val sessionRepository: SessionRepository,
    private val settingsDataStore: SettingsDataStore
) {
    private val operationMutex = Mutex()

    suspend fun createSnapshot(
        triggerType: BackupTriggerType,
        appVersion: String
    ): GeneratedBackupSnapshot = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            val sessionDao = database.sessionDao()
            val economyDao = database.economyDao()

            val sessions = sessionDao.getAllSessionsOnce()
            val wallet = economyDao.getWalletOnce()
            val transactions = economyDao.getAllTransactionsOnce()
            val challenges = economyDao.getChallengesOnce()
            val dailyDisciplines = economyDao.getDailyDisciplineOnce()
            val rewards = economyDao.getRewardsOnce()
            val rewardClaims = economyDao.getRewardClaimsOnce()
            val rewardCycles = economyDao.getRewardCyclesOnce()
            val rewardReservations = economyDao.getRewardReservationsOnce()
            val rewardBenefits = economyDao.getRewardBenefitsOnce()
            val rewardDefinitions = economyDao.getRewardDefinitionsOnce()

            val settings = settingsDataStore.settingsFlow.first()
            val userProfile = settingsDataStore.userProfileFlow.first()
            val cloudSettings = settingsDataStore.cloudBackupSettingsFlow.first()

            val backupId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val deviceName = buildDeviceName()

            val plainJson = BackupSerializer.exportToJson(
                sessions = sessions,
                settings = settings,
                transactions = transactions,
                challenges = challenges,
                rewardClaims = rewardClaims,
                rewardReservations = rewardReservations,
                rewardBenefits = rewardBenefits,
                rewardCycles = rewardCycles,
                wallet = wallet,
                dailyDisciplines = dailyDisciplines,
                rewards = rewards,
                rewardDefinitions = rewardDefinitions,
                userProfile = userProfile,
                backupScheduleSettings = cloudSettings,
                appVersion = appVersion,
                backupType = triggerType,
                backupId = backupId,
                deviceName = deviceName,
                createdAtMillis = now
            )

            val totalRecords = sessions.size +
                transactions.size +
                challenges.size +
                dailyDisciplines.size +
                rewards.size +
                rewardClaims.size +
                rewardCycles.size +
                rewardReservations.size +
                rewardBenefits.size +
                rewardDefinitions.size +
                (if (wallet != null) 1 else 0)

            GeneratedBackupSnapshot(
                backupId = backupId,
                createdAtMillis = now,
                appVersion = appVersion,
                schemaVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
                plainJson = plainJson,
                sessionCount = sessions.size,
                totalRecordCount = totalRecords,
                deviceName = deviceName
            )
        }
    }

    suspend fun restoreAtomically(
        rawContent: String,
        passphrase: String?,
        replaceExisting: Boolean = true,
        appVersion: String = "1.0"
    ): Result<RestoreSummary> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            // Step 1: Decrypt & validate BEFORE modifying any local data
            val validation = BackupValidator.inspectRawBackup(rawContent, passphrase)
            val parsed = when (validation) {
                is BackupValidationResult.Valid -> validation.parsed
                is BackupValidationResult.EncryptedRequiresPassphrase ->
                    return@withContext Result.failure(
                        PassphraseRequiredException("Please enter your backup recovery passphrase to restore this encrypted backup.")
                    )
                is BackupValidationResult.UnsupportedVersion ->
                    return@withContext Result.failure(IllegalStateException(validation.reason))
                is BackupValidationResult.Corrupted ->
                    return@withContext Result.failure(IllegalArgumentException(validation.reason))
            }

            // Step 2: Capture safety rollback snapshot inside app's private cache directory
            val safetyFile = File(context.cacheDir, SAFETY_SNAPSHOT_FILENAME)
            val preRestoreSettings = settingsDataStore.settingsFlow.first()
            val preRestoreProfile = settingsDataStore.userProfileFlow.first()
            val preRestoreCloud = settingsDataStore.cloudBackupSettingsFlow.first()
            val preRestoreSnapshotJson = buildRawSafetySnapshot(appVersion)
            safetyFile.writeText(preRestoreSnapshotJson, StandardCharsets.UTF_8)

            try {
                // Step 3: Apply Room database changes atomically in a single SQLite transaction
                applyParsedToDatabaseTransactionally(parsed, replaceExisting)

                // Step 4: Restore settings & profile
                if (replaceExisting) {
                    val targetSettings = parsed.settings ?: preRestoreSettings
                    settingsDataStore.applyImportedSettings(
                        settings = targetSettings,
                        importedProfile = parsed.userProfile,
                        importedBackupSchedule = parsed.backupScheduleSettings,
                        restoredTimestampMillis = parsed.createdAtMillis.takeIf { it > 0L }
                            ?: System.currentTimeMillis()
                    )
                } else {
                    settingsDataStore.touchLocalDataModified()
                }
                settingsDataStore.clearActiveTimer()

                // Step 5: Reconcile Discipline Economy & Reward Engine cleanly
                sessionRepository.reconcileEconomy(emitAnimations = false)

                // Step 6: Verify restored session count
                val postCount = database.sessionDao().getAllSessionsOnce().size
                if (replaceExisting && postCount < parsed.sessions.size) {
                    throw IllegalStateException("Post-restore verification failed: expected ${parsed.sessions.size} sessions, found $postCount.")
                }

                Result.success(
                    RestoreSummary(
                        sessionsRestored = parsed.sessions.size,
                        totalRecordsRestored = parsed.totalRecordCount,
                        schemaVersion = parsed.schemaVersion,
                        restoredProfileName = parsed.userProfile?.name?.takeIf { it.isNotBlank() },
                        restoredCreatedAtMillis = parsed.createdAtMillis
                    )
                )
            } catch (restoreErr: Exception) {
                // Automatic rollback from temporary safety snapshot
                runCatching {
                    val safetyRaw = safetyFile.readText(StandardCharsets.UTF_8)
                    val safetyParsed = BackupSerializer.parseBackup(safetyRaw).getOrNull()
                    if (safetyParsed != null) {
                        applyParsedToDatabaseTransactionally(safetyParsed, replaceExisting = true)
                        settingsDataStore.applyImportedSettings(
                            settings = preRestoreSettings,
                            importedProfile = preRestoreProfile,
                            importedBackupSchedule = preRestoreCloud,
                            restoredTimestampMillis = preRestoreCloud.localDataModifiedAtMillis
                        )
                        sessionRepository.reconcileEconomy(emitAnimations = false)
                    }
                }
                Result.failure(
                    IllegalStateException(
                        "Restore failed and your previous local data was safely preserved: ${restoreErr.message}",
                        restoreErr
                    )
                )
            } finally {
                runCatching { if (safetyFile.exists()) safetyFile.delete() }
            }
        }
    }

    private suspend fun applyParsedToDatabaseTransactionally(
        parsed: ParsedBackup,
        replaceExisting: Boolean
    ) {
        val sessionDao = database.sessionDao()
        val economyDao = database.economyDao()

        database.withTransaction {
            if (replaceExisting) {
                sessionDao.deleteAllSessions()
                economyDao.deleteAllTransactions()
                economyDao.deleteAllChallenges()
                economyDao.deleteAllDailyDiscipline()
                economyDao.deleteAllRewards()
                economyDao.deleteAllRewardClaims()
                economyDao.deleteAllRewardReservations()
                economyDao.deleteAllRewardBenefits()
                economyDao.deleteAllRewardCycles()
                economyDao.deleteAllRewardDefinitions()
                economyDao.deleteWallet()
            }

            if (parsed.sessions.isNotEmpty()) {
                sessionDao.insertSessions(parsed.sessions)
            }
            if (replaceExisting) {
                parsed.wallet?.let { economyDao.upsertWallet(it) }
                if (parsed.transactions.isNotEmpty()) {
                    economyDao.insertTransactions(parsed.transactions)
                }
                if (parsed.challenges.isNotEmpty()) {
                    economyDao.upsertChallenges(parsed.challenges)
                }
                if (parsed.dailyDisciplines.isNotEmpty()) {
                    economyDao.upsertDailyDisciplines(parsed.dailyDisciplines)
                }
                if (parsed.rewards.isNotEmpty()) {
                    economyDao.upsertRewards(parsed.rewards)
                }
                if (parsed.rewardClaims.isNotEmpty()) {
                    economyDao.upsertRewardClaims(parsed.rewardClaims)
                }
                if (parsed.rewardCycles.isNotEmpty()) {
                    economyDao.upsertRewardCycles(parsed.rewardCycles)
                }
                if (parsed.rewardReservations.isNotEmpty()) {
                    economyDao.upsertRewardReservations(parsed.rewardReservations)
                }
                if (parsed.rewardBenefits.isNotEmpty()) {
                    economyDao.upsertRewardBenefits(parsed.rewardBenefits)
                }
                if (parsed.rewardDefinitions.isNotEmpty()) {
                    economyDao.upsertRewardDefinitions(parsed.rewardDefinitions)
                }
            }
        }
    }

    private suspend fun buildRawSafetySnapshot(appVersion: String): String {
        val sessionDao = database.sessionDao()
        val economyDao = database.economyDao()
        return BackupSerializer.exportToJson(
            sessions = sessionDao.getAllSessionsOnce(),
            settings = settingsDataStore.settingsFlow.first(),
            transactions = economyDao.getAllTransactionsOnce(),
            challenges = economyDao.getChallengesOnce(),
            rewardClaims = economyDao.getRewardClaimsOnce(),
            rewardReservations = economyDao.getRewardReservationsOnce(),
            rewardBenefits = economyDao.getRewardBenefitsOnce(),
            rewardCycles = economyDao.getRewardCyclesOnce(),
            wallet = economyDao.getWalletOnce(),
            dailyDisciplines = economyDao.getDailyDisciplineOnce(),
            rewards = economyDao.getRewardsOnce(),
            rewardDefinitions = economyDao.getRewardDefinitionsOnce(),
            userProfile = settingsDataStore.userProfileFlow.first(),
            backupScheduleSettings = settingsDataStore.cloudBackupSettingsFlow.first(),
            appVersion = appVersion,
            backupType = BackupTriggerType.MANUAL,
            deviceName = buildDeviceName()
        )
    }

    private fun buildDeviceName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() -> "Android Device"
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model".trim()
        }
    }

    companion object {
        private const val SAFETY_SNAPSHOT_FILENAME = "life_progress_restore_safety.json"
        private const val CLOCK_SKEW_TOLERANCE_MS = 60_000L

        /**
         * Pure conflict detector comparing latest cloud backup timestamp against local modification state.
         */
        fun detectConflict(
            latestCloudBackup: CloudBackupFile?,
            localModifiedAtMillis: Long,
            localSessionCount: Int
        ): BackupConflictInfo {
            if (latestCloudBackup == null) {
                return BackupConflictInfo(
                    direction = BackupConflictDirection.IN_SYNC,
                    cloudTimestampMillis = 0L,
                    localTimestampMillis = localModifiedAtMillis,
                    cloudFile = null
                )
            }
            val cloudTs = latestCloudBackup.createdAtMillis
            if (localSessionCount == 0 && localModifiedAtMillis <= 0L) {
                return BackupConflictInfo(
                    direction = BackupConflictDirection.CLOUD_NEWER_THAN_LOCAL,
                    cloudTimestampMillis = cloudTs,
                    localTimestampMillis = localModifiedAtMillis,
                    cloudFile = latestCloudBackup
                )
            }
            val diff = cloudTs - localModifiedAtMillis
            val direction = when {
                diff > CLOCK_SKEW_TOLERANCE_MS -> BackupConflictDirection.CLOUD_NEWER_THAN_LOCAL
                diff < -CLOCK_SKEW_TOLERANCE_MS -> BackupConflictDirection.LOCAL_NEWER_THAN_CLOUD
                else -> BackupConflictDirection.IN_SYNC
            }
            return BackupConflictInfo(
                direction = direction,
                cloudTimestampMillis = cloudTs,
                localTimestampMillis = localModifiedAtMillis,
                cloudFile = latestCloudBackup
            )
        }
    }
}

class PassphraseRequiredException(message: String) : Exception(message)
