package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.MultiSeriesDayPoint
import com.example.model.StackedBarEntry
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ActivityDonutChart(
    minutesByActivity: Map<ActivityType, Int>,
    totalTrackedMinutes: Int,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val sumActivityMinutes = remember(minutesByActivity) { minutesByActivity.values.sum() }
    var selectedActivity by remember(minutesByActivity) { mutableStateOf<ActivityType?>(null) }

    var animTarget by remember(minutesByActivity) { mutableStateOf(0f) }
    LaunchedEffect(minutesByActivity) { animTarget = 1f }
    val sweepFraction by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )

    val segments = remember(minutesByActivity, sumActivityMinutes) {
        if (sumActivityMinutes <= 0) {
            emptyList()
        } else {
            var start = -90f
            ActivityType.entries.mapNotNull { type ->
                val mins = minutesByActivity[type] ?: 0
                if (mins <= 0) return@mapNotNull null
                val sweep = (mins.toFloat() / sumActivityMinutes.toFloat()) * 360f
                val seg = Triple(type, start, sweep)
                start += sweep
                seg
            }
        }
    }

    val colorMap = remember(colors) { ActivityType.entries.associateWith { it.color(colors) } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("activity_donut_chart"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (sumActivityMinutes <= 0) {
            EmptyChartState("No tracked sessions in this period yet.")
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(168.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyRingColor = colors.unallocatedColor
                    Canvas(
                        modifier = Modifier
                            .size(168.dp)
                            .pointerInput(segments) {
                                detectTapGestures { offset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    val dist = hypot(dx, dy)
                                    val outer = size.width / 2f
                                    if (dist in (outer * 0.42f)..outer) {
                                        var angle = (atan2(dy, dx) * (180.0 / PI)).toFloat()
                                        if (angle < -90f) angle += 360f
                                        val hit = segments.firstOrNull { (_, s, sw) ->
                                            angle >= s && angle <= (s + sw)
                                        }
                                        selectedActivity = if (selectedActivity == hit?.first) null else hit?.first
                                    } else {
                                        selectedActivity = null
                                    }
                                }
                            }
                    ) {
                        val strokePx = 22.dp.toPx()
                        val pad = strokePx / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        val topLeft = Offset(pad, pad)

                        drawArc(
                            color = emptyRingColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )

                        segments.forEach { (type, startAngle, sweep) ->
                            val isHighlighted = selectedActivity == null || selectedActivity == type
                            val baseColor = colorMap[type] ?: colors.deepAccent
                            val drawColor = if (isHighlighted) baseColor else baseColor.copy(alpha = 0.25f)
                            val activeStroke = if (selectedActivity == type) strokePx + 5.dp.toPx() else strokePx
                            val gap = if (segments.size > 1) 2.2f else 0f
                            val effectiveSweep = (sweep * sweepFraction - gap).coerceAtLeast(0.5f)
                            drawArc(
                                color = drawColor,
                                startAngle = startAngle,
                                sweepAngle = effectiveSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = activeStroke, cap = StrokeCap.Butt)
                            )
                        }
                    }

                    // Center label
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val focusAct = selectedActivity
                        if (focusAct != null) {
                            val mins = minutesByActivity[focusAct] ?: 0
                            val pct = (mins.toFloat() / sumActivityMinutes.toFloat()) * 100f
                            Text(
                                text = settings.configFor(focusAct).displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryText
                            )
                            Text(
                                text = TimeCalculationEngine.formatDuration(mins),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.primaryText
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", pct),
                                style = MaterialTheme.typography.labelSmall,
                                color = focusAct.color(colors)
                            )
                        } else {
                            Text(
                                text = "Total Tracked",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                            Text(
                                text = TimeCalculationEngine.formatDuration(totalTrackedMinutes),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.primaryText
                            )
                        }
                    }
                }

                // Legend breakdown
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityType.entries.forEach { type ->
                        val mins = minutesByActivity[type] ?: 0
                        val pct = if (sumActivityMinutes > 0) (mins.toFloat() / sumActivityMinutes) * 100f else 0f
                        val isSelected = selectedActivity == type
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) colors.cardBackgroundAlt else Color.Transparent
                                )
                                .clickable {
                                    selectedActivity = if (selectedActivity == type) null else type
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(type.color(colors))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = settings.configFor(type).displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.primaryText
                                )
                            }
                            Text(
                                text = "${TimeCalculationEngine.formatDuration(mins)} (${String.format(Locale.US, "%.0f%%", pct)})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiSeriesLineChart(
    points: List<MultiSeriesDayPoint>,
    enabledActivities: Set<ActivityType>,
    settings: AppSettings,
    onToggleActivity: (ActivityType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val colorMap = remember(colors) { ActivityType.entries.associateWith { it.color(colors) } }

    var selectedIndex by remember(points) { mutableIntStateOf(-1) }

    val maxMinutes = remember(points, enabledActivities) {
        val rawMax = points.maxOfOrNull { p ->
            enabledActivities.maxOfOrNull { act -> p.minutesByActivity[act] ?: 0 } ?: 0
        } ?: 0
        rawMax
    }
    val hasAnyData = remember(points) {
        points.any { p -> p.minutesByActivity.values.any { it > 0 } }
    }
    val maxHoursCeil = remember(maxMinutes) {
        val h = maxMinutes / 60f
        ceil(h.coerceAtLeast(1f)).coerceAtLeast(1f)
    }

    var animProgressTarget by remember(points, enabledActivities) { mutableStateOf(0f) }
    LaunchedEffect(points, enabledActivities) { animProgressTarget = 1f }
    val lineProgress by animateFloatAsState(
        targetValue = animProgressTarget,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "line_chart_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("multi_series_line_chart"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Activity toggles
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActivityType.entries.forEach { type ->
                val enabled = type in enabledActivities
                val actColor = type.color(colors)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (enabled) actColor.copy(alpha = 0.16f) else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (enabled) actColor else colors.border
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onToggleActivity(type) }
                        .testTag("line_toggle_${type.storageKey.lowercase(Locale.US)}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (enabled) actColor else colors.border)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = settings.configFor(type).displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (enabled) colors.primaryText else colors.secondaryText
                        )
                    }
                }
            }
        }

        if (!hasAnyData || points.isEmpty()) {
            EmptyChartState("Record sessions to view daily multi-activity trends.")
        } else {
            val gridColor = colors.border
            val guideColor = colors.deepAccent

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Y-axis hour ticks
                    Column(
                        modifier = Modifier
                            .height(190.dp)
                            .width(34.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        val ticks = listOf(maxHoursCeil, maxHoursCeil * 0.5f, 0f)
                        ticks.forEach { h ->
                            Text(
                                text = if (h % 1f == 0f) "${h.toInt()}h" else String.format(Locale.US, "%.1fh", h),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(190.dp)
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (points.isEmpty()) return@detectTapGestures
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val idx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                    selectedIndex = if (selectedIndex == idx) -1 else idx
                                }
                            }
                            .pointerInput(points) {
                                detectHorizontalDragGestures { change, _ ->
                                    if (points.isEmpty()) return@detectHorizontalDragGestures
                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    selectedIndex = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                }
                            }
                    ) {
                        val padV = 10.dp.toPx()
                        val padH = 6.dp.toPx()
                        val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                        val chartH = (size.height - padV * 2).coerceAtLeast(1f)
                        val count = points.size

                        // Horizontal gridlines
                        listOf(0f, 0.5f, 1f).forEach { ratio ->
                            val y = padV + chartH * ratio
                            drawLine(
                                color = gridColor,
                                start = Offset(padH, y),
                                end = Offset(padH + chartW, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Vertical crosshair when selected
                        if (selectedIndex in points.indices) {
                            val x = if (count <= 1) padH + chartW / 2f else {
                                padH + (selectedIndex.toFloat() / (count - 1).toFloat()) * chartW
                            }
                            drawLine(
                                color = guideColor.copy(alpha = 0.5f),
                                start = Offset(x, padV),
                                end = Offset(x, padV + chartH),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }

                        // Draw each enabled activity series
                        ActivityType.entries.filter { it in enabledActivities }.forEach { type ->
                            val strokeColor = colorMap[type] ?: colors.deepAccent
                            val path = Path()
                            val coords = points.mapIndexed { idx, pt ->
                                val x = if (count <= 1) padH + chartW / 2f else {
                                    padH + (idx.toFloat() / (count - 1).toFloat()) * chartW
                                }
                                val hours = (pt.minutesByActivity[type] ?: 0) / 60f
                                val norm = (hours / maxHoursCeil).coerceIn(0f, 1f) * lineProgress
                                val y = padV + chartH * (1f - norm)
                                Offset(x, y)
                            }
                            coords.forEachIndexed { idx, pt ->
                                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                            }
                            drawPath(
                                path = path,
                                color = strokeColor,
                                style = Stroke(
                                    width = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            // Dots on points (compact when <= 14 points, or highlighted point)
                            coords.forEachIndexed { idx, pt ->
                                if (count <= 14 || idx == selectedIndex) {
                                    drawCircle(
                                        color = strokeColor,
                                        radius = if (idx == selectedIndex) 4.8.dp.toPx() else 3.dp.toPx(),
                                        center = pt
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // X-axis date labels (sparsified cleanly for 30-day months)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val step = when {
                    points.size <= 12 -> 1
                    points.size <= 20 -> 2
                    else -> 5
                }
                points.forEachIndexed { idx, pt ->
                    if (idx % step == 0 || idx == points.lastIndex) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == selectedIndex) colors.primaryText else colors.secondaryText
                        )
                    }
                }
            }

            // Interactive tooltip card
            if (selectedIndex in points.indices) {
                val pt = points[selectedIndex]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pt.fullLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ActivityType.entries.filter { it in enabledActivities }.forEach { type ->
                                val mins = pt.minutesByActivity[type] ?: 0
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(type.color(colors))
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "${settings.configFor(type).displayName}: ${TimeCalculationEngine.formatDuration(mins)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Tap or drag across the chart to inspect exact daily hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StackedBarChart(
    entries: List<StackedBarEntry>,
    settings: AppSettings,
    singleActivityFocus: ActivityType? = null,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val colorMap = remember(colors) { ActivityType.entries.associateWith { it.color(colors) } }
    var selectedIdx by remember(entries) { mutableIntStateOf(-1) }

    val activitiesToDraw = remember(singleActivityFocus) {
        if (singleActivityFocus != null) listOf(singleActivityFocus) else ActivityType.entries
    }

    val maxMinutes = remember(entries, activitiesToDraw) {
        entries.maxOfOrNull { e ->
            activitiesToDraw.sumOf { e.minutesByActivity[it] ?: 0 }
        } ?: 0
    }
    val maxHoursCeil = remember(maxMinutes) {
        ceil((maxMinutes / 60f).coerceAtLeast(1f)).coerceAtLeast(1f)
    }

    var animTarget by remember(entries, singleActivityFocus) { mutableStateOf(0f) }
    LaunchedEffect(entries, singleActivityFocus) { animTarget = 1f }
    val heightProgress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "stacked_bar_height"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stacked_bar_chart"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (maxMinutes <= 0 || entries.isEmpty()) {
            EmptyChartState("No tracked time to compare for this period yet.")
        } else {
            val gridColor = colors.border
            val highlightBg = colors.cardBackgroundAlt

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .height(185.dp)
                        .width(34.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    listOf(maxHoursCeil, maxHoursCeil * 0.5f, 0f).forEach { h ->
                        Text(
                            text = if (h % 1f == 0f) "${h.toInt()}h" else String.format(Locale.US, "%.1fh", h),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(185.dp)
                        .pointerInput(entries) {
                            detectTapGestures { offset ->
                                if (entries.isEmpty()) return@detectTapGestures
                                val slotW = size.width.toFloat() / entries.size.toFloat()
                                val idx = (offset.x / slotW).toInt().coerceIn(0, entries.lastIndex)
                                selectedIdx = if (selectedIdx == idx) -1 else idx
                            }
                        }
                ) {
                    val padV = 8.dp.toPx()
                    val chartH = (size.height - padV * 2).coerceAtLeast(1f)

                    listOf(0f, 0.5f, 1f).forEach { ratio ->
                        val y = padV + chartH * ratio
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val slotW = size.width / entries.size.toFloat()
                    val barW = (slotW * 0.62f).coerceIn(4.dp.toPx(), 28.dp.toPx())

                    entries.forEachIndexed { idx, entry ->
                        val centerX = slotW * idx + slotW / 2f
                        val leftX = centerX - barW / 2f

                        if (idx == selectedIdx) {
                            drawRoundRect(
                                color = highlightBg,
                                topLeft = Offset(slotW * idx + 2.dp.toPx(), padV),
                                size = Size((slotW - 4.dp.toPx()).coerceAtLeast(2f), chartH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }

                        var currentBottom = padV + chartH
                        activitiesToDraw.forEach { act ->
                            val mins = entry.minutesByActivity[act] ?: 0
                            if (mins > 0) {
                                val segH = ((mins / 60f) / maxHoursCeil) * chartH * heightProgress
                                val topY = (currentBottom - segH).coerceAtLeast(padV)
                                val drawH = (currentBottom - topY).coerceAtLeast(1.5f)
                                drawRoundRect(
                                    color = colorMap[act] ?: colors.deepAccent,
                                    topLeft = Offset(leftX, topY),
                                    size = Size(barW, drawH),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                                currentBottom = topY - 1.dp.toPx()
                            }
                        }
                    }
                }
            }

            // X-axis labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val step = when {
                    entries.size <= 12 -> 1
                    entries.size <= 20 -> 2
                    else -> 5
                }
                entries.forEachIndexed { idx, e ->
                    if (idx % step == 0 || idx == entries.lastIndex) {
                        Text(
                            text = e.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == selectedIdx) colors.primaryText else colors.secondaryText
                        )
                    }
                }
            }

            // Tooltip on bar tap
            if (selectedIdx in entries.indices) {
                val item = entries[selectedIdx]
                val totalMin = activitiesToDraw.sumOf { item.minutesByActivity[it] ?: 0 }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.fullLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primaryText
                            )
                            Text(
                                text = TimeCalculationEngine.formatDuration(totalMin),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.primaryText
                            )
                        }
                        if (singleActivityFocus == null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ActivityType.entries.forEach { act ->
                                    val mins = item.minutesByActivity[act] ?: 0
                                    if (mins > 0) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(act.color(colors))
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "${settings.configFor(act).displayName}: ${TimeCalculationEngine.formatDuration(mins)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.primaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend (for multi-activity stacked mode)
            if (singleActivityFocus == null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityType.entries.forEach { act ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(act.color(colors))
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = settings.configFor(act).displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyChartState(message: String) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardBackgroundAlt)
            .padding(vertical = 28.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText
        )
    }
}
