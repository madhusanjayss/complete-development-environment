package com.example.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import com.example.model.BackupFrequency
import com.example.model.CloudBackupSettings
import java.util.concurrent.TimeUnit

/**
 * Schedules reliable background Google Drive backups via WorkManager using a single unique
 * calendar-aligned one-time work request that reschedules itself after each run.
 *
 * This guarantees exact Daily, Weekly (chosen weekday), and Monthly (chosen day of month,
 * clamped for short months) timing without duplicate workers.
 */
class BackupScheduler(private val context: Context) {

    fun scheduleNextBackup(
        frequency: BackupFrequency,
        hour: Int,
        minute: Int,
        weeklyIsoDayOfWeek: Int,
        monthlyDayOfMonth: Int,
        wifiOnly: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val nextRunMillis = BackupScheduleCalculator.computeNextScheduledMillis(
            nowMillis = nowMillis,
            frequency = frequency,
            hour = hour,
            minute = minute,
            weeklyIsoDayOfWeek = weeklyIsoDayOfWeek,
            monthlyDayOfMonth = monthlyDayOfMonth
        )
        val initialDelayMs = (nextRunMillis - nowMillis).coerceAtLeast(15_000L)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<BackupWorker>()
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
        return nextRunMillis
    }

    fun scheduleFromSettings(settings: CloudBackupSettings): Long? {
        if (!settings.autoBackupEnabled) {
            cancelScheduledBackups()
            return null
        }
        return scheduleNextBackup(
            frequency = settings.frequency,
            hour = settings.scheduledHour,
            minute = settings.scheduledMinute,
            weeklyIsoDayOfWeek = settings.weeklyDayOfWeek,
            monthlyDayOfMonth = settings.monthlyDayOfMonth,
            wifiOnly = settings.wifiOnly
        )
    }

    fun cancelScheduledBackups() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "life_progress_scheduled_cloud_backup"
        const val WORK_TAG = "life_progress_cloud_backup"
    }
}
