package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.BarAggregation
import com.example.model.LocalDay
import com.example.model.MonthlyAnalytics
import com.example.model.PeriodComparison
import com.example.model.ProgressPeriod
import com.example.model.WeeklyAnalytics
import com.example.model.YearlyAnalytics
import com.example.ui.components.ActivityDonutChart
import com.example.ui.components.MonthlyStudyHeatmap
import com.example.ui.components.MultiSeriesLineChart
import com.example.ui.components.StackedBarChart
import com.example.ui.components.StudyVsEntertainmentComparisonChart
import com.example.ui.components.YearlyStudyContributionHeatmap
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@Composable
fun ProgressScreen(
    period: ProgressPeriod,
    barAggregation: BarAggregation,
    enabledLineActivities: Set<ActivityType>,
    weeklyAnalytics: WeeklyAnalytics,
    monthlyAnalytics: MonthlyAnalytics,
    yearlyAnalytics: YearlyAnalytics,
    settings: AppSettings,
    onSelectPeriod: (ProgressPeriod) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onResetToToday: () -> Unit,
    onSelectBarAggregation: (BarAggregation) -> Unit,
    onToggleLineActivity: (ActivityType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    val periodRangeLabel = when (period) {
        ProgressPeriod.WEEK -> "${weeklyAnalytics.startDay.formatShort()} – ${weeklyAnalytics.endDay.formatLong()}"
        ProgressPeriod.MONTH -> LocalDay(monthlyAnalytics.year, monthlyAnalytics.month, 1).formatMonthYear()
        ProgressPeriod.YEAR -> "${yearlyAnalytics.year}"
    }

    val activeDistribution = when (period) {
        ProgressPeriod.WEEK -> weeklyAnalytics.minutesByActivity to weeklyAnalytics.totalTrackedMinutes
        ProgressPeriod.MONTH -> monthlyAnalytics.minutesByActivity to monthlyAnalytics.totalTrackedMinutes
        ProgressPeriod.YEAR -> yearlyAnalytics.minutesByActivity to yearlyAnalytics.totalTrackedMinutes
    }

    val activeLinePoints = when (period) {
        ProgressPeriod.WEEK -> weeklyAnalytics.lineSeries
        ProgressPeriod.MONTH -> monthlyAnalytics.lineSeries
        ProgressPeriod.YEAR -> yearlyAnalytics.monthlyLineSeries
    }

    val availableAggregations = when (period) {
        ProgressPeriod.WEEK -> listOf(BarAggregation.DAILY)
        ProgressPeriod.MONTH -> listOf(BarAggregation.DAILY, BarAggregation.WEEKLY)
        ProgressPeriod.YEAR -> listOf(BarAggregation.MONTHLY)
    }

    val activeStackedBars = when (period) {
        ProgressPeriod.WEEK -> weeklyAnalytics.dailyBars
        ProgressPeriod.MONTH -> if (barAggregation == BarAggregation.WEEKLY) {
            monthlyAnalytics.weeklyStackedBars
        } else {
            monthlyAnalytics.dailyStudyBars
        }
        ProgressPeriod.YEAR -> yearlyAnalytics.monthlyBars
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("progress_screen")
    ) {
        val isWide = maxWidth >= 880.dp
        val isMedium = maxWidth >= 560.dp
        val hPad = if (isMedium) 28.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = hPad, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1200.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header + Period Selector
                if (isMedium) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.progress_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Live performance analytics from recorded sessions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                        PeriodSegmentedControl(
                            selected = period,
                            onSelect = onSelectPeriod
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.progress_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.primaryText
                        )
                        PeriodSegmentedControl(
                            selected = period,
                            onSelect = onSelectPeriod,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Date range switcher bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onShiftPeriod(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("progress_prev_period")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous period",
                                tint = colors.primaryText
                            )
                        }

                        Text(
                            text = periodRangeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onResetToToday)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )

                        IconButton(
                            onClick = { onShiftPeriod(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("progress_next_period")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next period",
                                tint = colors.primaryText
                            )
                        }
                    }
                }

                // MAJOR CHARTS: Responsive 2-column for Graph 1 & Graph 3 on landscape tablet, full width Graph 2
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ChartContainerCard(
                            title = stringResource(R.string.chart_activity_distribution),
                            subtitle = "Share of tracked time across all 5 activities",
                            modifier = Modifier.weight(1f)
                        ) {
                            ActivityDonutChart(
                                minutesByActivity = activeDistribution.first,
                                totalTrackedMinutes = activeDistribution.second,
                                settings = settings
                            )
                        }

                        ChartContainerCard(
                            title = stringResource(R.string.chart_productivity_comparison),
                            subtitle = "Stacked time breakdown",
                            headerTrailing = {
                                if (availableAggregations.size > 1) {
                                    AggregationChips(
                                        options = availableAggregations,
                                        selected = barAggregation,
                                        onSelect = onSelectBarAggregation
                                    )
                                }
                            },
                            modifier = Modifier.weight(1.1f)
                        ) {
                            StackedBarChart(
                                entries = activeStackedBars,
                                settings = settings
                            )
                        }
                    }
                } else {
                    ChartContainerCard(
                        title = stringResource(R.string.chart_activity_distribution),
                        subtitle = "Share of tracked time across all 5 activities"
                    ) {
                        ActivityDonutChart(
                            minutesByActivity = activeDistribution.first,
                            totalTrackedMinutes = activeDistribution.second,
                            settings = settings
                        )
                    }

                    ChartContainerCard(
                        title = stringResource(R.string.chart_productivity_comparison),
                        subtitle = "Stacked time breakdown",
                        headerTrailing = {
                            if (availableAggregations.size > 1) {
                                AggregationChips(
                                    options = availableAggregations,
                                    selected = barAggregation,
                                    onSelect = onSelectBarAggregation
                                )
                            }
                        }
                    ) {
                        StackedBarChart(
                            entries = activeStackedBars,
                            settings = settings
                        )
                    }
                }

                // GRAPH 2: Multi-Series Daily Time Performance Line Chart
                ChartContainerCard(
                    title = stringResource(R.string.chart_daily_performance),
                    subtitle = if (period == ProgressPeriod.YEAR) {
                        "Monthly hours across activities (Jan – Dec)"
                    } else {
                        "Daily hours per activity — tap chips to toggle lines"
                    }
                ) {
                    MultiSeriesLineChart(
                        points = activeLinePoints,
                        enabledActivities = enabledLineActivities,
                        settings = settings,
                        onToggleActivity = onToggleLineActivity
                    )
                }

                // DEDICATED PERIOD DEEP-DIVE SECTION (Weekly / Monthly / Yearly)
                when (period) {
                    ProgressPeriod.WEEK -> WeeklyPerformanceSection(
                        analytics = weeklyAnalytics,
                        settings = settings,
                        isWide = isWide
                    )
                    ProgressPeriod.MONTH -> MonthlyPerformanceSection(
                        analytics = monthlyAnalytics,
                        settings = settings,
                        isWide = isWide
                    )
                    ProgressPeriod.YEAR -> YearlyPerformanceSection(
                        analytics = yearlyAnalytics,
                        settings = settings,
                        isWide = isWide
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun WeeklyPerformanceSection(
    analytics: WeeklyAnalytics,
    settings: AppSettings,
    isWide: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.weekly_performance_title),
            style = MaterialTheme.typography.headlineSmall,
            color = AppTheme.colors.primaryText
        )

        ComparisonHighlightCard(
            title = "Study vs Previous Week",
            currentLabel = "This week",
            previousLabel = "Previous week",
            comparison = analytics.comparisonWithPreviousWeek
        )

        MetricSummaryGrid(
            items = listOf(
                "Total ${settings.configFor(ActivityType.STUDY).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.STUDY] ?: 0),
                "Total ${settings.configFor(ActivityType.INSTAGRAM).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.INSTAGRAM] ?: 0),
                "Total ${settings.configFor(ActivityType.YOUTUBE).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.YOUTUBE] ?: 0),
                "Total ${settings.configFor(ActivityType.VIDEO_GAMES).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.VIDEO_GAMES] ?: 0),
                "Total ${settings.configFor(ActivityType.SLEEP).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.SLEEP] ?: 0),
                "Daily Avg Study" to TimeCalculationEngine.formatDuration(analytics.dailyAverageStudyMinutes),
                "Daily Avg Entertainment" to TimeCalculationEngine.formatDuration(analytics.dailyAverageEntertainmentMinutes),
                "Most Productive Day" to (analytics.mostProductiveDay?.let {
                    "${it.first.dayOfWeekShort()} (${TimeCalculationEngine.formatDuration(it.second)})"
                } ?: "—"),
                "Least Productive Day" to (analytics.leastProductiveDay?.let {
                    "${it.first.dayOfWeekShort()} (${TimeCalculationEngine.formatDuration(it.second)})"
                } ?: "—")
            ),
            columns = if (isWide) 3 else 2
        )

        ChartContainerCard(
            title = "7-Day Study Performance",
            subtitle = "${analytics.startDay.dayOfWeekShort()} – ${analytics.endDay.dayOfWeekShort()} study focus"
        ) {
            StackedBarChart(
                entries = analytics.dailyBars,
                settings = settings,
                singleActivityFocus = ActivityType.STUDY
            )
        }
    }
}

