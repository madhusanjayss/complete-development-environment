package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

/**
 * Generic user profile captured during first-launch onboarding and editable in Settings.
 */
data class UserProfile(
    val name: String = "",
    val primaryAim: String = "",
    val onboardingCompleted: Boolean = false
) {
    val displayNameOrFallback: String
        get() = name.trim()

    val hasName: Boolean
        get() = name.trim().isNotEmpty()

    val hasAim: Boolean
        get() = primaryAim.trim().isNotEmpty()

    companion object {
        const val MIN_NAME_LENGTH = 2
        const val MAX_NAME_LENGTH = 60
        const val MAX_AIM_LENGTH = 160

        fun validateName(raw: String): String? {
            val cleaned = raw.trim()
            if (cleaned.isEmpty()) return "Please enter your name."
            if (cleaned.length < MIN_NAME_LENGTH) return "Name must be at least $MIN_NAME_LENGTH characters."
            if (cleaned.length > MAX_NAME_LENGTH) return "Name must be $MAX_NAME_LENGTH characters or fewer."
            if (cleaned.any { it.isISOControl() }) return "Name contains unsupported characters."
            return null
        }

        fun validateAim(raw: String): String? {
            val cleaned = raw.trim()
            if (cleaned.length > MAX_AIM_LENGTH) return "Aim must be $MAX_AIM_LENGTH characters or fewer."
            if (cleaned.any { it.isISOControl() && it != '\n' }) return "Aim contains unsupported characters."
            return null
        }
    }
}

enum class BackupFrequency(val storageKey: String, val label: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MONTHLY("monthly", "Monthly");

    companion object {
        fun fromKey(key: String?): BackupFrequency =
            entries.firstOrNull { it.storageKey == key?.lowercase(Locale.US) } ?: DAILY
    }
}

enum class BackupTriggerType(val storageKey: String, val label: String) {
    MANUAL("MANUAL", "Manual"),
    AUTOMATIC("AUTOMATIC", "Automatic");

    companion object {
        fun fromKey(key: String?): BackupTriggerType =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: MANUAL
    }
}

enum class DriveStorageLocation(val storageKey: String, val label: String) {
    APP_DATA_FOLDER("app_data", "Private App Data"),
    VISIBLE_BACKUP_FOLDER("visible_folder", "Life Progress Backups Folder");

    companion object {
        fun fromKey(key: String?): DriveStorageLocation =
            entries.firstOrNull { it.storageKey == key } ?: APP_DATA_FOLDER
    }
}

enum class GoogleConnectionStatus(val label: String) {
    DISCONNECTED("Not Connected"),
    CONNECTED("Connected"),
    NEEDS_REAUTH("Reconnect Required"),
    OFFLINE("Offline")
}

/**
 * Persisted non-secret Google account metadata.
 * Access tokens are NEVER persisted in DataStore or SharedPreferences; they are requested
 * on-demand in memory via Google Identity AuthorizationClient.
 */
data class GoogleAccountInfo(
    val isConnected: Boolean = false,
    val email: String? = null,
    val displayName: String? = null,
    val subjectId: String? = null,
    val connectedAtMillis: Long? = null,
    val storageLocation: DriveStorageLocation = DriveStorageLocation.APP_DATA_FOLDER,
    val visibleFolderId: String? = null,
    val needsReauth: Boolean = false
) {
    val connectionStatus: GoogleConnectionStatus
        get() = when {
            !isConnected -> GoogleConnectionStatus.DISCONNECTED
            needsReauth -> GoogleConnectionStatus.NEEDS_REAUTH
            else -> GoogleConnectionStatus.CONNECTED
        }
}

