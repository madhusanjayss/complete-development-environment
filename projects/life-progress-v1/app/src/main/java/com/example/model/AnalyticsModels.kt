package com.example.model

import com.example.data.SessionEntity

enum class AppDestination {
    HOME,
    PROGRESS,
    REWARDS,
    HISTORY,
    SETTINGS,
    ECONOMY,
    BACKUP_HISTORY
}

enum class ProgressPeriod {
    WEEK,
    MONTH,
    YEAR
}

enum class BarAggregation {
    DAILY,
    WEEKLY,
    MONTHLY
}

enum class HistoryRangeFilter(val label: String) {
    ALL("All"),
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

/**
 * Projection of a [SessionEntity] onto a single calendar day.
 * Sessions crossing midnight produce one slice on the start day and one on the next day.
 */
data class DaySlice(
    val sessionId: String,
    val activityType: ActivityType,
    val day: LocalDay,
    val startMinuteOfDay: Int, // 0..1440
    val endMinuteOfDay: Int,   // 0..1440
    val originalSession: SessionEntity,
    val isCrossMidnightSegment: Boolean
) {
    val durationMinutes: Int get() = (endMinuteOfDay - startMinuteOfDay).coerceAtLeast(0)
}

data class ActivityDayStat(
    val activityType: ActivityType,
    val totalMinutes: Int,
    val sessionCount: Int,
    val percentageOfDay: Float, // 0f..100f
    val sessions: List<SessionEntity>
)

data class DailySummary(
    val day: LocalDay,
    val activityStats: Map<ActivityType, ActivityDayStat>,
    val totalStudyMinutes: Int,
    val totalEntertainmentMinutes: Int,
    val totalSleepMinutes: Int,
    val totalTrackedMinutes: Int,
    val unallocatedMinutes: Int,
    val timelineSlices: List<DaySlice>
)

/**
 * Current-day elapsed-time budget calculated strictly up to local "now", leaving
 * [DailySummary] compatible with historical days and other screens.
 *
 * - [elapsedMinutes]: minutes since local midnight
 * - [allocatedMinutes]: total active allocated minutes up to now (excluding future and paused time)
 * - [unallocatedMinutes]: max(0, elapsedMinutes - allocatedMinutes)
 * - [timeLeftTodayMinutes]: minutes until next local midnight
 */
data class CurrentDayTimeBudget(
    val day: LocalDay,
    val elapsedMinutes: Int,
    val allocatedMinutes: Int,
    val unallocatedMinutes: Int,
    val timeLeftTodayMinutes: Int,
    val runningSessionMinutesToday: Int,
    val totalDayMinutes: Int
)

data class MultiSeriesDayPoint(
    val label: String,
    val fullLabel: String,
    val day: LocalDay?,
    val minutesByActivity: Map<ActivityType, Int>
)

data class StackedBarEntry(
    val label: String,
    val fullLabel: String,
    val minutesByActivity: Map<ActivityType, Int>
) {
    val totalMinutes: Int get() = minutesByActivity.values.sum()
}

data class PeriodComparison(
    val currentStudyMinutes: Int,
    val previousStudyMinutes: Int,
    val deltaPercent: Float?, // null when previous == 0 and current == 0
    val isImprovement: Boolean
)

data class WeeklyAnalytics(
    val startDay: LocalDay,
    val endDay: LocalDay,
    val minutesByActivity: Map<ActivityType, Int>,
    val totalTrackedMinutes: Int,
    val dailyAverageStudyMinutes: Int,
    val dailyAverageEntertainmentMinutes: Int,
    val mostProductiveDay: Pair<LocalDay, Int>?,
    val leastProductiveDay: Pair<LocalDay, Int>?,
    val dailyBars: List<StackedBarEntry>,
    val lineSeries: List<MultiSeriesDayPoint>,
    val comparisonWithPreviousWeek: PeriodComparison
)

data class MonthlyAnalytics(
    val year: Int,
    val month: Int,
    val minutesByActivity: Map<ActivityType, Int>,
    val totalTrackedMinutes: Int,
    val totalEntertainmentMinutes: Int,
    val dailyAverageStudyMinutes: Int,
    val dailyAverageSleepMinutes: Int,
    val bestDay: Pair<LocalDay, Int>?,
    val bestWeekLabel: String?,
    val bestWeekStudyMinutes: Int,
    val dailyStudyBars: List<StackedBarEntry>,
    val weeklyStackedBars: List<StackedBarEntry>,
    val lineSeries: List<MultiSeriesDayPoint>,
    val studyHeatmap: Map<LocalDay, Int>,
    val comparisonWithPreviousMonth: PeriodComparison
)

data class YearlyAnalytics(
    val year: Int,
    val minutesByActivity: Map<ActivityType, Int>,
    val totalTrackedMinutes: Int,
    val dailyAverageStudyMinutes: Int,
    val dailyAverageSleepMinutes: Int,
    val monthlyBars: List<StackedBarEntry>,
    val monthlyLineSeries: List<MultiSeriesDayPoint>,
    val bestStudyMonth: Pair<Int, Int>?,   // month (1..12) to minutes
    val lowestStudyMonth: Pair<Int, Int>?, // month (1..12) to minutes
    val studyConsistencyPercent: Float,    // % of days up to today (or in year) with study > 0
    val activeStudyDays: Int,
    val totalEvaluatedDays: Int,
    val yearlyStudyHeatmap: Map<LocalDay, Int>,
    val comparisonWithPreviousYear: PeriodComparison
)

data class HistoryDayGroup(
    val day: LocalDay,
    val sessions: List<SessionEntity>,
    val totalMinutes: Int
)

sealed interface SessionValidationResult {
    data class Valid(
        val durationMinutes: Int,
        val crossesMidnight: Boolean,
        val overlappingSessions: List<SessionEntity>
    ) : SessionValidationResult

    data class Invalid(val message: String) : SessionValidationResult
}
