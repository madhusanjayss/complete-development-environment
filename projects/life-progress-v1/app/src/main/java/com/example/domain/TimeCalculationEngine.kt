package com.example.domain

import com.example.data.SessionEntity
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityDayStat
import com.example.model.ActivityType
import com.example.model.CurrentDayTimeBudget
import com.example.model.DailySummary
import com.example.model.DaySlice
import com.example.model.HistoryDayGroup
import com.example.model.HistoryRangeFilter
import com.example.model.LocalDay
import com.example.model.MonthlyAnalytics
import com.example.model.MultiSeriesDayPoint
import com.example.model.PeriodComparison
import com.example.model.SessionTimerUtils
import com.example.model.SessionValidationResult
import com.example.model.StackedBarEntry
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.model.WeekStartDay
import com.example.model.WeeklyAnalytics
import com.example.model.YearlyAnalytics
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Centralized, pure-Kotlin time calculation & analytics engine.
 * Enforces all 10 time calculation rules:
 * 1. Exact start/end duration calculation
 * 2. Cross-midnight session splitting across calendar dates
 * 3. Aggregation of multiple sessions per activity
 * 4. Grouping by actual calendar date in local timezone
 * 5. Respecting user-selected first day of week for weekly reports
 * 6. Calendar month aggregation
 * 7. Calendar year aggregation
 * 8. Incomplete days are never padded or assumed
 * 9. Interval merging avoids double-counting overlapping sessions
 * 10. 24-hour per calendar day cap validation after accounting for overlaps
 */
object TimeCalculationEngine {

    const val MINUTES_PER_DAY = 1440

