package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.TimeCalculationEngine
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityDayStat
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.DailySummary
import com.example.model.EconomySnapshot
import com.example.model.LocalDay
import com.example.model.UserProfile
import com.example.ui.components.ActiveRewardDayBanner
import com.example.ui.components.ActivityCard
import com.example.ui.components.DailyStudyCompensationCard
import com.example.ui.components.DailyTimelineBar
import com.example.ui.components.GamingLimitBanner
import com.example.ui.components.GateMilestoneCard
import com.example.ui.components.HomeActiveTimerBanner
import com.example.ui.components.LocalDayDatePickerDialog
import com.example.ui.components.SocialMediaLimitBanner
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar

@Composable
fun HomeScreen(
    selectedDate: LocalDay,
    dailySummary: DailySummary,
    economySnapshot: EconomySnapshot,
    settings: AppSettings,
    userProfile: UserProfile = UserProfile(),
    onSelectDate: (LocalDay) -> Unit,
    onShiftDate: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onActivityClick: (ActivityType) -> Unit,
    onOpenEconomy: () -> Unit,
    onOpenRewards: () -> Unit = {},
    activeTimer: ActiveSessionTimer? = null,
    onStopTimer: () -> Unit = {},
    modifier: Modifier = Modifier,
    onActivityLongClick: (ActivityType) -> Unit = {},
    onTogglePauseResumeTimer: () -> Unit = {},
    openPausedSessionsCount: Int = 0
) {
    val colors = AppTheme.colors
    var showDatePicker by remember { mutableStateOf(false) }

    val baseGreeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
    val greeting = if (userProfile.hasName) "$baseGreeting, ${userProfile.name}" else baseGreeting

    val animatedTracked by animateIntAsState(
        targetValue = dailySummary.totalTrackedMinutes,
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "home_tracked_minutes"
    )
    val animatedUnallocated by animateIntAsState(
        targetValue = dailySummary.unallocatedMinutes,
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "home_unallocated_minutes"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        val isLandscapeTablet = maxWidth >= 880.dp
        val isMedium = maxWidth >= 560.dp
        val horizontalPadding = if (isMedium) 28.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1200.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header Section: Greeting + Aim + Date Navigator
                HomeHeaderSection(
                    greeting = greeting,
                    primaryAim = userProfile.primaryAim,
                    selectedDate = selectedDate,
                    isWide = isMedium,
                    onPrevDay = { onShiftDate(-1) },
                    onNextDay = { onShiftDate(1) },
                    onOpenDatePicker = { showDatePicker = true },
                    onJumpToday = onJumpToday
                )

                // Active Live Session Timer Banner (when a timer is currently active)
                HomeActiveTimerBanner(
                    activeTimer = activeTimer,
                    settings = settings,
                    onOpenTimer = onActivityClick,
                    onStopTimer = onStopTimer,
                    onTogglePauseResume = onTogglePauseResumeTimer,
                    openPausedSessionsCount = openPausedSessionsCount
                )

                // Active Scheduled Reward Day Banner (shown automatically on scheduled Reward Date)
                ActiveRewardDayBanner(
                    activeReward = economySnapshot.activeRewardToday,
                    onOpenRewards = onOpenRewards
                )

                // Active Social Media & Gaming Exceeded Warning / Exemption Banners
                SocialMediaLimitBanner(
                    social = economySnapshot.todaySocialMedia,
                    onOpenEconomy = onOpenEconomy
                )
                GamingLimitBanner(
                    gaming = economySnapshot.todayGaming,
                    onOpenEconomy = onOpenEconomy
                )

                // Top Time Budget Banner (Recorded vs Dynamic Unallocated Time Till Now + Time Left Today)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val recordedTotal = if (dailySummary.isCurrentDay) {
                        dailySummary.allocatedMinutesTillNow
                    } else {
                        dailySummary.totalTrackedMinutes
                    }
                    val trackedSubtitle = if (dailySummary.isCurrentDay && dailySummary.liveActiveMinutesToday > 0) {
                        "Includes ${TimeCalculationEngine.formatDuration(dailySummary.liveActiveMinutesToday)} live"
                    } else {
                        "${String.format(java.util.Locale.US, "%.1f", (recordedTotal / 1440f) * 100f)}% of 24h"
                    }
                    TopBudgetStatCard(
                        title = if (selectedDate == LocalDay.today()) {
                            stringResource(R.string.recorded_today)
                        } else {
                            "Recorded (${selectedDate.formatShort()})"
                        },
                        value = TimeCalculationEngine.formatDuration(
                            if (dailySummary.isCurrentDay) recordedTotal else animatedTracked
                        ),
                        subtitle = trackedSubtitle,
                        accentContainer = colors.primaryAccent,
                        accentContent = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recorded_today_stat")
                    )

                    UnallocatedTimeStatCard(
                        unallocatedMinutes = animatedUnallocated,
                        timeLeftTodayMinutes = dailySummary.timeLeftTodayMinutes,
                        isCurrentDay = dailySummary.isCurrentDay,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unallocated_today_stat")
                    )
                }

                // Tablet-first responsive dashboard body
                if (isLandscapeTablet) {
                    // Two-column landscape tablet dashboard
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Column (56%): Five Activity Cards + 24-Hour Timeline
                        Column(
                            modifier = Modifier.weight(1.25f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ActivityCardsGrid(
                                dailySummary = dailySummary,
                                settings = settings,
                                columns = 2,
                                activeTimer = activeTimer,
                                onActivityClick = onActivityClick,
                                onActivityLongClick = onActivityLongClick
                            )
                            DailyTimelineBar(
                                slices = dailySummary.timelineSlices,
                                settings = settings
                            )
                        }

                        // Right Column (44%): GATE 2028 Milestone + Daily Summary + Prominent Study Compensation Card
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            GateMilestoneCard(
                                milestone = economySnapshot.milestone1,
                                onOpenEconomy = onOpenEconomy
                            )
                            DailySummaryCard(
                                dailySummary = dailySummary,
                                settings = settings
                            )
                            DailyStudyCompensationCard(
                                status = economySnapshot.todayStudyTarget,
                                onLogStudy = { onActivityClick(ActivityType.STUDY) }
                            )
                        }
                    }
                } else {
                    // Portrait Tablet or Mobile
                    GateMilestoneCard(
                        milestone = economySnapshot.milestone1,
                        onOpenEconomy = onOpenEconomy
                    )

                    ActivityCardsGrid(
                        dailySummary = dailySummary,
                        settings = settings,
                        columns = if (isMedium) 2 else 1,
                        activeTimer = activeTimer,
                        onActivityClick = onActivityClick,
                        onActivityLongClick = onActivityLongClick
                    )

                    DailySummaryCard(
                        dailySummary = dailySummary,
                        settings = settings
                    )

                    DailyStudyCompensationCard(
                        status = economySnapshot.todayStudyTarget,
                        onLogStudy = { onActivityClick(ActivityType.STUDY) }
                    )

                    DailyTimelineBar(
                        slices = dailySummary.timelineSlices,
                        settings = settings
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        LocalDayDatePickerDialog(
            initialDay = selectedDate,
            onConfirm = { picked ->
                onSelectDate(picked)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun HomeHeaderSection(
    greeting: String,
    primaryAim: String,
    selectedDate: LocalDay,
    isWide: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onJumpToday: () -> Unit
) {
    val colors = AppTheme.colors
    val isToday = selectedDate == LocalDay.today()
    val cleanAim = primaryAim.trim()

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${selectedDate.dayOfWeekName()} • ${selectedDate.formatLong()}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.secondaryText
                )
                if (cleanAim.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Aim: $cleanAim",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.deepAccent
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            DateNavigationBar(
                selectedDate = selectedDate,
                isToday = isToday,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onOpenDatePicker = onOpenDatePicker,
                onJumpToday = onJumpToday
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${selectedDate.dayOfWeekName()} • ${selectedDate.formatLong()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText
                )
                if (cleanAim.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Aim: $cleanAim",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.deepAccent
                    )
                }
            }
            DateNavigationBar(
                selectedDate = selectedDate,
                isToday = isToday,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onOpenDatePicker = onOpenDatePicker,
                onJumpToday = onJumpToday
            )
        }
    }
}

@Composable
private fun DateNavigationBar(
    selectedDate: LocalDay,
    isToday: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onJumpToday: () -> Unit
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!isToday) {
            TextButton(
                onClick = onJumpToday,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("home_jump_today_button")
            ) {
                Text(
                    text = stringResource(R.string.today_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.deepAccent
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPrevDay,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_prev_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.previous_day_desc),
                        tint = colors.primaryText
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenDatePicker)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("home_date_picker_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = stringResource(R.string.pick_date_desc),
                        tint = colors.deepAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isToday) "Today" else selectedDate.formatShort(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                }
                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_next_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next_day_desc),
                        tint = colors.primaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBudgetStatCard(
    title: String,
    value: String,
    subtitle: String,
    accentContainer: Color,
    accentContent: Color,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = accentContainer,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = accentContent.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentContent.copy(alpha = 0.78f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accentContent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentContent.copy(alpha = 0.70f)
            )
        }
    }
}

