package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ActivityType
import com.example.model.ConcentrationLevel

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
    val concentrationMultiplier: Double = ConcentrationLevel.NORMAL.multiplier
) {
    fun activityEnum(): ActivityType =
        ActivityType.fromKey(activityType) ?: ActivityType.STUDY

    fun concentrationEnum(): ConcentrationLevel =
        ConcentrationLevel.fromKey(concentrationLevel)
}
