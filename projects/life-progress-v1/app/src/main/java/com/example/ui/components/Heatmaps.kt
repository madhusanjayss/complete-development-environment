package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.LocalDay
import com.example.model.StackedBarEntry
import com.example.model.WeekStartDay
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

private fun studyIntensityLevel(minutes: Int): Int = when {
    minutes <= 0 -> 0
    minutes < 60 -> 1
    minutes < 180 -> 2
    minutes < 360 -> 3
    else -> 4
}

@Composable
fun MonthlyStudyHeatmap(
    year: Int,
    month: Int,
    weekStartDay: WeekStartDay,
    studyHeatmap: Map<LocalDay, Int>,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var selectedDay by remember(year, month) { mutableStateOf<LocalDay?>(null) }

    val firstOfMonth = remember(year, month) { LocalDay(year, month, 1) }
    val daysCount = remember(year, month) { firstOfMonth.daysInMonth() }

    val weekdayHeaders = remember(weekStartDay) {
        val base = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val shift = (weekStartDay.isoDayOfWeek - 1 + 7) % 7
        (0..6).map { base[(shift + it) % 7] }
    }

    val leadingBlanks = remember(firstOfMonth, weekStartDay) {
        (firstOfMonth.isoDayOfWeek() - weekStartDay.isoDayOfWeek + 7) % 7
    }

    val cells = remember(year, month, leadingBlanks, daysCount) {
        val list = mutableListOf<LocalDay?>()
        repeat(leadingBlanks) { list.add(null) }
        for (d in 1..daysCount) list.add(LocalDay(year, month, d))
        while (list.size % 7 != 0) list.add(null)
        list.chunked(7)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_study_heatmap"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Weekday header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekdayHeaders.forEach { label ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }
        }

        // Calendar grid
        cells.forEach { weekRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekRow.forEach { day ->
                    if (day == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val mins = studyHeatmap[day] ?: 0
                        val level = studyIntensityLevel(mins)
                        val cellColor = colors.heatmapLevels[level]
                        val isSelected = selectedDay == day
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.15f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cellColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.background(cellColor)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedDay = if (selectedDay == day) null else day },
                            contentAlignment = Alignment.Center
                        ) {
                            val dayTextColor = if (cellColor.red * 0.299f + cellColor.green * 0.587f + cellColor.blue * 0.114f > 0.55f) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                Color.White
                            }
                            Text(
                                text = day.day.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = dayTextColor
                            )
                        }
                    }
                }
            }
        }

        // Selected day tooltip
        selectedDay?.let { day ->
            val mins = studyHeatmap[day] ?: 0
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.cardBackgroundAlt,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = day.formatLong(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Study: ${TimeCalculationEngine.formatDuration(mins)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.studyColor
                    )
                }
            }
        }

        HeatmapIntensityLegend()
    }
}

