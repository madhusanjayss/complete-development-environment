package com.example.model

import java.util.Locale

/**
 * One contiguous active (non-paused) wall-clock interval belonging to a live timer session.
 */
data class TimerSegment(
    val startMillis: Long,
    val endMillis: Long
) {
    val durationMillis: Long get() = (endMillis - startMillis).coerceAtLeast(0L)
}

/**
 * Represents a currently active (running or paused) real-time session timer persisted across
 * activity recreation, backgrounding, and process death.
 *
 * Uses persisted wall-clock timestamps and contiguous [completedSegments] as the single source of
 * truth so elapsed active duration never counts paused time and splits cleanly across midnight.
 */
data class ActiveSessionTimer(
    val activityType: ActivityType,
    val startDateTimeMillis: Long,
    val isPaused: Boolean = false,
    val accumulatedActiveMillis: Long = 0L,
    val lastResumeMillis: Long? = if (!isPaused) startDateTimeMillis else null,
    val pausedAtMillis: Long? = null,
    val completedSegments: List<TimerSegment> = emptyList()
) {
    /**
     * Exact active elapsed time in milliseconds at [nowMillis], excluding all paused intervals.
     */
    fun elapsedActiveMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val segmentsSum = completedSegments.sumOf { it.durationMillis }
        val base = if (completedSegments.isNotEmpty() || accumulatedActiveMillis == 0L) {
            maxOf(accumulatedActiveMillis, segmentsSum)
        } else {
            accumulatedActiveMillis
        }
        val currentRun = if (!isPaused) {
            val resumeAt = lastResumeMillis ?: startDateTimeMillis
            (nowMillis - resumeAt).coerceAtLeast(0L)
        } else {
            0L
        }
        return (base + currentRun).coerceAtLeast(0L)
    }

    /**
     * Returns all contiguous active (non-paused) intervals up to [nowMillis], ordered chronologically.
     * Backward-compatible with legacy persisted timers that did not store [completedSegments].
     */
    fun activeIntervals(nowMillis: Long = System.currentTimeMillis()): List<TimerSegment> {
        val result = completedSegments
            .filter { it.endMillis > it.startMillis }
            .toMutableList()

        if (!isPaused) {
            val runStart = lastResumeMillis ?: startDateTimeMillis
            if (nowMillis > runStart) {
                result += TimerSegment(runStart, nowMillis)
            }
        } else if (result.isEmpty() && accumulatedActiveMillis > 0L) {
            val approxEnd = (pausedAtMillis ?: (startDateTimeMillis + accumulatedActiveMillis))
                .coerceAtLeast(startDateTimeMillis)
            if (approxEnd > startDateTimeMillis) {
                result += TimerSegment(startDateTimeMillis, approxEnd)
            }
        }
        return result.sortedBy { it.startMillis }
    }

    /**
     * Returns a paused copy anchored at [pauseMillis]. Idempotent if already paused.
     */
    fun pausedAt(pauseMillis: Long): ActiveSessionTimer {
        if (isPaused) return this
        val runStart = lastResumeMillis ?: startDateTimeMillis
        val safePause = pauseMillis.coerceAtLeast(runStart)
        val delta = (safePause - runStart).coerceAtLeast(0L)
        val updatedSegments = if (safePause > runStart) {
            completedSegments + TimerSegment(runStart, safePause)
        } else {
            completedSegments
        }
        val updatedAccumulated = maxOf(
            accumulatedActiveMillis + delta,
            updatedSegments.sumOf { it.durationMillis }
        )
        return copy(
            isPaused = true,
            accumulatedActiveMillis = updatedAccumulated,
            lastResumeMillis = null,
            pausedAtMillis = safePause,
            completedSegments = updatedSegments
        )
    }

    /**
     * Returns a resumed copy anchored at [resumeMillis]. Idempotent if already running.
     */
    fun resumedAt(resumeMillis: Long): ActiveSessionTimer {
        if (!isPaused) return this
        val safeResume = resumeMillis.coerceAtLeast(pausedAtMillis ?: startDateTimeMillis)
        return copy(
            isPaused = false,
            lastResumeMillis = safeResume,
            pausedAtMillis = null
        )
    }
}

/**
 * Immutable snapshot created when stopping a running or paused timer.
 */
data class TimerStopBounds(
    val startDateTimeMillis: Long,
    val endDateTimeMillis: Long,
    val durationMinutes: Int,
    val activeSegments: String
)

/**
 * Snapshot created when the user taps "Stop & Finish" on a live Study timer,
 * holding the frozen start/end/active-segment bounds while asking for Study Concentration Level.
 */
data class PendingStudyTimerStop(
    val startDateTimeMillis: Long,
    val endDateTimeMillis: Long,
    val durationMinutes: Int,
    val activeSegments: String = ""
)

object SessionTimerUtils {

    private const val MAX_SESSION_MINUTES = 1440
    private const val MAX_SESSION_MILLIS = MAX_SESSION_MINUTES * 60_000L

