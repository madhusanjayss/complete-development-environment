package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.TimeCalculationEngine
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityConfig
import com.example.model.ActivityDayStat
import com.example.model.SessionTimerUtils
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ActivityCard(
    config: ActivityConfig,
    stat: ActivityDayStat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeTimer: ActiveSessionTimer? = null,
    onLongClick: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val activityColor = config.type.color(colors)
    val isTimerActiveHere = activeTimer?.activityType == config.type
    val isTimerRunningHere = isTimerActiveHere && activeTimer?.isRunning == true

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.75f),
        label = "card_press_scale"
    )

    val animatedMinutes by animateIntAsState(
        targetValue = stat.totalMinutes,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "animated_duration_minutes"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (stat.percentageOfDay / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "animated_progress_bar"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else {
                    null
                },
                onLongClickLabel = when {
                    onLongClick == null -> null
                    isTimerRunningHere -> "Stop ${config.displayName} timer"
                    else -> "Start live ${config.displayName} timer"
                }
            )
            .testTag("activity_card_${config.type.storageKey.lowercase(Locale.US)}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (isTimerActiveHere) 1.5.dp else 1.dp,
            color = when {
                isTimerRunningHere -> activityColor.copy(alpha = 0.85f)
                isTimerActiveHere -> colors.deepAccent.copy(alpha = 0.55f)
                else -> colors.border
            }
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(activityColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = config.icon,
                            contentDescription = config.displayName,
                            tint = activityColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = config.displayName.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isTimerActiveHere && activeTimer != null) {
                    val elapsedMs = rememberActiveElapsedMillis(activeTimer)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (activeTimer.isRunning) colors.primaryAccent else colors.cardBackgroundAlt,
                        border = if (activeTimer.isRunning) null else BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("activity_card_live_badge_${config.type.storageKey.lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (activeTimer.isRunning) {
                                PulsingLiveDot(
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    size = 7.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = "Paused",
                                    tint = colors.deepAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = SessionTimerUtils.formatStopwatch(elapsedMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (activeTimer.isRunning) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    colors.primaryText
                                }
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.primaryAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Log ${config.displayName}",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (animatedMinutes == 0) "0m" else TimeCalculationEngine.formatDuration(animatedMinutes),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.primaryText
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sessionLabel = when (stat.sessionCount) {
                    0 -> "No sessions"
                    1 -> "1 session"
                    else -> "${stat.sessionCount} sessions"
                }
                Text(
                    text = sessionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                Text(
                    text = String.format(Locale.US, "%.1f%% of day", stat.percentageOfDay),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Minimal progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.unallocatedColor)
            ) {
                if (animatedProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress.coerceAtLeast(0.015f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(activityColor)
                    )
                }
            }

            if (onLongClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isTimerRunningHere) "Hold to stop & save" else "Hold to start live timer",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isTimerRunningHere) activityColor.copy(alpha = 0.85f) else colors.secondaryText.copy(alpha = 0.7f)
                )
            }
        }
    }
}