@Composable
fun YearlyStudyContributionHeatmap(
    year: Int,
    yearlyHeatmap: Map<LocalDay, Int>,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var selectedDay by remember(year) { mutableStateOf<LocalDay?>(null) }

    // Build 53-week x 7-day Sunday..Saturday grid (GitHub contribution style)
    val columns = remember(year) {
        val jan1 = LocalDay(year, 1, 1)
        val dec31 = LocalDay(year, 12, 31)
        val startOffset = jan1.isoDayOfWeek() % 7 // Sun=0, Mon=1..Sat=6
        val gridStart = jan1.minusDays(startOffset)
        val cols = mutableListOf<List<LocalDay?>>()
        var cursor = gridStart
        while (cursor <= dec31) {
            val col = (0..6).map { row ->
                val d = cursor.plusDays(row)
                if (d.year == year) d else null
            }
            cols += col
            cursor = cursor.plusDays(7)
        }
        cols
    }

    val monthLabels = remember(columns) {
        val labels = mutableMapOf<Int, String>()
        var lastMonth = -1
        columns.forEachIndexed { colIdx, weekCol ->
            val firstReal = weekCol.firstOrNull { it != null }
            if (firstReal != null && firstReal.month != lastMonth) {
                labels[colIdx] = firstReal.monthShortName()
                lastMonth = firstReal.month
            }
        }
        labels
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("yearly_study_heatmap"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Weekday labels column
            Column(
                modifier = Modifier
                    .padding(top = 20.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("", "Mon", "", "Wed", "", "Fri", "").forEach { wd ->
                    Box(
                        modifier = Modifier.height(13.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = wd,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            // Horizontally scrollable GitHub-style matrix
            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                // Month header row
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    columns.indices.forEach { colIdx ->
                        Box(
                            modifier = Modifier
                                .width(13.dp)
                                .height(16.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            monthLabels[colIdx]?.let { mLabel ->
                                Text(
                                    text = mLabel.take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    columns.forEach { weekCol ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            weekCol.forEach { day ->
                                if (day == null) {
                                    Spacer(modifier = Modifier.size(13.dp))
                                } else {
                                    val mins = yearlyHeatmap[day] ?: 0
                                    val level = studyIntensityLevel(mins)
                                    val bg = colors.heatmapLevels[level]
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(bg)
                                            .clickable {
                                                selectedDay = if (selectedDay == day) null else day
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedDay?.let { day ->
            val mins = yearlyHeatmap[day] ?: 0
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.cardBackgroundAlt,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${day.dayOfWeekName()}, ${day.formatLong()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Study: ${TimeCalculationEngine.formatDuration(mins)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.studyColor
                    )
                }
            }
        }

        HeatmapIntensityLegend()
    }
}

@Composable
private fun HeatmapIntensityLegend() {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Less",
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText
        )
        Spacer(modifier = Modifier.width(6.dp))
        colors.heatmapLevels.forEach { shade ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .size(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(shade)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "More",
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText
        )
    }
}

/**
 * Paired bar chart comparing Monthly Study vs Monthly Entertainment across Jan–Dec.
 */
@Composable
fun StudyVsEntertainmentComparisonChart(
    monthlyBars: List<StackedBarEntry>,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val pairs = remember(monthlyBars) {
        monthlyBars.map { entry ->
            val study = entry.minutesByActivity[ActivityType.STUDY] ?: 0
            val ent = (entry.minutesByActivity[ActivityType.INSTAGRAM] ?: 0) +
                (entry.minutesByActivity[ActivityType.YOUTUBE] ?: 0) +
                (entry.minutesByActivity[ActivityType.VIDEO_GAMES] ?: 0)
            Triple(entry.label, study, ent)
        }
    }
    val maxMin = remember(pairs) {
        pairs.maxOfOrNull { maxOf(it.second, it.third) } ?: 0
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (maxMin <= 0) {
            EmptyChartState("Record Study or Entertainment sessions to compare monthly balance.")
        } else {
            val studyColor = colors.studyColor
            val entColor = colors.youtubeColor
            val gridColor = colors.border

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val padV = 8.dp.toPx()
                val chartH = (size.height - padV * 2).coerceAtLeast(1f)
                listOf(0f, 0.5f, 1f).forEach { r ->
                    val y = padV + chartH * r
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }

                val slotW = size.width / pairs.size.toFloat()
                val barW = (slotW * 0.34f).coerceIn(3.dp.toPx(), 12.dp.toPx())

                pairs.forEachIndexed { idx, (_, studyMin, entMin) ->
                    val cx = slotW * idx + slotW / 2f
                    if (studyMin > 0) {
                        val h = (studyMin.toFloat() / maxMin.toFloat()) * chartH
                        drawRoundRect(
                            color = studyColor,
                            topLeft = Offset(cx - barW - 1.dp.toPx(), padV + chartH - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                    if (entMin > 0) {
                        val h = (entMin.toFloat() / maxMin.toFloat()) * chartH
                        drawRoundRect(
                            color = entColor,
                            topLeft = Offset(cx + 1.dp.toPx(), padV + chartH - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                pairs.forEach { (label, _, _) ->
                    Text(
                        text = label.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(studyColor))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Study", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(entColor))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Entertainment", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
            }
        }
    }
}
