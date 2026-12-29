package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityType
import com.example.model.LocalDay
import com.example.model.SessionTimerUtils
import com.example.model.TimerStatus
import java.util.TimeZone

/**
 * Persistent Room record for every continuous active live timer interval.
 *
 * Segmented Session Rule (v7):
 * - Start creates a brand-new row with unique UUID [id], [status] = RUNNING,
 *   [accumulatedActiveMillis] = 0, and [notificationVisible] = true.
 * - Pause or auto-switch immediately commits the active interval as a COMPLETED row in
 *   `sessions` linked via unique [completedSessionId], sets [status] = COMPLETED,
 *   [stopReason] = PAUSED / SWITCHED, and keeps [notificationVisible] = true so the
 *   activity's own persistent notification displays `Flow State • STOPPED` with `Resume`.
 * - Resume NEVER reuses a prior row: it creates a brand-new row with a new UUID,
 *   fresh [sessionStartTimestamp], and [accumulatedActiveMillis] = 0.
 * - Manual final Stop commits the interval into `sessions`, sets [status] = COMPLETED,
 *   [stopReason] = STOPPED, and [notificationVisible] = false so its notification clears.
 */
@Entity(
    tableName = "live_timer_sessions",
    indices = [
        Index(value = ["status"]),
        Index(value = ["session_start_timestamp"]),
        Index(value = ["completed_session_id"], unique = true)
    ]
)
data class LiveTimerSessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "activity_type")
    val activityType: String,

    @ColumnInfo(name = "session_start_timestamp")
    val sessionStartTimestamp: Long,

    @ColumnInfo(name = "active_segment_start_timestamp")
    val activeSegmentStartTimestamp: Long?,

    @ColumnInfo(name = "pause_timestamp")
    val pauseTimestamp: Long?,

    @ColumnInfo(name = "accumulated_active_millis")
    val accumulatedActiveMillis: Long,

    @ColumnInfo(name = "status")
    val status: String,

    @ColumnInfo(name = "completion_timestamp")
    val completionTimestamp: Long? = null,

    @ColumnInfo(name = "completed_session_id")
    val completedSessionId: String? = null,

    @ColumnInfo(name = "accumulated_by_day", defaultValue = "")
    val accumulatedByDaySerialized: String = "",

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "stop_reason")
    val stopReason: String? = null,

    @ColumnInfo(name = "notification_visible", defaultValue = "0")
    val notificationVisible: Boolean = false,

    @ColumnInfo(name = "next_reminder_at_millis")
    val nextReminderAtMillis: Long? = null,

    @ColumnInfo(name = "reminder_count", defaultValue = "0")
    val reminderCount: Int = 0
) {
    fun activityEnum(): ActivityType =
        ActivityType.fromKey(activityType) ?: ActivityType.STUDY

    fun statusEnum(): TimerStatus =
        TimerStatus.fromKey(status)

    fun isRunning(): Boolean = statusEnum() == TimerStatus.RUNNING && activeSegmentStartTimestamp != null

    fun isStoppedNotification(): Boolean =
        notificationVisible &&
            statusEnum() == TimerStatus.COMPLETED &&
            (stopReason == STOP_REASON_PAUSED || stopReason == STOP_REASON_SWITCHED)

    fun toActiveSessionTimer(): ActiveSessionTimer = ActiveSessionTimer(
        sessionId = id,
        activityType = activityEnum(),
        sessionStartMillis = sessionStartTimestamp,
        activeSegmentStartMillis = activeSegmentStartTimestamp,
        pauseTimestampMillis = pauseTimestamp,
        accumulatedActiveMillis = accumulatedActiveMillis,
        status = statusEnum()
    )

    fun parsedAccumulatedByDay(): Map<String, Long> =
        deserializeDayMillisMap(accumulatedByDaySerialized)

    /**
     * Exact active milliseconds attributable to [day] up to [nowMillis], including
     * prior accumulated segments (for legacy v6 rows) and (if currently RUNNING) the
     * live segment clamped to [day]'s local midnight boundaries. Completed/discarded
     * intervals are already committed into `sessions` so this returns 0L for them
     * (preventing any double counting).
     */
    fun activeMillisForDay(
        day: LocalDay,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val statusVal = statusEnum()
        if (statusVal == TimerStatus.COMPLETED || statusVal == TimerStatus.DISCARDED) {
            return 0L
        }
        val persistedMap = parsedAccumulatedByDay()
        val persistedForDay = if (persistedMap.isNotEmpty()) {
            persistedMap[day.isoString] ?: 0L
        } else {
            val startDay = LocalDay.fromEpochMillis(sessionStartTimestamp, timeZone)
            if (startDay == day) accumulatedActiveMillis else 0L
        }

        val liveSegmentForDay = if (statusVal == TimerStatus.RUNNING && activeSegmentStartTimestamp != null) {
            val segEnd = nowMillis.coerceAtLeast(activeSegmentStartTimestamp)
            SessionTimerUtils.splitSegmentMillisByLocalDay(
                segmentStartMillis = activeSegmentStartTimestamp,
                segmentEndMillis = segEnd,
                timeZone = timeZone
            )[day.isoString] ?: 0L
        } else {
            0L
        }

        return (persistedForDay + liveSegmentForDay).coerceAtLeast(0L)
    }

    companion object {
        const val STOP_REASON_PAUSED = "PAUSED"
        const val STOP_REASON_SWITCHED = "SWITCHED"
        const val STOP_REASON_STOPPED = "STOPPED"
        const val STOP_REASON_DISCARDED = "DISCARDED"

        fun serializeDayMillisMap(map: Map<String, Long>): String {
            if (map.isEmpty()) return ""
            return map.entries
                .filter { it.value > 0L }
                .sortedBy { it.key }
                .joinToString(",") { "${it.key}:${it.value}" }
        }

        fun deserializeDayMillisMap(raw: String): Map<String, Long> {
            if (raw.isBlank()) return emptyMap()
            val result = LinkedHashMap<String, Long>()
            for (part in raw.split(",")) {
                val sep = part.indexOf(':')
                if (sep <= 0 || sep >= part.lastIndex) continue
                val key = part.substring(0, sep).trim()
                val value = part.substring(sep + 1).trim().toLongOrNull() ?: continue
                if (key.isNotEmpty() && value > 0L) {
                    result[key] = value
                }
            }
            return result
        }
    }
}