data class CloudBackupSettings(
    val autoBackupEnabled: Boolean = false,
    val frequency: BackupFrequency = BackupFrequency.DAILY,
    val scheduledHour: Int = 22,       // Default 10:00 PM
    val scheduledMinute: Int = 0,
    val weeklyDayOfWeek: Int = 7,      // ISO 1=Monday..7=Sunday (default Sunday)
    val monthlyDayOfMonth: Int = 1,    // 1..31 (default 1st of month)
    val wifiOnly: Boolean = false,
    val encryptionEnabled: Boolean = true,
    val hasStoredRecoveryPassphrase: Boolean = false,
    val lastSuccessfulBackupMillis: Long? = null,
    val lastBackupSizeBytes: Long? = null,
    val lastBackupFileName: String? = null,
    val lastBackupType: BackupTriggerType? = null,
    val lastBackupStatus: String? = null,
    val lastBackupError: String? = null,
    val nextScheduledBackupMillis: Long? = null,
    val retainDailyCount: Int = 7,
    val retainWeeklyCount: Int = 4,
    val retainMonthlyCount: Int = 6,
    val localDataModifiedAtMillis: Long = 0L
) {
    val scheduledTimeOfDay: TimeOfDay
        get() = TimeOfDay(scheduledHour.coerceIn(0, 23), scheduledMinute.coerceIn(0, 59))

    fun frequencySummary(timeFormat: TimeFormatPreference): String {
        val timeLabel = scheduledTimeOfDay.format(timeFormat)
        return when (frequency) {
            BackupFrequency.DAILY -> "Every day at $timeLabel"
            BackupFrequency.WEEKLY -> "Every ${isoDayOfWeekName(weeklyDayOfWeek)} at $timeLabel"
            BackupFrequency.MONTHLY -> "Every ${ordinalDay(monthlyDayOfMonth)} of the month at $timeLabel"
        }
    }

    companion object {
        fun isoDayOfWeekName(isoDay: Int): String = when (isoDay) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            7 -> "Sunday"
            else -> "Sunday"
        }

        fun isoDayOfWeekShort(isoDay: Int): String = isoDayOfWeekName(isoDay).take(3)

        fun ordinalDay(day: Int): String {
            val d = day.coerceIn(1, 31)
            val suffix = when {
                d in 11..13 -> "th"
                d % 10 == 1 -> "st"
                d % 10 == 2 -> "nd"
                d % 10 == 3 -> "rd"
                else -> "th"
            }
            return "$d$suffix"
        }
    }
}

enum class CloudBackupStatus(val label: String) {
    VALID("Valid"),
    ENCRYPTED("Encrypted"),
    LEGACY("Legacy Format"),
    CORRUPTED("Corrupted"),
    UNSUPPORTED_VERSION("Newer App Required")
}

/**
 * Metadata representing a backup snapshot discovered on Google Drive.
 */
data class CloudBackupFile(
    val fileId: String,
    val fileName: String,
    val createdAtMillis: Long,
    val modifiedAtMillis: Long,
    val sizeBytes: Long,
    val appVersion: String,
    val schemaVersion: Int,
    val backupType: BackupTriggerType,
    val encrypted: Boolean,
    val sessionCount: Int?,
    val deviceName: String?,
    val status: CloudBackupStatus,
    val validationMessage: String? = null,
    val accountEmail: String? = null,
    val isNewerThanLocal: Boolean = false,
    val storageLocation: DriveStorageLocation = DriveStorageLocation.APP_DATA_FOLDER
) {
    val isRestorable: Boolean
        get() = status == CloudBackupStatus.VALID ||
            status == CloudBackupStatus.ENCRYPTED ||
            status == CloudBackupStatus.LEGACY
}

data class BackupDiscoveryResult(
    val accountEmail: String?,
    val backups: List<CloudBackupFile>,
    val latestValidBackup: CloudBackupFile?,
    val localDataModifiedAtMillis: Long,
    val localSessionCount: Int,
    val checkedAtMillis: Long = System.currentTimeMillis()
) {
    val hasValidBackup: Boolean get() = latestValidBackup != null
}

enum class BackupConflictDirection {
    CLOUD_NEWER_THAN_LOCAL,
    LOCAL_NEWER_THAN_CLOUD,
    IN_SYNC
}

data class BackupConflictInfo(
    val direction: BackupConflictDirection,
    val cloudTimestampMillis: Long,
    val localTimestampMillis: Long,
    val cloudFile: CloudBackupFile?
)

sealed interface BackupOperationState {
    data object Idle : BackupOperationState
    data class Running(
        val stageLabel: String,
        val progressFraction: Float? = null // null = indeterminate, 0f..1f = determinate
    ) : BackupOperationState

    data class Success(val message: String, val timestampMillis: Long = System.currentTimeMillis()) : BackupOperationState
    data class Error(
        val message: String,
        val needsReauth: Boolean = false,
        val isOffline: Boolean = false,
        val isConfigurationMissing: Boolean = false
    ) : BackupOperationState
}

object BackupFormatters {
    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "—"
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB")
        val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(1, units.size)
        val value = bytes / 1024.0.pow(exp.toDouble())
        return String.format(Locale.US, "%.1f %s", value, units[exp - 1])
    }

    fun formatTimestamp(millis: Long?, timeFormat: TimeFormatPreference): String {
        if (millis == null || millis <= 0L) return "Never"
        val pattern = if (timeFormat == TimeFormatPreference.HOUR_24) {
            "MMM d, yyyy • HH:mm"
        } else {
            "MMM d, yyyy • h:mm a"
        }
        return SimpleDateFormat(pattern, Locale.US).format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
    }

    fun formatTimeOnly(millis: Long, timeFormat: TimeFormatPreference): String {
        val pattern = if (timeFormat == TimeFormatPreference.HOUR_24) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.US).format(Date(millis))
    }
}