@Composable
private fun MonthlyPerformanceSection(
    analytics: MonthlyAnalytics,
    settings: AppSettings,
    isWide: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.monthly_performance_title),
            style = MaterialTheme.typography.headlineSmall,
            color = AppTheme.colors.primaryText
        )

        ComparisonHighlightCard(
            title = "Study vs Previous Month",
            currentLabel = LocalDay.monthFullName(analytics.month),
            previousLabel = "Previous month",
            comparison = analytics.comparisonWithPreviousMonth
        )

        MetricSummaryGrid(
            items = listOf(
                "Total ${settings.configFor(ActivityType.STUDY).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.STUDY] ?: 0),
                "Total Entertainment" to TimeCalculationEngine.formatDuration(analytics.totalEntertainmentMinutes),
                "Total ${settings.configFor(ActivityType.SLEEP).displayName}" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.SLEEP] ?: 0),
                "Avg Daily Study" to TimeCalculationEngine.formatDuration(analytics.dailyAverageStudyMinutes),
                "Avg Daily Sleep" to TimeCalculationEngine.formatDuration(analytics.dailyAverageSleepMinutes),
                "Best-Performing Day" to (analytics.bestDay?.let {
                    "${it.first.formatShort()} (${TimeCalculationEngine.formatDuration(it.second)})"
                } ?: "—"),
                "Best-Performing Week" to (analytics.bestWeekLabel?.let {
                    "$it • ${TimeCalculationEngine.formatDuration(analytics.bestWeekStudyMinutes)}"
                } ?: "—")
            ),
            columns = if (isWide) 3 else 2
        )

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                ChartContainerCard(
                    title = "Daily Study Performance",
                    subtitle = "Study hours across every day of the month",
                    modifier = Modifier.weight(1.1f)
                ) {
                    StackedBarChart(
                        entries = analytics.dailyStudyBars,
                        settings = settings,
                        singleActivityFocus = ActivityType.STUDY
                    )
                }

                ChartContainerCard(
                    title = stringResource(R.string.study_heatmap_title),
                    subtitle = "Tap any date to inspect study duration",
                    modifier = Modifier.weight(1f)
                ) {
                    MonthlyStudyHeatmap(
                        year = analytics.year,
                        month = analytics.month,
                        weekStartDay = settings.weekStartDay,
                        studyHeatmap = analytics.studyHeatmap
                    )
                }
            }
        } else {
            ChartContainerCard(
                title = "Daily Study Performance",
                subtitle = "Study hours across every day of the month"
            ) {
                StackedBarChart(
                    entries = analytics.dailyStudyBars,
                    settings = settings,
                    singleActivityFocus = ActivityType.STUDY
                )
            }

            ChartContainerCard(
                title = stringResource(R.string.study_heatmap_title),
                subtitle = "Tap any date to inspect study duration"
            ) {
                MonthlyStudyHeatmap(
                    year = analytics.year,
                    month = analytics.month,
                    weekStartDay = settings.weekStartDay,
                    studyHeatmap = analytics.studyHeatmap
                )
            }
        }
    }
}

