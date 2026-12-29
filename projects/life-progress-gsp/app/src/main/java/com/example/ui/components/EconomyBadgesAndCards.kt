package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.DailyStudyTargetStatus
import com.example.model.GamingDayStatus
import com.example.model.Milestone1Status
import com.example.model.SocialMediaDayStatus
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Top-right persistent virtual money balance pill ("12.45 MONEY", "0.00 MONEY", "-0.15 MONEY").
 * - Positive (> 0): Lime-green background, dark text, positive money icon.
 * - Zero (== 0): Neutral card styling.
 * - Negative (< 0): Red container, red border, bright red text, warning icon, subtle shake on change.
 */
@Composable
fun VirtualMoneyBalancePill(
    balance: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val milli = DisciplineEconomyEngine.toMilli(balance)
    val isNegative = milli < 0L
    val isPositive = milli > 0L

    val animatedBalance by animateFloatAsState(
        targetValue = balance.toFloat(),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "wallet_balance_counter"
    )
    val shakeX = androidx.compose.runtime.remember { Animatable(0f) }
    LaunchedEffect(milli) {
        if (milli < 0L) {
            for (dx in listOf(-6f, 6f, -4f, 4f, 0f)) {
                shakeX.animateTo(dx, tween(45))
            }
        }
    }

    val pillBg by animateColorAsState(
        targetValue = when {
            isNegative -> colors.errorContainer
            isPositive -> colors.primaryAccent
            else -> colors.cardBackground
        },
        animationSpec = tween(260),
        label = "wallet_pill_bg"
    )
    val pillBorder by animateColorAsState(
        targetValue = when {
            isNegative -> colors.errorText
            isPositive -> colors.deepAccent.copy(alpha = 0.55f)
            else -> colors.border
        },
        animationSpec = tween(260),
        label = "wallet_pill_border"
    )
    val pillContent = when {
        isNegative -> colors.errorText
        isPositive -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> colors.primaryText
    }

    Surface(
        modifier = modifier
            .offset { IntOffset(shakeX.value.roundToInt(), 0) }
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("top_money_balance_pill"),
        shape = RoundedCornerShape(999.dp),
        color = pillBg,
        border = BorderStroke(if (isNegative) 1.5.dp else 1.dp, pillBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = if (isNegative) Icons.Outlined.WarningAmber else Icons.Outlined.MonetizationOn,
                contentDescription = if (isNegative) "Negative Virtual Money Balance" else "Virtual Money Balance",
                tint = pillContent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "${DisciplineEconomyEngine.formatMoney(animatedBalance.toDouble())} MONEY",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = pillContent
            )
        }
    }
}

/**
 * GATE 2028 — First Milestone Card (100 Study Hours in 20 Days -> 20.00 Money).
 * Tracks strictly actual completed study hours (concentration bonuses never inflate hours).
 */
@Composable
fun GateMilestoneCard(
    milestone: Milestone1Status,
    onOpenEconomy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val progressRatio = (milestone.completedStudyMinutes.toFloat() /
        milestone.effectiveTargetStudyMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "m1_progress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "overdue_pulse")
    val overdueAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "overdue_border_alpha"
    )

    val cardBorder = when {
        milestone.isOverdue -> colors.errorText.copy(alpha = overdueAlpha)
        milestone.isCompleted -> colors.deepAccent
        else -> colors.border
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenEconomy)
            .testTag("gate_milestone_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(if (milestone.isOverdue || milestone.isCompleted) 1.5.dp else 1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (milestone.isOverdue) colors.errorContainer else colors.primaryAccent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (milestone.isOverdue) Icons.Outlined.WarningAmber else Icons.Outlined.EmojiEvents,
                            contentDescription = "GATE 2028 Milestone",
                            tint = if (milestone.isOverdue) colors.errorText else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "GATE 2028 — FIRST MILESTONE",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryText
                        )
                        Text(
                            text = "100h Study in 20 Days • Deadline ${milestone.deadlineDate.formatShort()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                val (badgeBg, badgeFg, badgeText) = when {
                    milestone.isCompleted -> Triple(
                        colors.primaryAccent,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        "ACHIEVED"
                    )
                    milestone.isOverdue -> Triple(
                        colors.errorContainer,
                        colors.errorText,
                        "OVERDUE ${milestone.overdueDays}d"
                    )
                    else -> Triple(
                        colors.cardBackgroundAlt,
                        colors.primaryText,
                        "${milestone.daysRemaining}d LEFT"
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (milestone.isOverdue) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.errorContainer,
                    border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("milestone_overdue_warning")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Your 100-hour milestone is overdue!",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.errorText
                        )
                        Text(
                            text = "Your reward is decreasing (${milestone.totalDecayPercentage.toInt()}% decay: -${DisciplineEconomyEngine.formatMoney(milestone.lostRewardMoney)} pending reward). Study ${TimeCalculationEngine.formatDuration(milestone.recoveryStudyMinutes)} extra to recover your full reward.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.errorText
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val completedHours = milestone.completedStudyMinutes / 60.0
                val targetHours = milestone.effectiveTargetStudyMinutes / 60.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Study: ${String.format(Locale.US, "%.1f", completedHours)} / ${String.format(Locale.US, "%.1f", targetHours)} hrs",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.primaryText
                    )
                    Text(
                        text = "Money: ${DisciplineEconomyEngine.formatMoney(milestone.earnedMoneyTowardMilestone)} / ${DisciplineEconomyEngine.formatMoney(milestone.eligibleRewardMoney)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.secondaryText
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.unallocatedColor)
                ) {
                    if (animatedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (milestone.isOverdue) colors.warningText else colors.studyColor)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStatColumn(
                    label = "Remaining",
                    value = TimeCalculationEngine.formatDuration(milestone.remainingStudyMinutes)
                )
                MiniStatColumn(
                    label = if (milestone.isOverdue) "Eligible Reward" else "Required / Day",
                    value = if (milestone.isOverdue) {
                        "${DisciplineEconomyEngine.formatMoney(milestone.eligibleRewardMoney)} M"
                    } else {
                        TimeCalculationEngine.formatDuration(milestone.requiredDailyAverageMinutes)
                    }
                )
                MiniStatColumn(
                    label = "Pending Reward",
                    value = "${DisciplineEconomyEngine.formatMoney(milestone.pendingRewardMoney)} M"
                )
            }
        }
    }
}

