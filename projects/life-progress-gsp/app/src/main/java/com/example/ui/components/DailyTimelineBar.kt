package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.DaySlice
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.ui.theme.AppTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyTimelineBar(
    slices: List<DaySlice>,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var selectedSlice by remember(slices) { mutableStateOf<DaySlice?>(null) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_timeline_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "24-Hour Timeline",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = if (slices.isEmpty()) "No activity logged" else "Tap any block",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val trackColor = colors.unallocatedColor
            val borderColor = colors.border
            val colorMap = remember(colors) {
                ActivityType.entries.associateWith { it.color(colors) }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(slices) {
                        detectTapGestures { offset ->
                            if (size.width <= 0) return@detectTapGestures
                            val tappedMinute = ((offset.x / size.width.toFloat()) * 1440f).toInt()
                            selectedSlice = slices.lastOrNull {
                                tappedMinute in it.startMinuteOfDay..it.endMinuteOfDay
                            }
                        }
                    }
            ) {
                val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                drawRoundRect(
                    color = trackColor,
                    size = size,
                    cornerRadius = corner
                )

                // Subtle 6-hour grid lines
                for (hour in listOf(6, 12, 18)) {
                    val x = (hour / 24f) * size.width
                    drawLine(
                        color = borderColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Draw activity slices
                slices.forEach { slice ->
                    val startX = (slice.startMinuteOfDay / 1440f) * size.width
                    val endX = (slice.endMinuteOfDay / 1440f) * size.width
                    val width = (endX - startX).coerceAtLeast(3.dp.toPx())
                    val blockColor = colorMap[slice.activityType] ?: colors.deepAccent
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(startX, 2.dp.toPx()),
                        size = Size(width, size.height - 4.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val tickLabels = remember(settings.timeFormat) {
                if (settings.timeFormat == TimeFormatPreference.HOUR_24) {
                    listOf("00:00", "06:00", "12:00", "18:00", "24:00")
                } else {
                    listOf("12 AM", "6 AM", "12 PM", "6 PM", "12 AM")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                tickLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            selectedSlice?.let { slice ->
                Spacer(modifier = Modifier.height(12.dp))
                val actConfig = settings.configFor(slice.activityType)
                val startStr = TimeOfDay.fromMinutesOfDay(slice.startMinuteOfDay).format(settings.timeFormat)
                val endStr = if (slice.endMinuteOfDay >= 1440) {
                    if (settings.timeFormat == TimeFormatPreference.HOUR_24) "24:00" else "12:00 AM"
                } else {
                    TimeOfDay.fromMinutesOfDay(slice.endMinuteOfDay).format(settings.timeFormat)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.cardBackgroundAlt)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(slice.activityType.color(colors))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${actConfig.displayName} • $startStr – $endStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryText
                        )
                    }
                    Text(
                        text = TimeCalculationEngine.formatDuration(slice.durationMinutes),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ActivityType.entries.forEach { type ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(type.color(colors))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = settings.configFor(type).displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }
        }
    }
}