    /**
     * Formats elapsed milliseconds as HH:MM:SS for the live stopwatch display.
     */
    fun formatStopwatch(elapsedMillis: Long): String {
        val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    /**
     * Computes clean, consistent (effectiveEndMillis, durationMinutes) bounds from wall-clock
     * start and stop timestamps. Guarantees at least 1 minute and at most 24 hours so every
     * recorded timer session matches TimeCalculationEngine's duration math exactly.
     */
    fun computeTimerBounds(startMillis: Long, stopMillis: Long): Pair<Long, Int> {
        val elapsedMs = (stopMillis - startMillis).coerceAtLeast(0L)
        val durationMinutes = if (elapsedMs < 60_000L) {
            1
        } else {
            ((elapsedMs + 30_000L) / 60_000L).toInt().coerceIn(1, MAX_SESSION_MINUTES)
        }
        val effectiveEndMillis = startMillis + durationMinutes * 60_000L
        return effectiveEndMillis to durationMinutes
    }

    /**
     * Computes pause-aware session bounds from an [ActiveSessionTimer] at [stopMillis].
     * - When no pauses occurred, returns an empty [TimerStopBounds.activeSegments] so the saved
     *   [com.example.data.SessionEntity] matches legacy unpaused sessions identically.
     * - When one or more pauses occurred, preserves exact active millisecond intervals (capped at
     *   24 hours of active time) so paused gaps are never counted in timelines or analytics.
     */
    fun computeTimerStopBounds(timer: ActiveSessionTimer, stopMillis: Long): TimerStopBounds {
        val hasPauseHistory = timer.isPaused || timer.completedSegments.isNotEmpty()
        if (!hasPauseHistory) {
            val (effectiveEnd, durationMinutes) = computeTimerBounds(timer.startDateTimeMillis, stopMillis)
            return TimerStopBounds(
                startDateTimeMillis = timer.startDateTimeMillis,
                endDateTimeMillis = effectiveEnd,
                durationMinutes = durationMinutes,
                activeSegments = ""
            )
        }

        val cappedSegments = capSegmentsToMaxDuration(
            segments = timer.activeIntervals(stopMillis),
            maxTotalMillis = MAX_SESSION_MILLIS
        )
        val activeMillis = cappedSegments.sumOf { it.durationMillis }
        val durationMinutes = if (activeMillis < 60_000L) {
            1
        } else {
            ((activeMillis + 30_000L) / 60_000L).toInt().coerceIn(1, MAX_SESSION_MINUTES)
        }

        val effectiveStart = cappedSegments.firstOrNull()?.startMillis ?: timer.startDateTimeMillis
        val rawEnd = cappedSegments.lastOrNull()?.endMillis ?: (effectiveStart + durationMinutes * 60_000L)
        val effectiveEnd = maxOf(rawEnd, effectiveStart + 60_000L)
        val encoded = if (cappedSegments.size <= 1 && !timer.isPaused && timer.completedSegments.isEmpty()) {
            ""
        } else {
            encodeSegments(cappedSegments)
        }
        return TimerStopBounds(
            startDateTimeMillis = effectiveStart,
            endDateTimeMillis = effectiveEnd,
            durationMinutes = durationMinutes,
            activeSegments = encoded
        )
    }

    /**
     * Caps a chronological list of [TimerSegment]s so the sum of active durations does not exceed
     * [maxTotalMillis].
     */
    private fun capSegmentsToMaxDuration(
        segments: List<TimerSegment>,
        maxTotalMillis: Long
    ): List<TimerSegment> {
        val result = mutableListOf<TimerSegment>()
        var remaining = maxTotalMillis
        for (segment in segments.sortedBy { it.startMillis }) {
            if (remaining <= 0L) break
            val dur = segment.durationMillis
            if (dur <= 0L) continue
            if (dur <= remaining) {
                result += segment
                remaining -= dur
            } else {
                result += TimerSegment(segment.startMillis, segment.startMillis + remaining)
                remaining = 0L
            }
        }
        return result
    }

    /**
     * Serializes active segments compactly as `"startMs-endMs,startMs-endMs"`.
     */
    fun encodeSegments(segments: List<TimerSegment>): String {
        return segments
            .filter { it.startMillis > 0L && it.endMillis > it.startMillis }
            .joinToString(",") { "${it.startMillis}-${it.endMillis}" }
    }

    /**
     * Parses segments produced by [encodeSegments], safely ignoring malformed entries.
     */
    fun decodeSegments(raw: String?): List<TimerSegment> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',')
            .mapNotNull { token ->
                val trimmed = token.trim()
                val dashIdx = trimmed.indexOf('-')
                if (dashIdx <= 0 || dashIdx >= trimmed.lastIndex) return@mapNotNull null
                val start = trimmed.substring(0, dashIdx).toLongOrNull() ?: return@mapNotNull null
                val end = trimmed.substring(dashIdx + 1).toLongOrNull() ?: return@mapNotNull null
                if (start > 0L && end > start) TimerSegment(start, end) else null
            }
            .sortedBy { it.startMillis }
    }

    /**
     * Sums active duration in milliseconds from a list of `[startMs, endMs)` intervals after
     * merging overlaps.
     */
    fun mergedActiveDurationMillis(intervals: List<Pair<Long, Long>>): Long {
        if (intervals.isEmpty()) return 0L
        val sorted = intervals
            .filter { (s, e) -> e > s }
            .sortedWith(compareBy<Pair<Long, Long>> { it.first }.thenBy { it.second })
        if (sorted.isEmpty()) return 0L
        var total = 0L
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
        return total.coerceAtLeast(0L)
    }
}