/**
 * Prominent lime-green banner shown on Home & Discipline Economy whenever today is a scheduled Reward Day.
 */
@Composable
fun ActiveRewardDayBanner(
    activeReward: com.example.model.ActiveRewardDayInfo?,
    onOpenRewards: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeReward == null) return
    val colors = AppTheme.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenRewards)
            .testTag("active_reward_day_banner"),
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryAccent,
        border = BorderStroke(1.5.dp, colors.deepAccent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = "Today Is Reward Day",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TODAY IS REWARD DAY!",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = activeReward.rewardName.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Congratulations! You earned this reward through your discipline.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            val secondBenefitLine = if (activeReward.isCheatDayLite) {
                "• 2 hours of combined social media & video content without extra penalty (${TimeCalculationEngine.formatDuration(activeReward.socialExemptionRemainingMinutes)} remaining)"
            } else {
                "• 1 movie (3 hours)"
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Today's benefits:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "• 2 packets of Lays",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = secondBenefitLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "• Only 3 hours of study required today",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

/**
 * Reward System 3.0 Daily Study Compensation Card with 3 visual states:
 * - No deficit: Green success / clean study minimum card
 * - Deficit exists (<= 4h): Amber/yellow warning card ("STUDY COMPENSATION REQUIRED")
 * - Large accumulated deficit (> 4h): Red warning card ("STUDY COMPENSATION REQUIRED")
 * Shows FIFO multi-day origin dates separately and respects 3h Reward-Day minimum without erasing prior deficits.
 */
@Composable
fun DailyStudyCompensationCard(
    status: DailyStudyTargetStatus,
    onLogStudy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val hasDeficit = status.previousDeficitMinutes > 0
    val remainingComp = status.remainingCompensationMinutes
    val isLargeDeficit = hasDeficit && remainingComp > 240 && !status.isTargetCompleted
    val isAmberWarning = hasDeficit && !isLargeDeficit && !status.isTargetCompleted

    val progress = (status.completedMinutes.toFloat() / status.totalRequiredMinutes.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "daily_comp_progress"
    )

    val containerBg = when {
        isLargeDeficit -> colors.errorContainer
        isAmberWarning -> colors.warningContainer
        status.isTargetCompleted -> colors.studyColor.copy(alpha = 0.14f)
        else -> colors.cardBackground
    }
    val borderStrokeColor = when {
        isLargeDeficit -> colors.errorText
        isAmberWarning -> colors.warningText
        status.isTargetCompleted -> colors.studyColor
        status.isRewardDayReducedTarget -> colors.deepAccent
        else -> colors.studyColor.copy(alpha = 0.45f)
    }
    val accentTint = when {
        isLargeDeficit -> colors.errorText
        isAmberWarning -> colors.warningText
        else -> colors.studyColor
    }
    val headlineText = when {
        hasDeficit && !status.isTargetCompleted -> "STUDY COMPENSATION REQUIRED"
        status.isTargetCompleted && hasDeficit -> "STUDY COMPENSATION CLEARED"
        status.isRewardDayReducedTarget -> "REWARD DAY STUDY MINIMUM"
        else -> "DAILY STUDY MINIMUM"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onLogStudy)
            .testTag("daily_study_compensation_card"),
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(if (hasDeficit || status.isTargetCompleted) 1.5.dp else 1.dp, borderStrokeColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            status.isTargetCompleted -> Icons.Outlined.CheckCircle
                            hasDeficit -> Icons.Outlined.WarningAmber
                            else -> Icons.Outlined.Bolt
                        },
                        contentDescription = headlineText,
                        tint = accentTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = headlineText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isLargeDeficit) colors.errorText else if (isAmberWarning) colors.warningText else colors.primaryText
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        status.isTargetCompleted -> colors.primaryAccent
                        isLargeDeficit -> colors.errorText.copy(alpha = 0.16f)
                        isAmberWarning -> colors.warningText.copy(alpha = 0.16f)
                        else -> colors.cardBackgroundAlt
                    }
                ) {
                    Text(
                        text = if (status.isTargetCompleted) {
                            "TARGET MET"
                        } else {
                            "${TimeCalculationEngine.formatDuration(status.remainingMinutes)} LEFT"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = when {
                            status.isTargetCompleted -> MaterialTheme.colorScheme.onPrimaryContainer
                            isLargeDeficit -> colors.errorText
                            isAmberWarning -> colors.warningText
                            else -> colors.primaryText
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (status.isRewardDayReducedTarget) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.primaryAccent.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasDeficit) {
                            "Reward Day active (${status.activeRewardName ?: "Reward"}): today's base minimum is 3h instead of 5h. Previous study deficit still carries forward."
                        } else {
                            "Reward Day active (${status.activeRewardName ?: "Reward"}): only 3 hours of study required today!"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (hasDeficit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStatColumn(
                        label = if (status.isRewardDayReducedTarget) "Reward Target" else "Normal Target",
                        value = TimeCalculationEngine.formatDuration(status.normalTargetMinutes)
                    )
                    MiniStatColumn(
                        label = "Compensation",
                        value = "+${TimeCalculationEngine.formatDuration(status.previousDeficitMinutes)}"
                    )
                    MiniStatColumn(
                        label = "Total Required",
                        value = TimeCalculationEngine.formatDuration(status.totalRequiredMinutes)
                    )
                }

                // Multi-day FIFO origin breakdown (COMPENSATION HISTORY)
                if (status.initialDayDeficits.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, borderStrokeColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compensation_history_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val remainingByOrigin = status.outstandingDeficits.associateBy { it.originDate }
                            Text(
                                text = if (status.initialDayDeficits.size > 1) {
                                    "COMPENSATION HISTORY (OLDEST CLEARED FIRST)"
                                } else {
                                    "DEFICIT ORIGIN"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.secondaryText
                            )
                            status.initialDayDeficits.forEach { origin ->
                                val remNow = remainingByOrigin[origin.originDate]?.remainingMinutes ?: 0
                                val isCleared = remNow == 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = origin.originDate.formatShort(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = when {
                                            isCleared -> "Cleared (${TimeCalculationEngine.formatDuration(origin.remainingMinutes)})"
                                            remNow < origin.remainingMinutes -> "${TimeCalculationEngine.formatDuration(remNow)} left (of ${TimeCalculationEngine.formatDuration(origin.remainingMinutes)})"
                                            else -> TimeCalculationEngine.formatDuration(origin.remainingMinutes)
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (isCleared) colors.studyColor else accentTint
                                    )
                                }
                            }
                            if (status.initialDayDeficits.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Total remaining compensation",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = TimeCalculationEngine.formatDuration(remainingComp),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (remainingComp == 0) colors.studyColor else accentTint
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Completed today: ${TimeCalculationEngine.formatDuration(status.completedMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                    Text(
                        text = "Remaining: ${TimeCalculationEngine.formatDuration(status.remainingMinutes)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.primaryText
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStatColumn(
                        label = if (status.isRewardDayReducedTarget) "Reward Minimum" else "Daily Minimum",
                        value = TimeCalculationEngine.formatDuration(status.normalTargetMinutes)
                    )
                    MiniStatColumn("Completed", TimeCalculationEngine.formatDuration(status.completedMinutes))
                    MiniStatColumn("Remaining", TimeCalculationEngine.formatDuration(status.remainingMinutes))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.unallocatedColor)
            ) {
                if (animatedProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentTint)
                    )
                }
            }
        }
    }
}

/**
 * Red warning banner when combined Instagram + YouTube usage exceeds 2 hours,
 * plus green exemption banner when Reward 01's 2-hour scheduled day exemption (or legacy window) is active.
 */
@Composable
fun SocialMediaLimitBanner(
    social: SocialMediaDayStatus,
    onOpenEconomy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    if (social.isReward01ExemptDay) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenEconomy)
                .testTag("social_exemption_active_banner"),
            shape = RoundedCornerShape(16.dp),
            color = colors.primaryAccent.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, colors.deepAccent)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = "Reward 01 Social Exemption Active",
                    tint = colors.studyColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Cheat Day Lite: 2h Social & Video Exemption Active",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Instagram ${TimeCalculationEngine.formatDuration(social.instagramMinutes)} + YouTube ${TimeCalculationEngine.formatDuration(social.youtubeMinutes)} = ${TimeCalculationEngine.formatDuration(social.totalUsageMinutes)} • Free allowance left: ${TimeCalculationEngine.formatDuration(social.exemptionRemainingMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
        }
    } else if (social.activeExemptionClaim != null && social.exemptionRemainingMinutes > 0) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenEconomy)
                .testTag("social_exemption_active_banner"),
            shape = RoundedCornerShape(16.dp),
            color = colors.primaryAccent,
            border = BorderStroke(1.dp, colors.deepAccent)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = "Social Media Exemption Active",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cheat Day Lite Exemption Active",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${TimeCalculationEngine.formatDuration(social.exemptionRemainingMinutes)} remaining — no social media penalty during this window",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }

    if (social.isLimitExceeded) {
        val pulseTransition = rememberInfiniteTransition(label = "social_warn_pulse")
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "social_warn_alpha"
        )

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenEconomy)
                .testTag("social_limit_exceeded_banner"),
            shape = RoundedCornerShape(16.dp),
            color = colors.errorContainer,
            border = BorderStroke(1.5.dp, colors.errorText.copy(alpha = pulseAlpha))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.errorText.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = "Social media limit exceeded",
                        tint = colors.errorText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SOCIAL MEDIA & VIDEO LIMIT EXCEEDED (2h)!",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.errorText
                    )
                    Text(
                        text = "Instagram: ${TimeCalculationEngine.formatDuration(social.instagramMinutes)} • YouTube: ${TimeCalculationEngine.formatDuration(social.youtubeMinutes)} • Combined: ${TimeCalculationEngine.formatDuration(social.totalUsageMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.errorText
                    )
                    Text(
                        text = if (social.isReward01ExemptDay) {
                            "First 2h exempt (Reward Day) • Excess (${TimeCalculationEngine.formatDuration(social.excessMinutes)}): -${DisciplineEconomyEngine.formatMoney(social.penaltyAmount)} Money"
                        } else {
                            "Normal: -${DisciplineEconomyEngine.formatMoney(social.normalPenaltyAmount)} M • Excess (${TimeCalculationEngine.formatDuration(social.excessMinutes)}): -${DisciplineEconomyEngine.formatMoney(social.excessPenaltyAmount)} M • Total: -${DisciplineEconomyEngine.formatMoney(social.penaltyAmount)} Money"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.errorText
                    )
                }
            }
        }
    }
}

