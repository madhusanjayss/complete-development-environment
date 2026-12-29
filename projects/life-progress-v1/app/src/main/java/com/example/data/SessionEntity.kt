package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ActivityType
import com.example.model.ConcentrationLevel
import com.example.model.SessionTimerUtils

@Entity(
    tableName = "sessions",
    indices = [
        Index(value = ["start_datetime"]),
        Index(value = ["activity_type"])
    ]
)
data class SessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "activity_type")
    val activityType: String,

    @ColumnInfo(name = "start_datetime")
    val startDateTime: Long,

    @ColumnInfo(name = "end_datetime")
    val endDateTime: Long,

    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "concentration_level", defaultValue = "normal")
    val concentrationLevel: String = ConcentrationLevel.NORMAL.storageKey,

    @ColumnInfo(name = "concentration_multiplier", defaultValue = "1.0")
    val concentrationMultiplier: Double = ConcentrationLevel.NORMAL.multiplier,

    /**
     * Optional comma-separated list of active (non-paused) wall-clock intervals
     * encoded as `"startMs-endMs,startMs-endMs"`. Empty for manual and unpaused
     * historical sessions, meaning the entire `[startDateTime, endDateTime)` range is active.
     */
    @ColumnInfo(name = "active_segments", defaultValue = "")
    val activeSegments: String = ""
) {
    fun activityEnum(): ActivityType =
        ActivityType.fromKey(activityType) ?: ActivityType.STUDY

    fun concentrationEnum(): ConcentrationLevel =
        ConcentrationLevel.fromKey(concentrationLevel)

    /**
     * Returns all active (non-paused) `[startMs, endMs)` intervals for this session.
     * Falls back to `listOf(startDateTime to endDateTime)` when [activeSegments] is blank.
     */
    fun activeIntervalsMillis(): List<Pair<Long, Long>> {
        if (activeSegments.isNotBlank()) {
            val decoded = SessionTimerUtils.decodeSegments(activeSegments)
                .map { it.startMillis to it.endMillis }
            if (decoded.isNotEmpty()) return decoded
        }
        return if (endDateTime > startDateTime) listOf(startDateTime to endDateTime) else emptyList()
    }
}
