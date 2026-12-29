package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityConfig
import com.example.model.ActivityIconKey
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.BackupFrequency
import com.example.model.BackupTriggerType
import com.example.model.CloudBackupSettings
import com.example.model.DriveStorageLocation
import com.example.model.EconomyConfig
import com.example.model.GoogleAccountInfo
import com.example.model.SessionTimerUtils
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.UserProfile
import com.example.model.WeekStartDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "life_progress_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val TIME_FORMAT = stringPreferencesKey("time_format_preference")
        val WEEK_START = stringPreferencesKey("week_start_day")

        // Discipline Economy configuration keys
        val DAILY_MIN_STUDY_MIN = intPreferencesKey("economy_daily_min_study_min")
        val OVERDUE_DECAY_PCT = doublePreferencesKey("economy_overdue_decay_pct")
        val NORMAL_SOCIAL_PENALTY = doublePreferencesKey("economy_normal_social_penalty")
        val ALLOW_NEGATIVE_BALANCE = booleanPreferencesKey("economy_allow_negative_balance")
        val CHALLENGE_1_START_ISO = stringPreferencesKey("economy_challenge_1_start_iso")

        // Active live session timer persistence keys
        val ACTIVE_TIMER_ACTIVITY = stringPreferencesKey("active_timer_activity")
        val ACTIVE_TIMER_START_MS = longPreferencesKey("active_timer_start_ms")
        val ACTIVE_TIMER_IS_PAUSED = booleanPreferencesKey("active_timer_is_paused")
        val ACTIVE_TIMER_ACCUMULATED_MS = longPreferencesKey("active_timer_accumulated_ms")
        val ACTIVE_TIMER_LAST_RESUME_MS = longPreferencesKey("active_timer_last_resume_ms")
        val ACTIVE_TIMER_PAUSED_AT_MS = longPreferencesKey("active_timer_paused_at_ms")
        val ACTIVE_TIMER_SEGMENTS = stringPreferencesKey("active_timer_segments")

        // User Profile & First-Launch Onboarding keys
        val USER_NAME = stringPreferencesKey("profile_user_name")
        val PRIMARY_AIM = stringPreferencesKey("profile_primary_aim")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        // Google Account metadata (non-secret; access tokens are never persisted on disk)
        val GOOGLE_CONNECTED = booleanPreferencesKey("google_account_connected")
        val GOOGLE_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_DISPLAY_NAME = stringPreferencesKey("google_account_display_name")
        val GOOGLE_SUBJECT_ID = stringPreferencesKey("google_account_subject_id")
        val GOOGLE_CONNECTED_AT = longPreferencesKey("google_account_connected_at")
        val GOOGLE_STORAGE_LOCATION = stringPreferencesKey("google_drive_storage_location")
        val GOOGLE_VISIBLE_FOLDER_ID = stringPreferencesKey("google_drive_visible_folder_id")
        val GOOGLE_NEEDS_REAUTH = booleanPreferencesKey("google_account_needs_reauth")

        // Cloud Backup Schedule, Metadata & Retention keys
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("cloud_auto_backup_enabled")
        val BACKUP_FREQUENCY = stringPreferencesKey("cloud_backup_frequency")
        val BACKUP_HOUR = intPreferencesKey("cloud_backup_hour")
        val BACKUP_MINUTE = intPreferencesKey("cloud_backup_minute")
        val BACKUP_WEEKLY_DOW = intPreferencesKey("cloud_backup_weekly_dow")
        val BACKUP_MONTHLY_DOM = intPreferencesKey("cloud_backup_monthly_dom")
        val BACKUP_WIFI_ONLY = booleanPreferencesKey("cloud_backup_wifi_only")
        val BACKUP_ENCRYPTION_ENABLED = booleanPreferencesKey("cloud_backup_encryption_enabled")
        val LAST_BACKUP_MS = longPreferencesKey("cloud_last_backup_ms")
        val LAST_BACKUP_SIZE = longPreferencesKey("cloud_last_backup_size")
        val LAST_BACKUP_FILENAME = stringPreferencesKey("cloud_last_backup_filename")
        val LAST_BACKUP_TYPE = stringPreferencesKey("cloud_last_backup_type")
        val LAST_BACKUP_STATUS = stringPreferencesKey("cloud_last_backup_status")
        val LAST_BACKUP_ERROR = stringPreferencesKey("cloud_last_backup_error")
        val NEXT_SCHEDULED_BACKUP_MS = longPreferencesKey("cloud_next_scheduled_backup_ms")
        val RETAIN_DAILY = intPreferencesKey("cloud_retain_daily")
        val RETAIN_WEEKLY = intPreferencesKey("cloud_retain_weekly")
        val RETAIN_MONTHLY = intPreferencesKey("cloud_retain_monthly")
        val LOCAL_DATA_MODIFIED_MS = longPreferencesKey("local_data_modified_at_ms")

        // Android Keystore-wrapped backup recovery passphrase ciphertext + IV (never plaintext)
        val WRAPPED_PASSPHRASE_B64 = stringPreferencesKey("keystore_wrapped_passphrase_b64")
        val WRAPPED_PASSPHRASE_IV_B64 = stringPreferencesKey("keystore_wrapped_passphrase_iv_b64")

        fun activityName(type: ActivityType) = stringPreferencesKey("activity_name_${type.storageKey}")
        fun activityIcon(type: ActivityType) = stringPreferencesKey("activity_icon_${type.storageKey}")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val theme = ThemePreference.fromKey(prefs[Keys.THEME])
        val timeFormat = TimeFormatPreference.fromKey(prefs[Keys.TIME_FORMAT])
        val weekStart = WeekStartDay.fromKey(prefs[Keys.WEEK_START])
        val configs = ActivityType.entries.associateWith { type ->
            val customName = prefs[Keys.activityName(type)] ?: type.defaultDisplayName
            val iconKey = ActivityIconKey.fromKey(
                prefs[Keys.activityIcon(type)],
                type.defaultIconKey
            )
            ActivityConfig(
                type = type,
                customName = customName,
                iconKey = iconKey
            )
        }
        val economyConfig = EconomyConfig(
            dailyMinStudyMinutes = prefs[Keys.DAILY_MIN_STUDY_MIN] ?: 300,
            overdueDecayPercentPerDay = prefs[Keys.OVERDUE_DECAY_PCT] ?: 5.0,
            normalSocialPenaltyPer10Min = prefs[Keys.NORMAL_SOCIAL_PENALTY] ?: 0.05,
            allowNegativeBalance = true,
            challenge1StartDateIso = prefs[Keys.CHALLENGE_1_START_ISO]?.takeIf { it.isNotBlank() }
        )
        AppSettings(
            theme = theme,
            timeFormat = timeFormat,
            weekStartDay = weekStart,
            activityConfigs = configs,
            economyConfig = economyConfig
        )
    }

    val userProfileFlow: Flow<UserProfile> = context.settingsDataStore.data.map { prefs ->
        UserProfile(
            name = prefs[Keys.USER_NAME].orEmpty(),
            primaryAim = prefs[Keys.PRIMARY_AIM].orEmpty(),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    val googleAccountFlow: Flow<GoogleAccountInfo> = context.settingsDataStore.data.map { prefs ->
        GoogleAccountInfo(
            isConnected = prefs[Keys.GOOGLE_CONNECTED] ?: false,
            email = prefs[Keys.GOOGLE_EMAIL],
            displayName = prefs[Keys.GOOGLE_DISPLAY_NAME],
            subjectId = prefs[Keys.GOOGLE_SUBJECT_ID],
            connectedAtMillis = prefs[Keys.GOOGLE_CONNECTED_AT],
            storageLocation = DriveStorageLocation.fromKey(prefs[Keys.GOOGLE_STORAGE_LOCATION]),
            visibleFolderId = prefs[Keys.GOOGLE_VISIBLE_FOLDER_ID],
            needsReauth = prefs[Keys.GOOGLE_NEEDS_REAUTH] ?: false
        )
    }

    val cloudBackupSettingsFlow: Flow<CloudBackupSettings> = context.settingsDataStore.data.map { prefs ->
        CloudBackupSettings(
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            frequency = BackupFrequency.fromKey(prefs[Keys.BACKUP_FREQUENCY]),
            scheduledHour = (prefs[Keys.BACKUP_HOUR] ?: 22).coerceIn(0, 23),
            scheduledMinute = (prefs[Keys.BACKUP_MINUTE] ?: 0).coerceIn(0, 59),
            weeklyDayOfWeek = (prefs[Keys.BACKUP_WEEKLY_DOW] ?: 7).coerceIn(1, 7),
            monthlyDayOfMonth = (prefs[Keys.BACKUP_MONTHLY_DOM] ?: 1).coerceIn(1, 31),
            wifiOnly = prefs[Keys.BACKUP_WIFI_ONLY] ?: false,
            encryptionEnabled = prefs[Keys.BACKUP_ENCRYPTION_ENABLED] ?: true,
            hasStoredRecoveryPassphrase = !prefs[Keys.WRAPPED_PASSPHRASE_B64].isNullOrBlank() &&
                !prefs[Keys.WRAPPED_PASSPHRASE_IV_B64].isNullOrBlank(),
            lastSuccessfulBackupMillis = prefs[Keys.LAST_BACKUP_MS],
            lastBackupSizeBytes = prefs[Keys.LAST_BACKUP_SIZE],
            lastBackupFileName = prefs[Keys.LAST_BACKUP_FILENAME],
            lastBackupType = prefs[Keys.LAST_BACKUP_TYPE]?.let { BackupTriggerType.fromKey(it) },
            lastBackupStatus = prefs[Keys.LAST_BACKUP_STATUS],
            lastBackupError = prefs[Keys.LAST_BACKUP_ERROR],
            nextScheduledBackupMillis = prefs[Keys.NEXT_SCHEDULED_BACKUP_MS],
            retainDailyCount = (prefs[Keys.RETAIN_DAILY] ?: 7).coerceIn(1, 30),
            retainWeeklyCount = (prefs[Keys.RETAIN_WEEKLY] ?: 4).coerceIn(1, 12),
            retainMonthlyCount = (prefs[Keys.RETAIN_MONTHLY] ?: 6).coerceIn(1, 24),
            localDataModifiedAtMillis = prefs[Keys.LOCAL_DATA_MODIFIED_MS] ?: 0L
        )
    }

    val activeTimerFlow: Flow<ActiveSessionTimer?> = context.settingsDataStore.data.map { prefs ->
        parseActiveTimer(prefs)
    }

    private fun parseActiveTimer(prefs: Preferences): ActiveSessionTimer? {
        val rawActivity = prefs[Keys.ACTIVE_TIMER_ACTIVITY]
        val startMs = prefs[Keys.ACTIVE_TIMER_START_MS]
        val parsedActivity = rawActivity?.let { ActivityType.fromKey(it) }
        if (parsedActivity == null || startMs == null || startMs <= 0L) return null

        val isPaused = prefs[Keys.ACTIVE_TIMER_IS_PAUSED] ?: false
        val accumulatedMs = (prefs[Keys.ACTIVE_TIMER_ACCUMULATED_MS] ?: 0L).coerceAtLeast(0L)
        val lastResumeMs = if (!isPaused) {
            prefs[Keys.ACTIVE_TIMER_LAST_RESUME_MS]?.takeIf { it > 0L } ?: startMs
        } else {
            null
        }
        val pausedAtMs = if (isPaused) {
            prefs[Keys.ACTIVE_TIMER_PAUSED_AT_MS]?.takeIf { it > 0L }
        } else {
            null
        }
        val segments = SessionTimerUtils.decodeSegments(prefs[Keys.ACTIVE_TIMER_SEGMENTS])
        return ActiveSessionTimer(
            activityType = parsedActivity,
            startDateTimeMillis = startMs,
            isPaused = isPaused,
            accumulatedActiveMillis = accumulatedMs,
            lastResumeMillis = lastResumeMs,
            pausedAtMillis = pausedAtMs,
            completedSegments = segments
        )
    }

    // --- User Profile & Onboarding ---

    suspend fun saveUserProfile(name: String, primaryAim: String, markOnboardingComplete: Boolean? = null) {
        val cleanName = name.trim().take(UserProfile.MAX_NAME_LENGTH)
        val cleanAim = primaryAim.trim().take(UserProfile.MAX_AIM_LENGTH)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleanName
            prefs[Keys.PRIMARY_AIM] = cleanAim
            if (markOnboardingComplete != null) {
                prefs[Keys.ONBOARDING_COMPLETED] = markOnboardingComplete
            }
            prefs[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun completeOnboarding() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    // --- Google Account Metadata ---

    suspend fun saveGoogleAccount(account: GoogleAccountInfo) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_CONNECTED] = account.isConnected
            if (account.email != null) prefs[Keys.GOOGLE_EMAIL] = account.email else prefs.remove(Keys.GOOGLE_EMAIL)
            if (account.displayName != null) prefs[Keys.GOOGLE_DISPLAY_NAME] = account.displayName else prefs.remove(Keys.GOOGLE_DISPLAY_NAME)
            if (account.subjectId != null) prefs[Keys.GOOGLE_SUBJECT_ID] = account.subjectId else prefs.remove(Keys.GOOGLE_SUBJECT_ID)
            if (account.connectedAtMillis != null) prefs[Keys.GOOGLE_CONNECTED_AT] = account.connectedAtMillis else prefs.remove(Keys.GOOGLE_CONNECTED_AT)
            prefs[Keys.GOOGLE_STORAGE_LOCATION] = account.storageLocation.storageKey
            if (account.visibleFolderId != null) prefs[Keys.GOOGLE_VISIBLE_FOLDER_ID] = account.visibleFolderId else prefs.remove(Keys.GOOGLE_VISIBLE_FOLDER_ID)
            prefs[Keys.GOOGLE_NEEDS_REAUTH] = account.needsReauth
        }
    }

    suspend fun setGoogleNeedsReauth(needsReauth: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_NEEDS_REAUTH] = needsReauth
        }
    }

    suspend fun setDriveStorageLocation(location: DriveStorageLocation, visibleFolderId: String? = null) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_STORAGE_LOCATION] = location.storageKey
            if (visibleFolderId != null) {
                prefs[Keys.GOOGLE_VISIBLE_FOLDER_ID] = visibleFolderId
            }
        }
    }

    suspend fun clearGoogleAccount() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_CONNECTED] = false
            prefs.remove(Keys.GOOGLE_EMAIL)
            prefs.remove(Keys.GOOGLE_DISPLAY_NAME)
            prefs.remove(Keys.GOOGLE_SUBJECT_ID)
            prefs.remove(Keys.GOOGLE_CONNECTED_AT)
            prefs.remove(Keys.GOOGLE_VISIBLE_FOLDER_ID)
            prefs[Keys.GOOGLE_NEEDS_REAUTH] = false
            prefs[Keys.AUTO_BACKUP_ENABLED] = false
            prefs.remove(Keys.NEXT_SCHEDULED_BACKUP_MS)
        }
    }

    // --- Cloud Backup Settings & Metadata ---

    suspend fun updateCloudBackupSchedule(
        autoBackupEnabled: Boolean,
        frequency: BackupFrequency,
        hour: Int,
        minute: Int,
        weeklyDayOfWeek: Int,
        monthlyDayOfMonth: Int,
        wifiOnly: Boolean,
        nextScheduledMillis: Long?
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = autoBackupEnabled
            prefs[Keys.BACKUP_FREQUENCY] = frequency.storageKey
            prefs[Keys.BACKUP_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.BACKUP_MINUTE] = minute.coerceIn(0, 59)
            prefs[Keys.BACKUP_WEEKLY_DOW] = weeklyDayOfWeek.coerceIn(1, 7)
            prefs[Keys.BACKUP_MONTHLY_DOM] = monthlyDayOfMonth.coerceIn(1, 31)
            prefs[Keys.BACKUP_WIFI_ONLY] = wifiOnly
            if (nextScheduledMillis != null && autoBackupEnabled) {
                prefs[Keys.NEXT_SCHEDULED_BACKUP_MS] = nextScheduledMillis
            } else {
                prefs.remove(Keys.NEXT_SCHEDULED_BACKUP_MS)
            }
        }
    }

    suspend fun updateNextScheduledBackup(nextMillis: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (nextMillis != null) {
                prefs[Keys.NEXT_SCHEDULED_BACKUP_MS] = nextMillis
            } else {
                prefs.remove(Keys.NEXT_SCHEDULED_BACKUP_MS)
            }
        }
    }

    suspend fun updateRetentionPolicy(daily: Int, weekly: Int, monthly: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RETAIN_DAILY] = daily.coerceIn(1, 30)
            prefs[Keys.RETAIN_WEEKLY] = weekly.coerceIn(1, 12)
            prefs[Keys.RETAIN_MONTHLY] = monthly.coerceIn(1, 24)
        }
    }

    suspend fun setBackupEncryptionEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BACKUP_ENCRYPTION_ENABLED] = enabled
        }
    }

    suspend fun recordBackupSuccess(
        timestampMillis: Long,
        sizeBytes: Long,
        fileName: String,
        triggerType: BackupTriggerType
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_MS] = timestampMillis
            prefs[Keys.LAST_BACKUP_SIZE] = sizeBytes
            prefs[Keys.LAST_BACKUP_FILENAME] = fileName
            prefs[Keys.LAST_BACKUP_TYPE] = triggerType.storageKey
            prefs[Keys.LAST_BACKUP_STATUS] = "Success"
            prefs.remove(Keys.LAST_BACKUP_ERROR)
        }
    }

    suspend fun recordBackupFailure(status: String, errorMessage: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_STATUS] = status
            prefs[Keys.LAST_BACKUP_ERROR] = errorMessage.take(240)
        }
    }

    suspend fun touchLocalDataModified(timestampMillis: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LOCAL_DATA_MODIFIED_MS] = timestampMillis
        }
    }

    // --- Android Keystore-Wrapped Passphrase Ciphertext Storage ---

    suspend fun saveWrappedPassphrase(ciphertextB64: String, ivB64: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WRAPPED_PASSPHRASE_B64] = ciphertextB64
            prefs[Keys.WRAPPED_PASSPHRASE_IV_B64] = ivB64
        }
    }

    suspend fun getWrappedPassphrase(): Pair<String, String>? {
        val prefs = context.settingsDataStore.data.first()
        val ct = prefs[Keys.WRAPPED_PASSPHRASE_B64]
        val iv = prefs[Keys.WRAPPED_PASSPHRASE_IV_B64]
        return if (!ct.isNullOrBlank() && !iv.isNullOrBlank()) ct to iv else null
    }

    suspend fun clearWrappedPassphrase() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.WRAPPED_PASSPHRASE_B64)
            prefs.remove(Keys.WRAPPED_PASSPHRASE_IV_B64)
        }
    }

    // --- Live Timer & App Preferences ---

    suspend fun startActiveTimer(activityType: ActivityType, startDateTimeMillis: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_TIMER_ACTIVITY] = activityType.storageKey
            prefs[Keys.ACTIVE_TIMER_START_MS] = startDateTimeMillis
            prefs[Keys.ACTIVE_TIMER_IS_PAUSED] = false
            prefs[Keys.ACTIVE_TIMER_ACCUMULATED_MS] = 0L
            prefs[Keys.ACTIVE_TIMER_LAST_RESUME_MS] = startDateTimeMillis
            prefs.remove(Keys.ACTIVE_TIMER_PAUSED_AT_MS)
            prefs.remove(Keys.ACTIVE_TIMER_SEGMENTS)
        }
    }

    suspend fun getActiveTimerOnce(): ActiveSessionTimer? {
        return parseActiveTimer(context.settingsDataStore.data.first())
    }

    /**
     * Atomically pauses the persisted active timer inside DataStore.
     * Returns the updated timer, or null if no timer is currently active.
     */
    suspend fun pauseActiveTimer(pauseMillis: Long = System.currentTimeMillis()): ActiveSessionTimer? {
        var result: ActiveSessionTimer? = null
        context.settingsDataStore.edit { prefs ->
            val current = parseActiveTimer(prefs) ?: return@edit
            val updated = current.pausedAt(pauseMillis)
            writeActiveTimer(prefs, updated)
            result = updated
        }
        return result
    }

    /**
     * Atomically resumes the persisted active timer inside DataStore.
     * Returns the updated timer, or null if no timer is currently active.
     */
    suspend fun resumeActiveTimer(resumeMillis: Long = System.currentTimeMillis()): ActiveSessionTimer? {
        var result: ActiveSessionTimer? = null
        context.settingsDataStore.edit { prefs ->
            val current = parseActiveTimer(prefs) ?: return@edit
            val updated = current.resumedAt(resumeMillis)
            writeActiveTimer(prefs, updated)
            result = updated
        }
        return result
    }

    /**
     * Atomically toggles pause/resume on the persisted active timer inside DataStore.
     */
    suspend fun togglePauseResumeActiveTimer(nowMillis: Long = System.currentTimeMillis()): ActiveSessionTimer? {
        var result: ActiveSessionTimer? = null
        context.settingsDataStore.edit { prefs ->
            val current = parseActiveTimer(prefs) ?: return@edit
            val updated = if (current.isPaused) current.resumedAt(nowMillis) else current.pausedAt(nowMillis)
            writeActiveTimer(prefs, updated)
            result = updated
        }
        return result
    }

    private fun writeActiveTimer(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        timer: ActiveSessionTimer
    ) {
        prefs[Keys.ACTIVE_TIMER_ACTIVITY] = timer.activityType.storageKey
        prefs[Keys.ACTIVE_TIMER_START_MS] = timer.startDateTimeMillis
        prefs[Keys.ACTIVE_TIMER_IS_PAUSED] = timer.isPaused
        prefs[Keys.ACTIVE_TIMER_ACCUMULATED_MS] = timer.accumulatedActiveMillis
        if (timer.lastResumeMillis != null) {
            prefs[Keys.ACTIVE_TIMER_LAST_RESUME_MS] = timer.lastResumeMillis
        } else {
            prefs.remove(Keys.ACTIVE_TIMER_LAST_RESUME_MS)
        }
        if (timer.pausedAtMillis != null) {
            prefs[Keys.ACTIVE_TIMER_PAUSED_AT_MS] = timer.pausedAtMillis
        } else {
            prefs.remove(Keys.ACTIVE_TIMER_PAUSED_AT_MS)
        }
        val encoded = SessionTimerUtils.encodeSegments(timer.completedSegments)
        if (encoded.isNotEmpty()) {
            prefs[Keys.ACTIVE_TIMER_SEGMENTS] = encoded
        } else {
            prefs.remove(Keys.ACTIVE_TIMER_SEGMENTS)
        }
    }

    suspend fun clearActiveTimer() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_TIMER_ACTIVITY)
            prefs.remove(Keys.ACTIVE_TIMER_START_MS)
            prefs.remove(Keys.ACTIVE_TIMER_IS_PAUSED)
            prefs.remove(Keys.ACTIVE_TIMER_ACCUMULATED_MS)
            prefs.remove(Keys.ACTIVE_TIMER_LAST_RESUME_MS)
            prefs.remove(Keys.ACTIVE_TIMER_PAUSED_AT_MS)
            prefs.remove(Keys.ACTIVE_TIMER_SEGMENTS)
        }
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.settingsDataStore.edit {
            it[Keys.THEME] = theme.storageKey
            it[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setTimeFormat(format: TimeFormatPreference) {
        context.settingsDataStore.edit {
            it[Keys.TIME_FORMAT] = format.storageKey
            it[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setWeekStartDay(weekStartDay: WeekStartDay) {
        context.settingsDataStore.edit {
            it[Keys.WEEK_START] = weekStartDay.storageKey
            it[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun updateActivityConfig(type: ActivityType, customName: String, iconKey: ActivityIconKey) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.activityName(type)] = customName.trim().ifEmpty { type.defaultDisplayName }
            prefs[Keys.activityIcon(type)] = iconKey.key
            prefs[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun resetActivityConfigs() {
        context.settingsDataStore.edit { prefs ->
            ActivityType.entries.forEach { type ->
                prefs.remove(Keys.activityName(type))
                prefs.remove(Keys.activityIcon(type))
            }
            prefs[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun updateEconomyConfig(config: EconomyConfig) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_MIN_STUDY_MIN] = config.dailyMinStudyMinutes.coerceIn(60, 960)
            prefs[Keys.OVERDUE_DECAY_PCT] = config.overdueDecayPercentPerDay.coerceIn(1.0, 25.0)
            prefs[Keys.NORMAL_SOCIAL_PENALTY] = config.normalSocialPenaltyPer10Min.coerceIn(0.01, 1.0)
            prefs[Keys.ALLOW_NEGATIVE_BALANCE] = config.allowNegativeBalance
            if (config.challenge1StartDateIso.isNullOrBlank()) {
                prefs.remove(Keys.CHALLENGE_1_START_ISO)
            } else {
                prefs[Keys.CHALLENGE_1_START_ISO] = config.challenge1StartDateIso
            }
            prefs[Keys.LOCAL_DATA_MODIFIED_MS] = System.currentTimeMillis()
        }
    }

    suspend fun clearChallengeStartDate() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.CHALLENGE_1_START_ISO)
        }
    }

    suspend fun applyImportedSettings(
        settings: AppSettings,
        importedProfile: UserProfile? = null,
        importedBackupSchedule: CloudBackupSettings? = null,
        restoredTimestampMillis: Long = System.currentTimeMillis()
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME] = settings.theme.storageKey
            prefs[Keys.TIME_FORMAT] = settings.timeFormat.storageKey
            prefs[Keys.WEEK_START] = settings.weekStartDay.storageKey
            ActivityType.entries.forEach { type ->
                val cfg = settings.configFor(type)
                prefs[Keys.activityName(type)] = cfg.displayName
                prefs[Keys.activityIcon(type)] = cfg.iconKey.key
            }
            prefs[Keys.DAILY_MIN_STUDY_MIN] = settings.economyConfig.dailyMinStudyMinutes
            prefs[Keys.OVERDUE_DECAY_PCT] = settings.economyConfig.overdueDecayPercentPerDay
            prefs[Keys.NORMAL_SOCIAL_PENALTY] = settings.economyConfig.normalSocialPenaltyPer10Min
            prefs[Keys.ALLOW_NEGATIVE_BALANCE] = settings.economyConfig.allowNegativeBalance
            if (settings.economyConfig.challenge1StartDateIso.isNullOrBlank()) {
                prefs.remove(Keys.CHALLENGE_1_START_ISO)
            } else {
                prefs[Keys.CHALLENGE_1_START_ISO] = settings.economyConfig.challenge1StartDateIso
            }
            if (importedProfile != null) {
                if (importedProfile.name.isNotBlank()) {
                    prefs[Keys.USER_NAME] = importedProfile.name.trim().take(UserProfile.MAX_NAME_LENGTH)
                }
                if (importedProfile.primaryAim.isNotBlank()) {
                    prefs[Keys.PRIMARY_AIM] = importedProfile.primaryAim.trim().take(UserProfile.MAX_AIM_LENGTH)
                }
                if (importedProfile.onboardingCompleted || importedProfile.name.isNotBlank()) {
                    prefs[Keys.ONBOARDING_COMPLETED] = true
                }
            }
            if (importedBackupSchedule != null) {
                prefs[Keys.BACKUP_FREQUENCY] = importedBackupSchedule.frequency.storageKey
                prefs[Keys.BACKUP_HOUR] = importedBackupSchedule.scheduledHour.coerceIn(0, 23)
                prefs[Keys.BACKUP_MINUTE] = importedBackupSchedule.scheduledMinute.coerceIn(0, 59)
                prefs[Keys.BACKUP_WEEKLY_DOW] = importedBackupSchedule.weeklyDayOfWeek.coerceIn(1, 7)
                prefs[Keys.BACKUP_MONTHLY_DOM] = importedBackupSchedule.monthlyDayOfMonth.coerceIn(1, 31)
                prefs[Keys.BACKUP_WIFI_ONLY] = importedBackupSchedule.wifiOnly
                prefs[Keys.RETAIN_DAILY] = importedBackupSchedule.retainDailyCount.coerceIn(1, 30)
                prefs[Keys.RETAIN_WEEKLY] = importedBackupSchedule.retainWeeklyCount.coerceIn(1, 12)
                prefs[Keys.RETAIN_MONTHLY] = importedBackupSchedule.retainMonthlyCount.coerceIn(1, 24)
            }
            prefs[Keys.LOCAL_DATA_MODIFIED_MS] = restoredTimestampMillis
        }
    }
}
