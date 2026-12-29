package com.example.backup

import com.example.model.BackupFrequency
import com.example.model.CloudBackupFile
import java.util.Calendar
import java.util.TimeZone

/**
 * Computes exact next calendar-aligned backup timestamps for Daily, Weekly, and Monthly schedules,
 * handling month-end clamping (e.g., 31st -> Feb 28/29 or Apr 30) and timezone changes.
 */
object BackupScheduleCalculator {

    fun computeNextScheduledMillis(
        nowMillis: Long,
        frequency: BackupFrequency,
        hour: Int,
        minute: Int,
        weeklyIsoDayOfWeek: Int = 7, // 1=Mon .. 7=Sun
        monthlyDayOfMonth: Int = 1,  // 1..31
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
        }

        when (frequency) {
            BackupFrequency.DAILY -> {
                if (cal.timeInMillis <= nowMillis) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            BackupFrequency.WEEKLY -> {
                val targetCalendarDay = isoDayToCalendarDay(weeklyIsoDayOfWeek.coerceIn(1, 7))
                val currentCalendarDay = cal.get(Calendar.DAY_OF_WEEK)
                var daysAhead = (targetCalendarDay - currentCalendarDay + 7) % 7
                if (daysAhead == 0 && cal.timeInMillis <= nowMillis) {
                    daysAhead = 7
                }
                cal.add(Calendar.DAY_OF_YEAR, daysAhead)
            }

            BackupFrequency.MONTHLY -> {
                val desiredDay = monthlyDayOfMonth.coerceIn(1, 31)
                setClampedDayOfMonth(cal, desiredDay)
                if (cal.timeInMillis <= nowMillis) {
                    // Move to 1st of next month first so add(MONTH, 1) never skips short months
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.add(Calendar.MONTH, 1)
                    setClampedDayOfMonth(cal, desiredDay)
                }
            }
        }
        return cal.timeInMillis
    }

    private fun setClampedDayOfMonth(cal: Calendar, desiredDay: Int) {
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, desiredDay.coerceAtMost(maxDay))
    }

    private fun isoDayToCalendarDay(isoDay: Int): Int = when (isoDay) {
        1 -> Calendar.MONDAY
        2 -> Calendar.TUESDAY
        3 -> Calendar.WEDNESDAY
        4 -> Calendar.THURSDAY
        5 -> Calendar.FRIDAY
        6 -> Calendar.SATURDAY
        else -> Calendar.SUNDAY
    }
}

/**
 * Retention policy engine for Google Drive backup snapshots.
 *
 * Guarantees:
 * - Retains configurable latest Daily, Weekly, and Monthly valid snapshots.
 * - NEVER deletes the sole remaining valid backup.
 * - NEVER deletes unrecognized/non-restorable files unexpectedly unless explicitly deleted by the user.
 */
object BackupRetentionPolicy {

    fun selectFilesToDelete(
        backups: List<CloudBackupFile>,
        retainDaily: Int = 7,
        retainWeekly: Int = 4,
        retainMonthly: Int = 6,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<CloudBackupFile> {
        val restorable = backups
            .filter { it.isRestorable }
            .sortedByDescending { it.createdAtMillis }

        // Safety rule: never delete the only valid backup
        if (restorable.size <= 1) return emptyList()

        val keepIds = mutableSetOf<String>()
        // Always protect the newest valid backup
        keepIds += restorable.first().fileId

        val safeDaily = retainDaily.coerceAtLeast(1)
        val safeWeekly = retainWeekly.coerceAtLeast(1)
        val safeMonthly = retainMonthly.coerceAtLeast(1)

        // 1. Keep latest valid snapshot per distinct calendar day (up to retainDaily)
        val seenDays = mutableSetOf<String>()
        for (file in restorable) {
            val key = dayBucketKey(file.createdAtMillis, timeZone)
            if (seenDays.add(key)) {
                keepIds += file.fileId
                if (seenDays.size >= safeDaily) break
            }
        }

        // 2. Keep latest valid snapshot per distinct ISO week (up to retainWeekly)
        val seenWeeks = mutableSetOf<String>()
        for (file in restorable) {
            val key = weekBucketKey(file.createdAtMillis, timeZone)
            if (seenWeeks.add(key)) {
                keepIds += file.fileId
                if (seenWeeks.size >= safeWeekly) break
            }
        }

        // 3. Keep latest valid snapshot per distinct calendar month (up to retainMonthly)
        val seenMonths = mutableSetOf<String>()
        for (file in restorable) {
            val key = monthBucketKey(file.createdAtMillis, timeZone)
            if (seenMonths.add(key)) {
                keepIds += file.fileId
                if (seenMonths.size >= safeMonthly) break
            }
        }

        return restorable.filter { it.fileId !in keepIds }
    }

    private fun dayBucketKey(millis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun weekBucketKey(millis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = millis
        }
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    private fun monthBucketKey(millis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}"
    }
}
