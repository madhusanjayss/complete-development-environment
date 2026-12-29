package com.example.model

import java.util.Locale
import java.util.TimeZone

/**
 * Persistent lifecycle status for a live timer session.
 */
enum class TimerStatus(val storageKey: String) {
    RUNNING("RUNNING"),
    PAUSED("PAUSED"),
    COMPLETED("COMPLETED"),
    DISCARDED("DISCARDED");

    val isActive: Boolean
        get() = this == RUNNING || this == PAUSED

    companion object {
        fun fromKey(key: String?): TimerStatus =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: PAUSED
    }
}

/**
 * Single source of truth for the currently active (RUNNING or PAUSED) live timer session.
 * Elapsed active time is always derived from persisted timestamps — never from an in-memory ticker:
 *
 * Elapsed Active Time = accumulatedActiveMillis + (nowMillis - activeSegmentStartMillis) [when RUNNING]
 * Elapsed Active Time = accumulatedActiveMillis                                            [when PAUSED]
 */
data class ActiveSessionTimer(
    val sessionId: String,
    val activityType: ActivityType,
    val sessionStartMillis: Long,
    val activeSegmentStartMillis: Long?,
    val pauseTimestampMillis: Long?,
    val accumulatedActiveMillis: Long,
    val status: TimerStatus
) {
    val isRunning: Boolean
        get() = status == TimerStatus.RUNNING && activeSegmentStartMillis != null

    val isPaused: Boolean
        get() = status == TimerStatus.PAUSED

    /** Original session start timestamp retained for display compatibility. */
    val startDateTimeMillis: Long
        get() = sessionStartMillis

    fun elapsedActiveMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return SessionTimerUtils.computeElapsedActiveMillis(
            accumulatedActiveMillis = accumulatedActiveMillis,
            activeSegmentStartMillis = activeSegmentStartMillis,
            isRunning = isRunning,
            nowMillis = nowMillis
        )
    }
}

/**
 * Snapshot created when the user taps "Stop & Finish" on a Study live timer,
 * holding the frozen session metadata while asking for Study Concentration Level.
 */
data class PendingStudyTimerStop(
    val sessionId: String,
    val startDateTimeMillis: Long,
    val endDateTimeMillis: Long,
    val durationMinutes: Int,
    val accumulatedActiveMillis: Long
)

/**
 * Immutable representation of an active segment `[startMillis, endMillis)` attributable
 * to a single calendar day in a given timezone.
 */
data class TimerDaySegment(
    val startMillis: Long,
    val endMillis: Long
)

object SessionTimerUtils {

    private const val MAX_SESSION_MINUTES = 1440

    /**
     * Formats elapsed milliseconds as HH:MM:SS for the in-app live stopwatch display.
     */
    fun formatStopwatch(elapsedMillis: Long): String {
        val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    /**
     * Deterministic timestamp-based elapsed active time calculation:
     * `Accumulated Active Duration + (Current Timestamp - Active Segment Start Timestamp)` when running,
     * or `Accumulated Active Duration` when paused.
     */
    fun computeElapsedActiveMillis(
        accumulatedActiveMillis: Long,
        activeSegmentStartMillis: Long?,
        isRunning: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeAccumulated = accumulatedActiveMillis.coerceAtLeast(0L)
        if (!isRunning || activeSegmentStartMillis == null) return safeAccumulated
        val segmentDelta = (nowMillis - activeSegmentStartMillis).coerceAtLeast(0L)
        return safeAccumulated + segmentDelta
    }

    /**
     * Computes clean, consistent (effectiveEndMillis, durationMinutes) bounds from wall-clock
     * start and stop timestamps. Guarantees at least 1 minute and at most 24 hours so every
     * recorded timer session matches TimeCalculationEngine's duration math exactly.
     */
    fun computeTimerBounds(startMillis: Long, stopMillis: Long): Pair<Long, Int> {
        val elapsedMs = (stopMillis - startMillis).coerceAtLeast(0L)
        return computeDurationBoundsFromAccumulated(startMillis, elapsedMs)
    }

    /**
     * Computes `(effectiveEndMillis, durationMinutes)` from a session's original start timestamp
     * and exact accumulated active milliseconds (excluding paused intervals).
     */
    fun computeDurationBoundsFromAccumulated(
        startMillis: Long,
        accumulatedActiveMillis: Long
    ): Pair<Long, Int> {
        val safeMs = accumulatedActiveMillis.coerceAtLeast(0L)
        val durationMinutes = if (safeMs < 60_000L) {
            1
        } else {
            ((safeMs + 30_000L) / 60_000L).toInt().coerceIn(1, MAX_SESSION_MINUTES)
        }
        val effectiveEndMillis = startMillis + durationMinutes * 60_000L
        return effectiveEndMillis to durationMinutes
    }

    /**
     * Splits a single continuous active running segment `[segmentStartMillis, segmentEndMillis)`
     * across local calendar-day midnight boundaries and returns the duration in milliseconds per
     * ISO date (`yyyy-MM-dd`).
     */
    fun splitSegmentMillisByLocalDay(
        segmentStartMillis: Long,
        segmentEndMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Map<String, Long> {
        if (segmentEndMillis <= segmentStartMillis) return emptyMap()
        val result = LinkedHashMap<String, Long>()
        var cursorDay = LocalDay.fromEpochMillis(segmentStartMillis, timeZone)
        val endDay = LocalDay.fromEpochMillis((segmentEndMillis - 1L).coerceAtLeast(segmentStartMillis), timeZone)
        var guard = 0
        while (cursorDay <= endDay && guard < 14) {
            val dayStart = cursorDay.startOfDayMillis(timeZone)
            val dayEnd = cursorDay.endOfDayExclusiveMillis(timeZone)
            val segStart = maxOf(segmentStartMillis, dayStart)
            val segEnd = minOf(segmentEndMillis, dayEnd)
            if (segEnd > segStart) {
                val key = cursorDay.isoString
                result[key] = (result[key] ?: 0L) + (segEnd - segStart)
            }
            cursorDay = cursorDay.plusDays(1)
            guard++
        }
        return result
    }

    /**
     * Merges a persisted per-day accumulated millisecond map with a new active segment split
     * at local calendar-day boundaries.
     */
    fun mergeDayMillisMaps(
        base: Map<String, Long>,
        addition: Map<String, Long>
    ): Map<String, Long> {
        if (addition.isEmpty()) return base
        val merged = LinkedHashMap<String, Long>(base)
        for ((iso, ms) in addition) {
            if (ms > 0L) {
                merged[iso] = (merged[iso] ?: 0L) + ms
            }
        }
        return merged
    }
}
