package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.ConcentrationLevel
import com.example.model.EconomyAnimationEvent
import com.example.model.PenaltySource
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Centered celebratory / warning overlay for Discipline Economy 2.0:
 * - Study Concentration Bonus / Positive Earning (green particles, smooth counter, focus level & bonus)
 * - Social Media Penalty, Gaming Time Penalty, & Historical Adjustment (red shake, normal vs excess breakdown, negative balance debt callout)
 * - 100-Hour First Milestone & 30-Money Second Milestone celebrations
 * - Reward Claimed celebration
 */
@Composable
fun EconomyAnimationOverlay(
    event: EconomyAnimationEvent,
    onDismiss: () -> Unit,
    onAcknowledgeRewardDay: (String) -> Unit = {}
) {
    val colors = AppTheme.colors

    val scaleAnim = remember(event.eventId) { Animatable(0.84f) }
    val shakeAnim = remember(event.eventId) { Animatable(0f) }

    LaunchedEffect(event.eventId) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f)
        )
        if (event is EconomyAnimationEvent.MoneyLost) {
            for (delta in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
                shakeAnim.animateTo(delta, animationSpec = tween(48))
            }
        }
    }

    val isLoss = event is EconomyAnimationEvent.MoneyLost
    val effectiveDismiss: () -> Unit = {
        if (event is EconomyAnimationEvent.RewardDayActivated) {
            onAcknowledgeRewardDay(event.reservationId)
        } else {
            onDismiss()
        }
    }
    val backdropColor = if (isLoss) {
        Color(0xB82B0B0B)
    } else {
        Color(0xC80D1F12)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = effectiveDismiss
            )
            .testTag("economy_animation_overlay"),
        contentAlignment = Alignment.Center
    ) {
        if (!isLoss) {
            FloatingCelebrationParticles(
                primaryColor = colors.primaryAccent,
                secondaryColor = colors.deepAccent,
                modifier = Modifier.fillMaxSize()
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 460.dp)
                .offset { IntOffset(shakeAnim.value.roundToInt(), 0) }
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isLoss) colors.errorText.copy(alpha = 0.65f) else colors.deepAccent
            )
        ) {
            when (event) {
                is EconomyAnimationEvent.MoneyEarned -> MoneyEarnedContent(event, onDismiss)
                is EconomyAnimationEvent.MoneyLost -> MoneyLostContent(event, onDismiss)
                is EconomyAnimationEvent.FirstMilestoneCompleted -> Milestone1AchievedContent(event, onDismiss)
                is EconomyAnimationEvent.SecondMilestoneCompleted -> Milestone2AchievedContent(event, onDismiss)
                is EconomyAnimationEvent.RewardClaimed -> RewardClaimedContent(event, onDismiss)
                is EconomyAnimationEvent.RewardDayActivated -> RewardDayActivatedContent(
                    event = event,
                    onEnjoyToday = { onAcknowledgeRewardDay(event.reservationId) }
                )
            }
        }
    }
}