    /**
     * Computes exact epoch start & end timestamps from a chosen date, start time, and end time.
     * When endTime is earlier than startTime, the session automatically crosses midnight (+1 day).
     */
    fun resolveSessionTimestamps(
        date: LocalDay,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Triple<Long, Long, Boolean> {
        val startMillis = date.toEpochMillis(startTime.hour, startTime.minute, timeZone)
        val crossesMidnight = endTime.totalMinutes < startTime.totalMinutes
        val endDate = if (crossesMidnight) date.plusDays(1) else date
        val endMillis = endDate.toEpochMillis(endTime.hour, endTime.minute, timeZone)
        return Triple(startMillis, endMillis, crossesMidnight)
    }

    fun calculateDurationMinutes(startMillis: Long, endMillis: Long): Int {
        if (endMillis <= startMillis) return 0
        return ((endMillis - startMillis) / 60_000L).toInt()
    }

    /**
     * Sessions can only be added or modified for the current calendar day or its previous day.
     */
    fun isDateEditable(day: LocalDay, today: LocalDay = LocalDay.today()): Boolean {
        val yesterday = today.minusDays(1)
        return day == today || day == yesterday
    }

    /**
     * Returns true when an existing session's start calendar date falls within today or yesterday.
     */
    fun isSessionEditable(
        session: SessionEntity,
        today: LocalDay = LocalDay.today(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val startDay = LocalDay.fromEpochMillis(session.startDateTime, timeZone)
        return isDateEditable(startDay, today)
    }

    /**
     * Validates a candidate session before saving.
     * - Enforces today/yesterday-only editing window when [enforceEditableDateWindow] is true.
     * - Rejects zero/negative duration or duration > 24h.
     * - Prevents exact duplicate entries.
     * - Ensures total tracked time on any calendar day cannot exceed 24 hours after overlaps.
     * - Reports overlapping sessions so the UI can warn the user.
     */
    fun validateSession(
        activityType: ActivityType,
        date: LocalDay,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        existingSessions: List<SessionEntity>,
        editingSessionId: String? = null,
        timeZone: TimeZone = TimeZone.getDefault(),
        enforceEditableDateWindow: Boolean = false,
        today: LocalDay = LocalDay.today()
    ): SessionValidationResult {
        if (enforceEditableDateWindow) {
            if (!isDateEditable(date, today)) {
                val yesterday = today.minusDays(1)
                return SessionValidationResult.Invalid(
                    "Sessions can only be added or modified for today (${today.formatShort()}) or yesterday (${yesterday.formatShort()})."
                )
            }
            if (editingSessionId != null) {
                val original = existingSessions.firstOrNull { it.id == editingSessionId }
                if (original != null && !isSessionEditable(original, today, timeZone)) {
                    return SessionValidationResult.Invalid(
                        "Only sessions from today or yesterday can be modified."
                    )
                }
            }
        }

        if (startTime.totalMinutes == endTime.totalMinutes) {
            return SessionValidationResult.Invalid("Start time and end time cannot be the same.")
        }

        val (startMillis, endMillis, crossesMidnight) = resolveSessionTimestamps(
            date = date,
            startTime = startTime,
            endTime = endTime,
            timeZone = timeZone
        )
        val duration = calculateDurationMinutes(startMillis, endMillis)
        if (duration <= 0) {
            return SessionValidationResult.Invalid("End time must be after start time.")
        }
        if (duration > MINUTES_PER_DAY) {
            return SessionValidationResult.Invalid("A single session cannot exceed 24 hours.")
        }

        val others = existingSessions.filter { it.id != editingSessionId }

        // Prevent exact duplicate sessions
        val duplicate = others.firstOrNull {
            it.activityEnum() == activityType &&
                it.startDateTime == startMillis &&
                it.endDateTime == endMillis
        }
        if (duplicate != null) {
            return SessionValidationResult.Invalid("An identical session is already recorded for this time.")
        }

        // Check if any affected day is already completely full (24h) and this session adds no new unallocated time
        val candidate = SessionEntity(
            id = editingSessionId ?: "__candidate__",
            activityType = activityType.storageKey,
            startDateTime = startMillis,
            endDateTime = endMillis,
            durationMinutes = duration,
            createdAt = 0L,
            updatedAt = 0L
        )
        val candidateSlices = projectSessionToSlices(candidate, timeZone)
        val existingByDay = sliceSessionsByDay(others, timeZone)

        for (slice in candidateSlices) {
            val dayExisting = existingByDay[slice.day].orEmpty()
            val existingMerged = mergedIntervalMinutes(dayExisting.map { it.startMinuteOfDay to it.endMinuteOfDay })
            val combinedMerged = mergedIntervalMinutes(
                (dayExisting + slice).map { it.startMinuteOfDay to it.endMinuteOfDay }
            )
            if (combinedMerged > MINUTES_PER_DAY) {
                return SessionValidationResult.Invalid("Total recorded time cannot exceed 24 hours on ${slice.day.formatShort()}.")
            }
            if (existingMerged >= MINUTES_PER_DAY && combinedMerged == existingMerged) {
                return SessionValidationResult.Invalid("${slice.day.formatShort()} already has 24 hours fully recorded.")
            }
        }

        // Detect overlapping sessions (strict interval overlap: startA < endB && startB < endA)
        val overlapping = others.filter { existing ->
            startMillis < existing.endDateTime && existing.startDateTime < endMillis
        }.sortedBy { it.startDateTime }

        return SessionValidationResult.Valid(
            durationMinutes = duration,
            crossesMidnight = crossesMidnight,
            overlappingSessions = overlapping
        )
    }

    /**
     * Projects a single [SessionEntity] into 1 or more [DaySlice] segments split at local midnight.
     * Respects [SessionEntity.activeSegments] when present so paused intervals are never counted.
     */
    fun projectSessionToSlices(
        session: SessionEntity,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<DaySlice> {
        val activeIntervals = session.activeIntervalsMillis()
        if (activeIntervals.isEmpty()) return emptyList()

        val result = mutableListOf<DaySlice>()
        val overallStartDay = LocalDay.fromEpochMillis(session.startDateTime, timeZone)
        val overallEndDay = LocalDay.fromEpochMillis(
            (session.endDateTime - 1L).coerceAtLeast(session.startDateTime),
            timeZone
        )
        val activity = session.activityEnum()
        val crossesMidnight = overallStartDay != overallEndDay

        var longestSubMinuteDay: LocalDay? = null
        var longestSubMinuteStartMin = 0
        var longestSubMinuteMs = 0L

        for ((intervalStart, intervalEnd) in activeIntervals) {
            if (intervalEnd <= intervalStart) continue
            val startDay = LocalDay.fromEpochMillis(intervalStart, timeZone)
            val endDay = LocalDay.fromEpochMillis((intervalEnd - 1L).coerceAtLeast(intervalStart), timeZone)

            var cursorDay = startDay
            var guard = 0
            while (cursorDay <= endDay && guard < 4) {
                val dayStartMs = cursorDay.startOfDayMillis(timeZone)
                val dayEndMs = cursorDay.endOfDayExclusiveMillis(timeZone)
                val dayMaxMinutes = (((dayEndMs - dayStartMs) / 60_000L).toInt()).coerceIn(1, MINUTES_PER_DAY)

                val segStartMs = maxOf(intervalStart, dayStartMs)
                val segEndMs = minOf(intervalEnd, dayEndMs)

                if (segEndMs > segStartMs) {
                    val segDurationMs = segEndMs - segStartMs
                    val startMin = (((segStartMs - dayStartMs) / 60_000L).toInt()).coerceIn(0, dayMaxMinutes)
                    val endMin = (((segEndMs - dayStartMs) / 60_000L).toInt()).coerceIn(startMin, dayMaxMinutes)
                    if (endMin > startMin) {
                        result += DaySlice(
                            sessionId = session.id,
                            activityType = activity,
                            day = cursorDay,
                            startMinuteOfDay = startMin,
                            endMinuteOfDay = endMin,
                            originalSession = session,
                            isCrossMidnightSegment = crossesMidnight
                        )
                    } else if (segDurationMs > longestSubMinuteMs) {
                        longestSubMinuteMs = segDurationMs
                        longestSubMinuteDay = cursorDay
                        longestSubMinuteStartMin = startMin.coerceAtMost(dayMaxMinutes - 1)
                    }
                }
                cursorDay = cursorDay.plusDays(1)
                guard++
            }
        }

        // Preserve sub-minute active sessions (e.g., 20s + 40s paused segments) as a single 1m slice
        // on their longest segment instead of silently dropping them.
        if (result.isEmpty() && longestSubMinuteDay != null && longestSubMinuteMs > 0L) {
            result += DaySlice(
                sessionId = session.id,
                activityType = activity,
                day = longestSubMinuteDay,
                startMinuteOfDay = longestSubMinuteStartMin,
                endMinuteOfDay = longestSubMinuteStartMin + 1,
                originalSession = session,
                isCrossMidnightSegment = crossesMidnight
            )
        }

        return result.sortedWith(compareBy<DaySlice> { it.day }.thenBy { it.startMinuteOfDay })
    }

    fun sliceSessionsByDay(
        sessions: List<SessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Map<LocalDay, List<DaySlice>> {
        val map = mutableMapOf<LocalDay, MutableList<DaySlice>>()
        for (session in sessions) {
            for (slice in projectSessionToSlices(session, timeZone)) {
                map.getOrPut(slice.day) { mutableListOf() }.add(slice)
            }
        }
        map.values.forEach { list -> list.sortBy { it.startMinuteOfDay } }
        return map
    }

    /**
     * Merges overlapping intervals [start, end) and returns the exact union length in minutes,
     * capped at [MINUTES_PER_DAY]. Guarantees overlapping sessions are never double-counted.
     */
    fun mergedIntervalMinutes(intervals: List<Pair<Int, Int>>): Int {
        if (intervals.isEmpty()) return 0
        val sorted = intervals
            .map { (s, e) -> s.coerceIn(0, MINUTES_PER_DAY) to e.coerceIn(0, MINUTES_PER_DAY) }
            .filter { (s, e) -> e > s }
            .sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })

        if (sorted.isEmpty()) return 0
        var total = 0
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        for (i in 1 until sorted.size) {
            val (nextStart, nextEnd) = sorted[i]
            if (nextStart <= curEnd) {
                if (nextEnd > curEnd) curEnd = nextEnd
            } else {
                total += (curEnd - curStart)
                curStart = nextStart
                curEnd = nextEnd
            }
        }
        total += (curEnd - curStart)
        return total.coerceAtMost(MINUTES_PER_DAY)
    }

    /**
     * Computes exact non-overlapping daily metrics for a single calendar day.
     * Kept untouched for historical days, analytics, and existing callers.
     */
    fun computeDailySummary(
        day: LocalDay,
        allSessions: List<SessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailySummary {
        val daySlices = sliceSessionsByDay(allSessions, timeZone)[day].orEmpty()
        return computeDailySummaryFromSlices(day, daySlices)
    }

    /**
     * Computes the current-day elapsed-time budget strictly up to [nowMillis] in [timeZone]:
     * - `elapsedMinutes = minutesSinceLocalMidnight`
     * - `allocatedMinutes = total active allocated minutes up to now`
     * - `unallocatedMinutes = max(0, elapsedMinutes - allocatedMinutes)`
     * - `timeLeftTodayMinutes = minutesUntilNextLocalMidnight`
     *
     * Rules enforced:
     * - Does not count future sessions (anything after [nowMillis] is clipped/ignored).
     * - Does not count paused time (uses [SessionEntity.activeIntervalsMillis] and
     *   [ActiveSessionTimer.activeIntervals]).
     * - Includes the active timer's elapsed active duration on today up to [nowMillis].
     * - Clips sessions and live timers that cross midnight and merges overlapping intervals in
     *   milliseconds so nothing is double-counted.
     * - Uses actual local day length so DST spring-forward (23h) and fall-back (25h) days stay exact.
     */
    fun computeCurrentDayBudget(
        nowMillis: Long,
        allSessions: List<SessionEntity>,
        activeTimer: ActiveSessionTimer? = null,
        timeZone: TimeZone = TimeZone.getDefault()
    ): CurrentDayTimeBudget {
        val today = LocalDay.fromEpochMillis(nowMillis, timeZone)
        val dayStartMs = today.startOfDayMillis(timeZone)
        val nextDayStartMs = today.endOfDayExclusiveMillis(timeZone)
        val totalDayMinutes = (((nextDayStartMs - dayStartMs) / 60_000L).toInt()).coerceAtLeast(1)

        val clampedNow = nowMillis.coerceIn(dayStartMs, nextDayStartMs)
        val elapsedMinutes = (((clampedNow - dayStartMs) / 60_000L).toInt()).coerceIn(0, totalDayMinutes)
        val timeLeftTodayMinutes = (totalDayMinutes - elapsedMinutes).coerceAtLeast(0)

        val allClippedIntervals = mutableListOf<Pair<Long, Long>>()
        for (session in allSessions) {
            for ((segStart, segEnd) in session.activeIntervalsMillis()) {
                if (segStart >= clampedNow || segEnd <= dayStartMs) continue
                val clippedStart = maxOf(segStart, dayStartMs)
                val clippedEnd = minOf(segEnd, clampedNow)
                if (clippedEnd > clippedStart) {
                    allClippedIntervals += clippedStart to clippedEnd
                }
            }
        }

        val timerClippedIntervals = mutableListOf<Pair<Long, Long>>()
        if (activeTimer != null) {
            for (seg in activeTimer.activeIntervals(clampedNow)) {
                if (seg.startMillis >= clampedNow || seg.endMillis <= dayStartMs) continue
                val clippedStart = maxOf(seg.startMillis, dayStartMs)
                val clippedEnd = minOf(seg.endMillis, clampedNow)
                if (clippedEnd > clippedStart) {
                    val pair = clippedStart to clippedEnd
                    timerClippedIntervals += pair
                    allClippedIntervals += pair
                }
            }
        }

        val allocatedMillis = SessionTimerUtils.mergedActiveDurationMillis(allClippedIntervals)
        val runningMillisToday = SessionTimerUtils.mergedActiveDurationMillis(timerClippedIntervals)

        val allocatedMinutes = (allocatedMillis / 60_000L).toInt().coerceIn(0, totalDayMinutes)
        val runningMinutesToday = (runningMillisToday / 60_000L).toInt().coerceIn(0, totalDayMinutes)
        val unallocatedMinutes = (elapsedMinutes - allocatedMinutes).coerceAtLeast(0)

        return CurrentDayTimeBudget(
            day = today,
            elapsedMinutes = elapsedMinutes,
            allocatedMinutes = allocatedMinutes,
            unallocatedMinutes = unallocatedMinutes,
            timeLeftTodayMinutes = timeLeftTodayMinutes,
            runningSessionMinutesToday = runningMinutesToday,
            totalDayMinutes = totalDayMinutes
        )
    }

    fun computeDailySummaryFromSlices(
        day: LocalDay,
        daySlices: List<DaySlice>
    ): DailySummary {
        val totalTracked = mergedIntervalMinutes(daySlices.map { it.startMinuteOfDay to it.endMinuteOfDay })
        val unallocated = (MINUTES_PER_DAY - totalTracked).coerceAtLeast(0)

        val stats = ActivityType.entries.associateWith { type ->
            val slices = daySlices.filter { it.activityType == type }
            val minutes = mergedIntervalMinutes(slices.map { it.startMinuteOfDay to it.endMinuteOfDay })
            val uniqueSessions = slices
                .map { it.originalSession }
                .distinctBy { it.id }
                .sortedBy { it.startDateTime }
            ActivityDayStat(
                activityType = type,
                totalMinutes = minutes,
                sessionCount = uniqueSessions.size,
                percentageOfDay = (minutes.toFloat() / MINUTES_PER_DAY.toFloat()) * 100f,
                sessions = uniqueSessions
            )
        }

        val studyMinutes = stats[ActivityType.STUDY]?.totalMinutes ?: 0
        val sleepMinutes = stats[ActivityType.SLEEP]?.totalMinutes ?: 0
        val entertainmentMinutes = mergedIntervalMinutes(
            daySlices
                .filter { it.activityType.isEntertainment }
                .map { it.startMinuteOfDay to it.endMinuteOfDay }
        )

        return DailySummary(
            day = day,
            activityStats = stats,
            totalStudyMinutes = studyMinutes,
            totalEntertainmentMinutes = entertainmentMinutes,
            totalSleepMinutes = sleepMinutes,
            totalTrackedMinutes = totalTracked,
            unallocatedMinutes = unallocated,
            timelineSlices = daySlices.sortedBy { it.startMinuteOfDay }
        )
    }

    /**
     * Computes Weekly Analytics aligned to [weekStartDay] and compares against the prior 7-day week.
     */
    fun computeWeeklyAnalytics(
        anchorDay: LocalDay,
        weekStartDay: WeekStartDay,
        allSessions: List<SessionEntity>,
        today: LocalDay = LocalDay.today(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): WeeklyAnalytics {
        val slicesByDay = sliceSessionsByDay(allSessions, timeZone)
        val startDay = anchorDay.startOfWeek(weekStartDay)
        val endDay = startDay.plusDays(6)
        val days = (0..6).map { startDay.plusDays(it) }

        val dailySummaries = days.map { d -> computeDailySummaryFromSlices(d, slicesByDay[d].orEmpty()) }

        val minutesByActivity = ActivityType.entries.associateWith { type ->
            dailySummaries.sumOf { it.activityStats[type]?.totalMinutes ?: 0 }
        }
        val totalTracked = dailySummaries.sumOf { it.totalTrackedMinutes }
        val totalStudy = minutesByActivity[ActivityType.STUDY] ?: 0
        val totalEntertainment = dailySummaries.sumOf { it.totalEntertainmentMinutes }

        // Evaluate averages over elapsed days in this week (honest incomplete-day handling)
        val elapsedCount = countEvaluatedDays(days, today, dailySummaries)
        val avgStudy = if (elapsedCount > 0) (totalStudy.toFloat() / elapsedCount).roundToInt() else 0
        val avgEnt = if (elapsedCount > 0) (totalEntertainment.toFloat() / elapsedCount).roundToInt() else 0

        val trackedDays = dailySummaries.filter { it.totalTrackedMinutes > 0 }
        val mostProductive = trackedDays.maxByOrNull { it.totalStudyMinutes }
            ?.let { it.day to it.totalStudyMinutes }
        val leastProductive = trackedDays.minByOrNull { it.totalStudyMinutes }
            ?.let { it.day to it.totalStudyMinutes }

        val dailyBars = dailySummaries.map { summary ->
            StackedBarEntry(
                label = summary.day.dayOfWeekShort(),
                fullLabel = "${summary.day.dayOfWeekName()}, ${summary.day.formatShort()}",
                minutesByActivity = ActivityType.entries.associateWith {
                    summary.activityStats[it]?.totalMinutes ?: 0
                }
            )
        }

        val lineSeries = dailySummaries.map { summary ->
            MultiSeriesDayPoint(
                label = summary.day.dayOfWeekShort(),
                fullLabel = "${summary.day.dayOfWeekName()}, ${summary.day.formatShort()}",
                day = summary.day,
                minutesByActivity = ActivityType.entries.associateWith {
                    summary.activityStats[it]?.totalMinutes ?: 0
                }
            )
        }

        // Previous week comparison
        val prevStart = startDay.minusDays(7)
        val prevStudy = (0..6).sumOf { offset ->
            val d = prevStart.plusDays(offset)
            computeDailySummaryFromSlices(d, slicesByDay[d].orEmpty()).totalStudyMinutes
        }

        return WeeklyAnalytics(
            startDay = startDay,
            endDay = endDay,
            minutesByActivity = minutesByActivity,
            totalTrackedMinutes = totalTracked,
            dailyAverageStudyMinutes = avgStudy,
            dailyAverageEntertainmentMinutes = avgEnt,
            mostProductiveDay = mostProductive,
            leastProductiveDay = leastProductive,
            dailyBars = dailyBars,
            lineSeries = lineSeries,
            comparisonWithPreviousWeek = buildComparison(totalStudy, prevStudy)
        )
    }

    /**
     * Computes Monthly Analytics for calendar month (year, month) and compares against previous month.
     */
    fun computeMonthlyAnalytics(
        year: Int,
        month: Int,
        weekStartDay: WeekStartDay,
        allSessions: List<SessionEntity>,
        today: LocalDay = LocalDay.today(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthlyAnalytics {
        val slicesByDay = sliceSessionsByDay(allSessions, timeZone)
        val firstDay = LocalDay(year, month, 1)
        val daysInMonth = firstDay.daysInMonth()
        val days = (1..daysInMonth).map { LocalDay(year, month, it) }
        val dailySummaries = days.map { d -> computeDailySummaryFromSlices(d, slicesByDay[d].orEmpty()) }

        val minutesByActivity = ActivityType.entries.associateWith { type ->
            dailySummaries.sumOf { it.activityStats[type]?.totalMinutes ?: 0 }
        }
        val totalTracked = dailySummaries.sumOf { it.totalTrackedMinutes }
        val totalStudy = minutesByActivity[ActivityType.STUDY] ?: 0
        val totalSleep = minutesByActivity[ActivityType.SLEEP] ?: 0
        val totalEntertainment = dailySummaries.sumOf { it.totalEntertainmentMinutes }

        val elapsedCount = countEvaluatedDays(days, today, dailySummaries)
        val avgStudy = if (elapsedCount > 0) (totalStudy.toFloat() / elapsedCount).roundToInt() else 0
        val avgSleep = if (elapsedCount > 0) (totalSleep.toFloat() / elapsedCount).roundToInt() else 0

        val trackedDays = dailySummaries.filter { it.totalTrackedMinutes > 0 }
        val bestDay = trackedDays.maxByOrNull { it.totalStudyMinutes }
            ?.let { it.day to it.totalStudyMinutes }

        // Group month days into calendar weeks (based on weekStartDay) for Weekly Stacked Bars & Best Week
        val weekGroups = dailySummaries.groupBy { it.day.startOfWeek(weekStartDay) }.toSortedMap()
        val weeklyStackedBars = weekGroups.entries.mapIndexed { index, (_, summariesInWeek) ->
            val minD = summariesInWeek.first().day
            val maxD = summariesInWeek.last().day
            val rangeLabel = if (minD == maxD) minD.formatShort() else "${minD.formatShort()}–${maxD.day}"
            StackedBarEntry(
                label = "W${index + 1}",
                fullLabel = "Week ${index + 1} ($rangeLabel)",
                minutesByActivity = ActivityType.entries.associateWith { type ->
                    summariesInWeek.sumOf { it.activityStats[type]?.totalMinutes ?: 0 }
                }
            )
        }
        val bestWeek = weeklyStackedBars
            .filter { (it.minutesByActivity[ActivityType.STUDY] ?: 0) > 0 }
            .maxByOrNull { it.minutesByActivity[ActivityType.STUDY] ?: 0 }

        val dailyBars = dailySummaries.map { summary ->
            StackedBarEntry(
                label = summary.day.day.toString(),
                fullLabel = summary.day.formatLong(),
                minutesByActivity = ActivityType.entries.associateWith {
                    summary.activityStats[it]?.totalMinutes ?: 0
                }
            )
        }

        val lineSeries = dailySummaries.map { summary ->
            MultiSeriesDayPoint(
                label = summary.day.day.toString(),
                fullLabel = summary.day.formatShort(),
                day = summary.day,
                minutesByActivity = ActivityType.entries.associateWith {
                    summary.activityStats[it]?.totalMinutes ?: 0
                }
            )
        }

        val heatmap = dailySummaries.associate { it.day to it.totalStudyMinutes }

        // Previous calendar month comparison
        val prevMonthFirst = firstDay.plusMonths(-1)
        val prevDaysInMonth = prevMonthFirst.daysInMonth()
        val prevStudy = (1..prevDaysInMonth).sumOf { dayNum ->
            val d = LocalDay(prevMonthFirst.year, prevMonthFirst.month, dayNum)
            computeDailySummaryFromSlices(d, slicesByDay[d].orEmpty()).totalStudyMinutes
        }

        return MonthlyAnalytics(
            year = year,
            month = month,
            minutesByActivity = minutesByActivity,
            totalTrackedMinutes = totalTracked,
            totalEntertainmentMinutes = totalEntertainment,
            dailyAverageStudyMinutes = avgStudy,
            dailyAverageSleepMinutes = avgSleep,
            bestDay = bestDay,
            bestWeekLabel = bestWeek?.fullLabel,
            bestWeekStudyMinutes = bestWeek?.minutesByActivity?.get(ActivityType.STUDY) ?: 0,
            dailyStudyBars = dailyBars,
            weeklyStackedBars = weeklyStackedBars,
            lineSeries = lineSeries,
            studyHeatmap = heatmap,
            comparisonWithPreviousMonth = buildComparison(totalStudy, prevStudy)
        )
    }

    /**
     * Computes Yearly Analytics for calendar year (Jan..Dec) including GitHub-style study heatmap.
     */
    fun computeYearlyAnalytics(
        year: Int,
        allSessions: List<SessionEntity>,
        today: LocalDay = LocalDay.today(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): YearlyAnalytics {
        val slicesByDay = sliceSessionsByDay(allSessions, timeZone)
        val monthlyTotals = mutableListOf<Map<ActivityType, Int>>()
        val monthlyBars = mutableListOf<StackedBarEntry>()
        val monthlyLines = mutableListOf<MultiSeriesDayPoint>()
        val heatmap = LinkedHashMap<LocalDay, Int>()

        var totalTrackedYear = 0
        var activeStudyDays = 0
        var evaluatedDays = 0

        for (m in 1..12) {
            val first = LocalDay(year, m, 1)
            val daysCount = first.daysInMonth()
            val monthAcc = ActivityType.entries.associateWith { 0 }.toMutableMap()

            for (dNum in 1..daysCount) {
                val day = LocalDay(year, m, dNum)
                val summary = computeDailySummaryFromSlices(day, slicesByDay[day].orEmpty())
                heatmap[day] = summary.totalStudyMinutes
                totalTrackedYear += summary.totalTrackedMinutes
                ActivityType.entries.forEach { type ->
                    monthAcc[type] = (monthAcc[type] ?: 0) + (summary.activityStats[type]?.totalMinutes ?: 0)
                }
                if (summary.totalStudyMinutes > 0) activeStudyDays++
                if (day <= today || summary.totalTrackedMinutes > 0) evaluatedDays++
            }

            monthlyTotals += monthAcc
            monthlyBars += StackedBarEntry(
                label = LocalDay.monthShortName(m),
                fullLabel = "${LocalDay.monthFullName(m)} $year",
                minutesByActivity = monthAcc
            )
            monthlyLines += MultiSeriesDayPoint(
                label = LocalDay.monthShortName(m),
                fullLabel = "${LocalDay.monthFullName(m)} $year",
                day = first,
                minutesByActivity = monthAcc
            )
        }

        val minutesByActivity = ActivityType.entries.associateWith { type ->
            monthlyTotals.sumOf { it[type] ?: 0 }
        }
        val totalStudy = minutesByActivity[ActivityType.STUDY] ?: 0
        val totalSleep = minutesByActivity[ActivityType.SLEEP] ?: 0

        val effectiveEvalDays = evaluatedDays.coerceAtLeast(1)
        val avgStudy = if (evaluatedDays > 0) (totalStudy.toFloat() / effectiveEvalDays).roundToInt() else 0
        val avgSleep = if (evaluatedDays > 0) (totalSleep.toFloat() / effectiveEvalDays).roundToInt() else 0
        val consistency = if (evaluatedDays > 0) (activeStudyDays.toFloat() / effectiveEvalDays) * 100f else 0f

        val monthsWithActivity = (1..12).map { m ->
            val monthMap = monthlyTotals[m - 1]
            val anyTracked = monthMap.values.sum() > 0
            Triple(m, monthMap[ActivityType.STUDY] ?: 0, anyTracked)
        }.filter { it.third }

        val bestMonth = monthsWithActivity.maxByOrNull { it.second }?.let { it.first to it.second }
        val lowestMonth = monthsWithActivity.minByOrNull { it.second }?.let { it.first to it.second }

        // Previous calendar year study total
        var prevYearStudy = 0
        for (m in 1..12) {
            val first = LocalDay(year - 1, m, 1)
            for (dNum in 1..first.daysInMonth()) {
                val d = LocalDay(year - 1, m, dNum)
                val slices = slicesByDay[d] ?: continue
                prevYearStudy += computeDailySummaryFromSlices(d, slices).totalStudyMinutes
            }
        }

        return YearlyAnalytics(
            year = year,
            minutesByActivity = minutesByActivity,
            totalTrackedMinutes = totalTrackedYear,
            dailyAverageStudyMinutes = avgStudy,
            dailyAverageSleepMinutes = avgSleep,
            monthlyBars = monthlyBars,
            monthlyLineSeries = monthlyLines,
            bestStudyMonth = bestMonth,
            lowestStudyMonth = lowestMonth,
            studyConsistencyPercent = consistency,
            activeStudyDays = activeStudyDays,
            totalEvaluatedDays = evaluatedDays,
            yearlyStudyHeatmap = heatmap,
            comparisonWithPreviousYear = buildComparison(totalStudy, prevYearStudy)
        )
    }

    /**
     * Filters and groups sessions chronologically by start calendar date for the History screen.
     */
    fun filterAndGroupHistory(
        sessions: List<SessionEntity>,
        selectedActivity: ActivityType?,
        rangeFilter: HistoryRangeFilter,
        anchorDay: LocalDay,
        weekStartDay: WeekStartDay,
        searchQuery: String,
        activityDisplayName: (ActivityType) -> String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<List<HistoryDayGroup>, Int> {
        val query = searchQuery.trim().lowercase(Locale.US)
        val weekStart = anchorDay.startOfWeek(weekStartDay)
        val weekEnd = weekStart.plusDays(6)

        val filtered = sessions.filter { session ->
            val act = session.activityEnum()
            if (selectedActivity != null && act != selectedActivity) return@filter false

            val startDay = LocalDay.fromEpochMillis(session.startDateTime, timeZone)
            val matchesRange = when (rangeFilter) {
                HistoryRangeFilter.ALL -> true
                HistoryRangeFilter.DAY -> startDay == anchorDay
                HistoryRangeFilter.WEEK -> startDay >= weekStart && startDay <= weekEnd
                HistoryRangeFilter.MONTH -> startDay.year == anchorDay.year && startDay.month == anchorDay.month
                HistoryRangeFilter.YEAR -> startDay.year == anchorDay.year
            }
            if (!matchesRange) return@filter false

            if (query.isNotEmpty()) {
                val displayName = activityDisplayName(act).lowercase(Locale.US)
                val defaultName = act.defaultDisplayName.lowercase(Locale.US)
                val dateLong = startDay.formatLong().lowercase(Locale.US)
                val dateIso = startDay.isoString
                val dayName = startDay.dayOfWeekName().lowercase(Locale.US)
                if (!displayName.contains(query) &&
                    !defaultName.contains(query) &&
                    !dateLong.contains(query) &&
                    !dateIso.contains(query) &&
                    !dayName.contains(query)
                ) {
                    return@filter false
                }
            }
            true
        }

        val grouped = filtered
            .groupBy { LocalDay.fromEpochMillis(it.startDateTime, timeZone) }
            .entries
            .sortedByDescending { it.key }
            .map { (day, daySessions) ->
                val chronological = daySessions.sortedBy { it.startDateTime }
                HistoryDayGroup(
                    day = day,
                    sessions = chronological,
                    totalMinutes = chronological.sumOf { it.durationMinutes }
                )
            }

        val totalFilteredMinutes = filtered.sumOf { it.durationMinutes }
        return grouped to totalFilteredMinutes
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> "${mins}m"
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }

    fun formatDurationCompactHours(minutes: Int): String {
        val hours = minutes.coerceAtLeast(0) / 60f
        return if (hours == 0f) "0h" else String.format(Locale.US, "%.1fh", hours)
    }

    fun formatSessionTimeRange(
        session: SessionEntity,
        preference: TimeFormatPreference,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val start = TimeOfDay.fromEpochMillis(session.startDateTime, timeZone)
        val end = TimeOfDay.fromEpochMillis(session.endDateTime, timeZone)
        return "${start.format(preference)} – ${end.format(preference)}"
    }

    fun sessionCrossesMidnight(
        session: SessionEntity,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val startDay = LocalDay.fromEpochMillis(session.startDateTime, timeZone)
        val endDay = LocalDay.fromEpochMillis((session.endDateTime - 1L).coerceAtLeast(session.startDateTime), timeZone)
        return startDay != endDay
    }

    private fun countEvaluatedDays(
        days: List<LocalDay>,
        today: LocalDay,
        summaries: List<DailySummary>
    ): Int {
        return days.indices.count { idx ->
            days[idx] <= today || summaries[idx].totalTrackedMinutes > 0
        }
    }

    private fun buildComparison(currentMinutes: Int, previousMinutes: Int): PeriodComparison {
        val delta = when {
            previousMinutes == 0 && currentMinutes == 0 -> null
            previousMinutes == 0 -> 100f
            else -> ((currentMinutes - previousMinutes).toFloat() / previousMinutes.toFloat()) * 100f
        }
        return PeriodComparison(
            currentStudyMinutes = currentMinutes,
            previousStudyMinutes = previousMinutes,
            deltaPercent = delta,
            isImprovement = currentMinutes >= previousMinutes
        )
    }
}