/**
 * Red warning banner when daily Video Game usage exceeds the 2-hour normal tier.
 */
@Composable
fun GamingLimitBanner(
    gaming: GamingDayStatus,
    onOpenEconomy: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!gaming.isLimitExceeded) return
    val colors = AppTheme.colors
    val pulseTransition = rememberInfiniteTransition(label = "gaming_warn_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gaming_warn_alpha"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenEconomy)
            .testTag("gaming_limit_exceeded_banner"),
        shape = RoundedCornerShape(16.dp),
        color = colors.errorContainer,
        border = BorderStroke(1.5.dp, colors.errorText.copy(alpha = pulseAlpha))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.errorText.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = "Gaming limit exceeded",
                    tint = colors.errorText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Gaming 1-hour allowance exceeded!",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.errorText
                )
                Text(
                    text = "Normal: -${DisciplineEconomyEngine.formatMoney(gaming.normalPenaltyAmount)} M • Excess (${TimeCalculationEngine.formatDuration(gaming.excessMinutes)}): -${DisciplineEconomyEngine.formatMoney(gaming.excessPenaltyAmount)} M",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.errorText
                )
                Text(
                    text = "Total gaming penalty today: -${DisciplineEconomyEngine.formatMoney(gaming.penaltyAmount)} Money (${DisciplineEconomyEngine.formatMoney(gaming.excessRatePer10Min)}/10m excess)",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.errorText
                )
            }
        }
    }
}

@Composable
private fun MiniStatColumn(label: String, value: String) {
    val colors = AppTheme.colors
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.primaryText
        )
    }
}