@Composable
private fun MoneyEarnedContent(
    event: EconomyAnimationEvent.MoneyEarned,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var started by remember(event.eventId) { mutableStateOf(false) }
    LaunchedEffect(event.eventId) { started = true }

    val animatedEarned by animateFloatAsState(
        targetValue = if (started) event.amountEarned.toFloat() else 0f,
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "earned_anim"
    )
    val animatedNewBal by animateFloatAsState(
        targetValue = if (started) event.newBalance.toFloat() else event.previousBalance.toFloat(),
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "new_bal_anim"
    )

    val conc = event.concentrationLevel
    val headlineTitle = when (conc) {
        ConcentrationLevel.HIGH -> "EXCELLENT FOCUS!"
        ConcentrationLevel.MEDIUM -> "GREAT FOCUS!"
        else -> "CONGRATULATIONS!"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (conc != null && conc != ConcentrationLevel.NORMAL) {
                    Icons.Outlined.Psychology
                } else {
                    Icons.Outlined.CheckCircle
                },
                contentDescription = "Money earned",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = headlineTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colors.studyColor
        )

        Text(
            text = "You earned +${DisciplineEconomyEngine.formatMoney(animatedEarned.toDouble())} Money",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.primaryText,
            textAlign = TextAlign.Center
        )

        // Concentration details strip for study sessions
        if (conc != null && event.studyDurationMinutes > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, if (conc == ConcentrationLevel.HIGH) colors.deepAccent else colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BalanceRow("Concentration", conc.label, if (conc == ConcentrationLevel.HIGH) colors.studyColor else colors.primaryText, bold = true)
                    BalanceRow("Study Duration", TimeCalculationEngine.formatDuration(event.studyDurationMinutes), colors.primaryText)
                    BalanceRow(
                        "Bonus Earned",
                        if (event.bonusPercent > 0) "+${event.bonusPercent}%" else "0% (Standard)",
                        if (event.bonusPercent > 0) colors.studyColor else colors.secondaryText
                    )
                }
            }
        } else {
            Text(
                text = event.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
                textAlign = TextAlign.Center
            )
        }

        BalanceTransitionBox(
            previousBalance = event.previousBalance,
            deltaLabel = "Amount Earned",
            deltaText = "+${DisciplineEconomyEngine.formatMoney(event.amountEarned)}",
            deltaColor = colors.studyColor,
            newBalance = animatedNewBal.toDouble()
        )

        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dismiss_economy_overlay_button")
        ) {
            Text("Continue", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MoneyLostContent(
    event: EconomyAnimationEvent.MoneyLost,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var started by remember(event.eventId) { mutableStateOf(false) }
    LaunchedEffect(event.eventId) { started = true }

    val animatedLost by animateFloatAsState(
        targetValue = if (started) event.amountLost.toFloat() else 0f,
        animationSpec = tween(620, easing = FastOutSlowInEasing),
        label = "lost_anim"
    )
    val animatedNewBal by animateFloatAsState(
        targetValue = if (started) event.newBalance.toFloat() else event.previousBalance.toFloat(),
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "lost_bal_anim"
    )

    val isNegativeAfter = DisciplineEconomyEngine.toMilli(event.newBalance) < 0L
    val amountToZero = if (isNegativeAfter) abs(event.newBalance) else 0.0

    val headline = when (event.source) {
        PenaltySource.SOCIAL_MEDIA -> if (event.isExcessTriggered) {
            "SOCIAL MEDIA LIMIT EXCEEDED!"
        } else {
            "SOCIAL MEDIA & VIDEO PENALTY!"
        }
        PenaltySource.GAMING -> "GAMING TIME PENALTY!"
        PenaltySource.HISTORICAL_ADJUSTMENT -> "BALANCE ADJUSTED"
    }
    val normalLabel = when (event.source) {
        PenaltySource.GAMING -> "Normal Gaming Penalty"
        else -> "Normal Usage Penalty"
    }
    val excessLabel = when (event.source) {
        PenaltySource.GAMING -> "Excess Gaming Penalty"
        else -> "Excess Usage Penalty"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(colors.errorContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (event.source == PenaltySource.GAMING) {
                    Icons.Outlined.SportsEsports
                } else {
                    Icons.Outlined.WarningAmber
                },
                contentDescription = headline,
                tint = colors.errorText,
                modifier = Modifier.size(32.dp)
            )
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium,
            color = colors.errorText,
            textAlign = TextAlign.Center
        )

        Text(
            text = "You lost -${DisciplineEconomyEngine.formatMoney(animatedLost.toDouble())} Money",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.primaryText,
            textAlign = TextAlign.Center
        )

        Text(
            text = event.reason,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
            textAlign = TextAlign.Center
        )

        // Detailed penalty & balance breakdown
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (event.source == PenaltySource.SOCIAL_MEDIA && event.combinedSocialMinutes > 0) {
                    BalanceRow("Instagram", TimeCalculationEngine.formatDuration(event.instagramMinutes), colors.primaryText)
                    BalanceRow("YouTube", TimeCalculationEngine.formatDuration(event.youtubeMinutes), colors.primaryText)
                    BalanceRow("Combined Usage", TimeCalculationEngine.formatDuration(event.combinedSocialMinutes), colors.primaryText, bold = true)
                    if (event.excessMinutes > 0) {
                        BalanceRow("Excess (> 2h)", TimeCalculationEngine.formatDuration(event.excessMinutes), colors.errorText)
                    }
                    HorizontalDivider(color = colors.border)
                }
                if (event.source == PenaltySource.SOCIAL_MEDIA || event.source == PenaltySource.GAMING) {
                    BalanceRow(normalLabel, "-${DisciplineEconomyEngine.formatMoney(event.normalPenalty)} M", colors.errorText)
                    BalanceRow(
                        excessLabel,
                        if (event.excessPenalty > 0.0) "-${DisciplineEconomyEngine.formatMoney(event.excessPenalty)} M" else "0.00 M",
                        if (event.excessPenalty > 0.0) colors.errorText else colors.secondaryText
                    )
                    HorizontalDivider(color = colors.border)
                }
                BalanceRow("Previous Balance", "${DisciplineEconomyEngine.formatMoney(event.previousBalance)} M", colors.secondaryText)
                BalanceRow("Total Deduction", "-${DisciplineEconomyEngine.formatMoney(event.amountLost)} M", colors.errorText)
                HorizontalDivider(color = colors.border)
                BalanceRow(
                    "New Balance",
                    "${DisciplineEconomyEngine.formatMoney(animatedNewBal.toDouble())} M",
                    if (isNegativeAfter) colors.errorText else colors.primaryText,
                    bold = true
                )
            }
        }

        // Negative balance debt callout (Section 3)
        if (isNegativeAfter) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.errorContainer,
                border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("negative_balance_warning_box")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "OH NO! Your balance is now ${DisciplineEconomyEngine.formatMoney(event.newBalance)} Money.",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.errorText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "You need to earn ${DisciplineEconomyEngine.formatMoney(amountToZero)} Money to return to zero.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.errorText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.errorContainer,
                contentColor = colors.errorText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dismiss_economy_overlay_button")
        ) {
            Text("Understood", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Milestone1AchievedContent(
    event: EconomyAnimationEvent.FirstMilestoneCompleted,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.EmojiEvents,
                contentDescription = "First Milestone Achieved",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(38.dp)
            )
        }

        Text(
            text = "100 HOURS COMPLETED!",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.primaryText,
            textAlign = TextAlign.Center
        )

        Text(
            text = "GATE 2028 — FIRST MILESTONE ACHIEVED",
            style = MaterialTheme.typography.labelLarge,
            color = colors.studyColor,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.primaryAccent
        ) {
            Text(
                text = "${DisciplineEconomyEngine.formatMoney(event.unlockedMoney)} MONEY UNLOCKED",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        Text(
            text = "Visit the Reward Store to claim Cheat Day Lite and unlock the 10-day Premium Celebration Challenge.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
            textAlign = TextAlign.Center
        )

        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dismiss_economy_overlay_button")
        ) {
            Text("Awesome!", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Milestone2AchievedContent(
    event: EconomyAnimationEvent.SecondMilestoneCompleted,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.EmojiEvents,
                contentDescription = "Second Milestone Achieved",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(38.dp)
            )
        }

        Text(
            text = "${DisciplineEconomyEngine.formatMoney(event.unlockedMoney)} MONEY ACHIEVED!",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.primaryText,
            textAlign = TextAlign.Center
        )

        Text(
            text = "SECOND MILESTONE — PREMIUM CELEBRATION UNLOCKED",
            style = MaterialTheme.typography.labelLarge,
            color = colors.studyColor,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Incredible discipline! You completed the 10-day sprint. Head to the Reward Store to claim your Premium Celebration.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
            textAlign = TextAlign.Center
        )

        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dismiss_economy_overlay_button")
        ) {
            Text("Celebrate", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun RewardClaimedContent(
    event: EconomyAnimationEvent.RewardClaimed,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val scheduled = event.scheduledDate
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (scheduled != null) Icons.Outlined.EventAvailable else Icons.Outlined.CardGiftcard,
                contentDescription = "Reward Claimed",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = if (scheduled != null) "REWARD DAY RESERVED!" else "REWARD CLAIMED!",
            style = MaterialTheme.typography.labelLarge,
            color = colors.studyColor
        )

        Text(
            text = event.rewardName,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.primaryText,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Spent ${DisciplineEconomyEngine.formatMoney(event.cost)} Money from your discipline wallet.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
            textAlign = TextAlign.Center
        )

        if (scheduled != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SCHEDULED REWARD DATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    Text(
                        text = "${scheduled.dayOfWeekName()}, ${scheduled.formatLong()}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.studyColor,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Your benefits (including the 3-hour study minimum) will activate automatically on that day and expire at midnight.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (event.includesExemption) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Text(
                    text = "Your 2-hour penalty-free social media window is ready in the Reward Store.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dismiss_economy_overlay_button")
        ) {
            Text("Done", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Full celebratory screen displayed once automatically when a scheduled Reward Day arrives (Section 6).
 */
@Composable
private fun RewardDayActivatedContent(
    event: EconomyAnimationEvent.RewardDayActivated,
    onEnjoyToday: () -> Unit
) {
    val colors = AppTheme.colors
    val pulse = rememberInfiniteTransition(label = "reward_day_icon_pulse")
    val iconScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reward_day_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(26.dp)
            .testTag("reward_day_activation_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
                .clip(CircleShape)
                .background(colors.primaryAccent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.EmojiEvents,
                contentDescription = "Today Is Your Reward Day",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(42.dp)
            )
        }

        Text(
            text = "TODAY IS YOUR REWARD DAY!",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.primaryText,
            textAlign = TextAlign.Center
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Congratulations!",
                style = MaterialTheme.typography.titleMedium,
                color = colors.studyColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = "You earned ${event.rewardName} through your study progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
                textAlign = TextAlign.Center
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.2.dp, colors.deepAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Your benefits today (${event.selectedDate.formatShort()}):",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.deepAccent
                )
                RewardActivationBenefitItem(
                    icon = Icons.Outlined.Fastfood,
                    text = "2 packets of Lays"
                )
                if (event.isCheatDayLite) {
                    RewardActivationBenefitItem(
                        icon = Icons.Outlined.PhotoCamera,
                        text = "2 hours of combined social media & video content without extra penalty"
                    )
                } else {
                    RewardActivationBenefitItem(
                        icon = Icons.Outlined.Movie,
                        text = "1 movie (3 hours)"
                    )
                }
                RewardActivationBenefitItem(
                    icon = Icons.Outlined.MenuBook,
                    text = "Only 3 hours of study required today"
                )
            }
        }

        Button(
            onClick = onEnjoyToday,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("lets_enjoy_today_button")
        ) {
            Text(
                text = "Let's Enjoy Today",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun RewardActivationBenefitItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.studyColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.primaryText
        )
    }
}

@Composable
private fun BalanceTransitionBox(
    previousBalance: Double,
    deltaLabel: String,
    deltaText: String,
    deltaColor: Color,
    newBalance: Double
) {
    val colors = AppTheme.colors
    val isNeg = DisciplineEconomyEngine.toMilli(newBalance) < 0L
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BalanceRow("Previous Balance", "${DisciplineEconomyEngine.formatMoney(previousBalance)} M", colors.secondaryText)
            BalanceRow(deltaLabel, "$deltaText M", deltaColor)
            HorizontalDivider(color = colors.border)
            BalanceRow(
                "New Balance",
                "${DisciplineEconomyEngine.formatMoney(newBalance)} M",
                if (isNeg) colors.errorText else colors.primaryText,
                bold = true
            )
        }
    }
}

@Composable
private fun BalanceRow(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) colors.primaryText else colors.secondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = valueColor
        )
    }
}

@Composable
private fun FloatingCelebrationParticles(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "celebration_particles")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_phase"
    )

    Canvas(modifier = modifier) {
        val count = 18
        for (i in 0 until count) {
            val baseX = ((i * 73 + 17) % 100) / 100f * size.width
            val baseY = ((i * 41 + 11) % 100) / 100f * size.height
            val dx = cos(phase + i * 0.7f) * 18.dp.toPx()
            val dy = sin(phase + i * 0.9f) * 22.dp.toPx()
            val radius = (3.5f + (i % 4) * 1.4f).dp.toPx()
            drawCircle(
                color = if (i % 2 == 0) primaryColor.copy(alpha = 0.55f) else secondaryColor.copy(alpha = 0.5f),
                radius = radius,
                center = Offset(baseX + dx, baseY + dy)
            )
        }
    }
}