@Composable
private fun YearlyPerformanceSection(
    analytics: YearlyAnalytics,
    settings: AppSettings,
    isWide: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "${stringResource(R.string.yearly_performance_title)} (${analytics.year})",
            style = MaterialTheme.typography.headlineSmall,
            color = AppTheme.colors.primaryText
        )

        ComparisonHighlightCard(
            title = "Study vs ${analytics.year - 1}",
            currentLabel = "${analytics.year}",
            previousLabel = "${analytics.year - 1}",
            comparison = analytics.comparisonWithPreviousYear
        )

        MetricSummaryGrid(
            items = listOf(
                "Total Study" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.STUDY] ?: 0),
                "Total Sleep" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.SLEEP] ?: 0),
                "Total Social Media" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.INSTAGRAM] ?: 0),
                "Total YouTube" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.YOUTUBE] ?: 0),
                "Total Gaming" to TimeCalculationEngine.formatDuration(analytics.minutesByActivity[ActivityType.VIDEO_GAMES] ?: 0),
                "Avg Daily Study" to TimeCalculationEngine.formatDuration(analytics.dailyAverageStudyMinutes),
                "Avg Daily Sleep" to TimeCalculationEngine.formatDuration(analytics.dailyAverageSleepMinutes),
                "Best Study Month" to (analytics.bestStudyMonth?.let {
                    "${LocalDay.monthFullName(it.first)} (${TimeCalculationEngine.formatDuration(it.second)})"
                } ?: "—"),
                "Lowest Study Month" to (analytics.lowestStudyMonth?.let {
                    "${LocalDay.monthFullName(it.first)} (${TimeCalculationEngine.formatDuration(it.second)})"
                } ?: "—"),
                "Study Consistency" to "${String.format(Locale.US, "%.1f%%", analytics.studyConsistencyPercent)} (${analytics.activeStudyDays}/${analytics.totalEvaluatedDays} days)"
            ),
            columns = if (isWide) 3 else 2
        )

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                ChartContainerCard(
                    title = "Monthly Study Comparison (Jan – Dec)",
                    subtitle = "Total study hours per month",
                    modifier = Modifier.weight(1f)
                ) {
                    StackedBarChart(
                        entries = analytics.monthlyBars,
                        settings = settings,
                        singleActivityFocus = ActivityType.STUDY
                    )
                }

                ChartContainerCard(
                    title = "Study vs Entertainment",
                    subtitle = "Monthly balance across ${analytics.year}",
                    modifier = Modifier.weight(1f)
                ) {
                    StudyVsEntertainmentComparisonChart(
                        monthlyBars = analytics.monthlyBars
                    )
                }
            }
        } else {
            ChartContainerCard(
                title = "Monthly Study Comparison (Jan – Dec)",
                subtitle = "Total study hours per month"
            ) {
                StackedBarChart(
                    entries = analytics.monthlyBars,
                    settings = settings,
                    singleActivityFocus = ActivityType.STUDY
                )
            }

            ChartContainerCard(
                title = "Study vs Entertainment",
                subtitle = "Monthly balance across ${analytics.year}"
            ) {
                StudyVsEntertainmentComparisonChart(
                    monthlyBars = analytics.monthlyBars
                )
            }
        }

        ChartContainerCard(
            title = stringResource(R.string.yearly_heatmap_title),
            subtitle = "Every square represents one day of ${analytics.year} — tap any cell for study hours"
        ) {
            YearlyStudyContributionHeatmap(
                year = analytics.year,
                yearlyHeatmap = analytics.yearlyStudyHeatmap
            )
        }
    }
}