@Composable
private fun UnallocatedTimeStatCard(
    unallocatedMinutes: Int,
    timeLeftTodayMinutes: Int,
    isCurrentDay: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = colors.primaryText.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.unallocated_time),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primaryText.copy(alpha = 0.78f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = TimeCalculationEngine.formatHoursMinutesPadded(unallocatedMinutes),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.primaryText,
                modifier = Modifier.testTag("unallocated_time_value")
            )
            if (isCurrentDay) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.75f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.time_left_today),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    Text(
                        text = TimeCalculationEngine.formatHoursMinutesPadded(timeLeftTodayMinutes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.deepAccent,
                        modifier = Modifier.testTag("time_left_today_value")
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Remaining in 24h day",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText.copy(alpha = 0.70f)
                )
            }
        }
    }
}

@Composable
private fun ActivityCardsGrid(
    dailySummary: DailySummary,
    settings: AppSettings,
    columns: Int,
    activeTimer: ActiveSessionTimer?,
    onActivityClick: (ActivityType) -> Unit,
    onActivityLongClick: (ActivityType) -> Unit
) {
    val activities = ActivityType.entries
    if (columns <= 1) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            activities.forEach { type ->
                val stat = dailySummary.activityStats[type] ?: ActivityDayStat(type, 0, 0, 0f, emptyList())
                ActivityCard(
                    config = settings.configFor(type),
                    stat = stat,
                    activeTimer = activeTimer,
                    onClick = { onActivityClick(type) },
                    onLongClick = { onActivityLongClick(type) }
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            activities.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { type ->
                        val stat = dailySummary.activityStats[type] ?: ActivityDayStat(type, 0, 0, 0f, emptyList())
                        ActivityCard(
                            config = settings.configFor(type),
                            stat = stat,
                            activeTimer = activeTimer,
                            onClick = { onActivityClick(type) },
                            onLongClick = { onActivityLongClick(type) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size < columns) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DailySummaryCard(
    dailySummary: DailySummary,
    settings: AppSettings
) {
    val colors = AppTheme.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_summary_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.daily_summary_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )

            SummaryMetricRow(
                dotColor = colors.studyColor,
                label = "${settings.configFor(ActivityType.STUDY).displayName} Time",
                value = TimeCalculationEngine.formatDuration(dailySummary.totalStudyMinutes)
            )
            SummaryMetricRow(
                dotColor = colors.youtubeColor,
                label = "Total Entertainment (Social, Video, Gaming)",
                value = TimeCalculationEngine.formatDuration(dailySummary.totalEntertainmentMinutes)
            )
            SummaryMetricRow(
                dotColor = colors.sleepColor,
                label = "${settings.configFor(ActivityType.SLEEP).displayName} Time",
                value = TimeCalculationEngine.formatDuration(dailySummary.totalSleepMinutes)
            )

            HorizontalDivider(color = colors.border)

            SummaryMetricRow(
                dotColor = colors.deepAccent,
                label = stringResource(R.string.total_tracked_time),
                value = TimeCalculationEngine.formatDuration(dailySummary.totalTrackedMinutes),
                bold = true
            )
            SummaryMetricRow(
                dotColor = colors.unallocatedColor,
                label = stringResource(R.string.unallocated_time),
                value = if (dailySummary.isCurrentDay) {
                    TimeCalculationEngine.formatHoursMinutesPadded(dailySummary.unallocatedMinutes)
                } else {
                    TimeCalculationEngine.formatDuration(dailySummary.unallocatedMinutes)
                }
            )
            if (dailySummary.isCurrentDay) {
                SummaryMetricRow(
                    dotColor = colors.deepAccent.copy(alpha = 0.7f),
                    label = stringResource(R.string.time_left_today),
                    value = TimeCalculationEngine.formatHoursMinutesPadded(dailySummary.timeLeftTodayMinutes)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(
    dotColor: Color,
    label: String,
    value: String,
    bold: Boolean = false
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = if (bold) colors.primaryText else colors.secondaryText
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = colors.primaryText
        )
    }
}
