package com.example.model

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * Timezone-safe local calendar date compatible with API 24+ without desugaring.
 * Month is 1..12, day is 1..31.
 */
data class LocalDay(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<LocalDay> {

    override fun compareTo(other: LocalDay): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    val isoString: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun plusDays(days: Int): LocalDay {
        val cal = GregorianCalendar(year, month - 1, day)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return LocalDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun minusDays(days: Int): LocalDay = plusDays(-days)

    fun plusMonths(months: Int): LocalDay {
        val cal = GregorianCalendar(year, month - 1, 1)
        cal.add(Calendar.MONTH, months)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return LocalDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = day.coerceAtMost(maxDay)
        )
    }

    fun daysInMonth(): Int {
        val cal = GregorianCalendar(year, month - 1, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 1 = Monday .. 7 = Sunday */
    fun isoDayOfWeek(): Int {
        val cal = GregorianCalendar(year, month - 1, day)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun dayOfWeekName(): String = when (isoDayOfWeek()) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> ""
    }

    fun dayOfWeekShort(): String = dayOfWeekName().take(3)

    fun monthName(): String = MONTH_NAMES.getOrElse(month - 1) { "" }

    fun monthShortName(): String = monthName().take(3)

    fun formatLong(): String = "${monthName()} $day, $year"

    fun formatUpperHeader(): String = "${monthName().uppercase(Locale.US)} $day, $year"

    fun formatShort(): String = "${monthShortName()} $day"

    fun formatMonthYear(): String = "${monthName()} $year"

    fun startOfDayMillis(timeZone: TimeZone = TimeZone.getDefault()): Long {
        return toEpochMillis(0, 0, timeZone)
    }

    fun endOfDayExclusiveMillis(timeZone: TimeZone = TimeZone.getDefault()): Long {
        return plusDays(1).startOfDayMillis(timeZone)
    }

    fun toEpochMillis(hour: Int, minute: Int, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone)
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun daysUntil(other: LocalDay): Int {
        val thisUtc = GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        val otherUtc = GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(other.year, other.month - 1, other.day, 12, 0, 0)
        }
        return ((otherUtc.timeInMillis - thisUtc.timeInMillis) / 86_400_000L).toInt()
    }

    fun startOfWeek(weekStartDay: WeekStartDay): LocalDay {
        val currentDow = isoDayOfWeek() // 1..7
        val startDow = weekStartDay.isoDayOfWeek // 1, 6, or 7
        val diff = (currentDow - startDow + 7) % 7
        return minusDays(diff)
    }

    companion object {
        private val MONTH_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        fun monthShortName(month: Int): String = MONTH_NAMES.getOrElse(month - 1) { "" }.take(3)
        fun monthFullName(month: Int): String = MONTH_NAMES.getOrElse(month - 1) { "" }

        fun today(timeZone: TimeZone = TimeZone.getDefault()): LocalDay {
            return fromEpochMillis(System.currentTimeMillis(), timeZone)
        }

        fun fromEpochMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): LocalDay {
            val cal = Calendar.getInstance(timeZone)
            cal.timeInMillis = millis
            return LocalDay(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseIso(iso: String): LocalDay? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return LocalDay(y, m, d)
        }
    }
}

data class TimeOfDay(
    val hour: Int,   // 0..23
    val minute: Int  // 0..59
) {
    val totalMinutes: Int get() = hour * 60 + minute

    fun format(preference: TimeFormatPreference): String {
        return when (preference) {
            TimeFormatPreference.HOUR_24 -> String.format(Locale.US, "%02d:%02d", hour, minute)
            TimeFormatPreference.HOUR_12 -> {
                val period = if (hour < 12) "AM" else "PM"
                val displayHour = when {
                    hour == 0 -> 12
                    hour > 12 -> hour - 12
                    else -> hour
                }
                String.format(Locale.US, "%02d:%02d %s", displayHour, minute, period)
            }
        }
    }

    companion object {
        fun fromEpochMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): TimeOfDay {
            val cal = Calendar.getInstance(timeZone)
            cal.timeInMillis = millis
            return TimeOfDay(
                hour = cal.get(Calendar.HOUR_OF_DAY),
                minute = cal.get(Calendar.MINUTE)
            )
        }

        fun fromMinutesOfDay(minutes: Int): TimeOfDay {
            val clamped = minutes.coerceIn(0, 1439)
            return TimeOfDay(clamped / 60, clamped % 60)
        }
    }
}

enum class ThemePreference(val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): ThemePreference =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class TimeFormatPreference(val storageKey: String) {
    HOUR_12("12h"),
    HOUR_24("24h");

    companion object {
        fun fromKey(key: String?): TimeFormatPreference =
            entries.firstOrNull { it.storageKey == key } ?: HOUR_12
    }
}

enum class WeekStartDay(val storageKey: String, val label: String, val isoDayOfWeek: Int) {
    MONDAY("monday", "Monday", 1),
    SUNDAY("sunday", "Sunday", 7),
    SATURDAY("saturday", "Saturday", 6);

    companion object {
        fun fromKey(key: String?): WeekStartDay =
            entries.firstOrNull { it.storageKey == key } ?: MONDAY
    }
}

data class AppSettings(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.HOUR_12,
    val weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    val activityConfigs: Map<ActivityType, ActivityConfig> = ActivityType.entries.associateWith {
        ActivityConfig(type = it)
    },
    val economyConfig: EconomyConfig = EconomyConfig()
) {
    fun configFor(type: ActivityType): ActivityConfig =
        activityConfigs[type] ?: ActivityConfig(type = type)
}