@Composable
private fun PeriodSegmentedControl(
    selected: ProgressPeriod,
    onSelect: (ProgressPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                ProgressPeriod.WEEK to stringResource(R.string.period_week),
                ProgressPeriod.MONTH to stringResource(R.string.period_month),
                ProgressPeriod.YEAR to stringResource(R.string.period_year)
            ).forEach { (period, label) ->
                val isSelected = selected == period
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.primaryAccent else colors.cardBackground)
                        .clickable { onSelect(period) }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("period_tab_${period.name.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            colors.secondaryText
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AggregationChips(
    options: List<BarAggregation>,
    selected: BarAggregation,
    onSelect: (BarAggregation) -> Unit
) {
    val colors = AppTheme.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val isSelected = selected == option
            val label = when (option) {
                BarAggregation.DAILY -> "Daily"
                BarAggregation.WEEKLY -> "Weekly"
                BarAggregation.MONTHLY -> "Monthly"
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) colors.primaryAccent else colors.cardBackgroundAlt)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("agg_${option.name.lowercase(Locale.US)}")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        colors.secondaryText
                    }
                )
            }
        }
    }
}

@Composable
private fun ComparisonHighlightCard(
    title: String,
    currentLabel: String,
    previousLabel: String,
    comparison: PeriodComparison
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$currentLabel: ${TimeCalculationEngine.formatDuration(comparison.currentStudyMinutes)}  •  $previousLabel: ${TimeCalculationEngine.formatDuration(comparison.previousStudyMinutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            val delta = comparison.deltaPercent
            val badgeBg = when {
                delta == null -> colors.cardBackgroundAlt
                comparison.isImprovement -> colors.primaryAccent
                else -> colors.warningContainer
            }
            val badgeText = when {
                delta == null -> colors.secondaryText
                comparison.isImprovement -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> colors.warningText
            }
            val formattedDelta = when {
                delta == null -> "0.0%"
                delta > 0f -> String.format(Locale.US, "+%.1f%%", delta)
                else -> String.format(Locale.US, "%.1f%%", delta)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (delta != null) {
                        Icon(
                            imageVector = if (comparison.isImprovement) {
                                Icons.AutoMirrored.Outlined.TrendingUp
                            } else {
                                Icons.AutoMirrored.Outlined.TrendingDown
                            },
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = formattedDelta,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = badgeText
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricSummaryGrid(
    items: List<Pair<String, String>>,
    columns: Int
) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (label, value) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.primaryText
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChartContainerCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    headerTrailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
                headerTrailing?.invoke()
            }
            content()
        }
    }
}
