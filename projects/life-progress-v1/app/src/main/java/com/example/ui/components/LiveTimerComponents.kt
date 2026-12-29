package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.TimeCalculationEngine
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.ConcentrationLevel
import com.example.model.PendingStudyTimerStop
import com.example.model.SessionTimerUtils
import com.example.model.TimeOfDay
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

/**
 * Ticks every second using wall-clock time so elapsed duration stays accurate across
 * configuration changes and backgrounding.
 */
@Composable
fun rememberElapsedMillis(startMillis: Long): Long {
    var elapsed by remember(startMillis) {
        mutableLongStateOf((System.currentTimeMillis() - startMillis).coerceAtLeast(0L))
    }
    LaunchedEffect(startMillis) {
        while (true) {
            elapsed = (System.currentTimeMillis() - startMillis).coerceAtLeast(0L)
            delay(1000L)
        }
    }
    return elapsed
}

/**
 * Computes active elapsed milliseconds for a running or paused [ActiveSessionTimer].
 * Freezes cleanly with zero polling while paused, and derives active time from persisted
 * timestamps while running.
 */
@Composable
fun rememberElapsedMillis(timer: ActiveSessionTimer): Long {
    var elapsed by remember(
        timer.startDateTimeMillis,
        timer.isPaused,
        timer.accumulatedActiveMillis,
        timer.lastResumeMillis,
        timer.pausedAtMillis,
        timer.completedSegments
    ) {
        mutableLongStateOf(
            timer.elapsedActiveMillis(
                if (timer.isPaused) timer.pausedAtMillis ?: System.currentTimeMillis()
                else System.currentTimeMillis()
            )
        )
    }
    LaunchedEffect(
        timer.startDateTimeMillis,
        timer.isPaused,
        timer.accumulatedActiveMillis,
        timer.lastResumeMillis,
        timer.pausedAtMillis,
        timer.completedSegments
    ) {
        if (timer.isPaused) return@LaunchedEffect
        while (true) {
            elapsed = timer.elapsedActiveMillis(System.currentTimeMillis())
            delay(1000L)
        }
    }
    return elapsed
}

@Composable
fun PulsingLiveDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_dot_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Compact ticking pill displayed in the persistent top utility bar whenever a live timer is running.
 */
@Composable
fun TopActiveTimerPill(
    activeTimer: ActiveSessionTimer,
    settings: AppSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val config = settings.configFor(activeTimer.activityType)
    val activityColor = activeTimer.activityType.color(colors)
    val elapsedMs = rememberElapsedMillis(activeTimer)
    val isPaused = activeTimer.isPaused

    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("top_active_timer_pill"),
        shape = RoundedCornerShape(999.dp),
        color = if (isPaused) colors.cardBackgroundAlt else activityColor.copy(alpha = 0.16f),
        border = BorderStroke(
            width = 1.dp,
            color = activityColor.copy(alpha = if (isPaused) 0.42f else 0.65f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isPaused) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = "Paused",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                PulsingLiveDot(color = activityColor, size = 7.dp)
            }
            Text(
                text = config.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 88.dp)
            )
            Text(
                text = SessionTimerUtils.formatStopwatch(elapsedMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isPaused) colors.secondaryText else activityColor
            )
        }
    }
}

/**
 * Prominent live session banner on Home Screen allowing instant monitoring, single dynamic
 * Pause/Resume toggle (tap button or long-press banner), and one-tap Stop & Finish.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeActiveTimerBanner(
    activeTimer: ActiveSessionTimer?,
    settings: AppSettings,
    onOpenTimer: (ActivityType) -> Unit,
    onStopTimer: () -> Unit,
    modifier: Modifier = Modifier,
    onTogglePauseResume: () -> Unit = {}
) {
    AnimatedVisibility(
        visible = activeTimer != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        activeTimer?.let { timer ->
            val colors = AppTheme.colors
            val haptic = LocalHapticFeedback.current
            val config = settings.configFor(timer.activityType)
            val activityColor = timer.activityType.color(colors)
            val elapsedMs = rememberElapsedMillis(timer)
            val isPaused = timer.isPaused
            val startedAtText = remember(timer.startDateTimeMillis, settings.timeFormat) {
                TimeOfDay.fromEpochMillis(timer.startDateTimeMillis).format(settings.timeFormat)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .combinedClickable(
                        onClick = { onOpenTimer(timer.activityType) },
                        onLongClickLabel = if (isPaused) {
                            "Resume ${config.displayName} timer"
                        } else {
                            "Pause ${config.displayName} timer"
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePauseResume()
                        }
                    )
                    .testTag("home_active_timer_banner"),
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = activityColor.copy(alpha = if (isPaused) 0.45f else 0.72f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(activityColor.copy(alpha = if (isPaused) 0.10f else 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = config.icon,
                                contentDescription = config.displayName,
                                tint = if (isPaused) colors.secondaryText else activityColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isPaused) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = "Paused",
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else {
                                    PulsingLiveDot(color = activityColor, size = 7.dp)
                                }
                                Text(
                                    text = if (isPaused) {
                                        "PAUSED • ${config.displayName.uppercase()}"
                                    } else {
                                        "LIVE • ${config.displayName.uppercase()}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isPaused) colors.secondaryText else activityColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = SessionTimerUtils.formatStopwatch(elapsedMs),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.primaryText,
                                modifier = Modifier.testTag("home_active_timer_elapsed")
                            )
                            Text(
                                text = if (isPaused) {
                                    "Flow State • Paused — Long-press to resume"
                                } else {
                                    "Flow State • Started at $startedAtText"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTogglePauseResume,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_pause_resume_timer_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isPaused) {
                                    "Resume ${config.displayName} timer"
                                } else {
                                    "Pause ${config.displayName} timer"
                                },
                                tint = colors.primaryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPaused) "Resume" else "Pause",
                                color = colors.primaryText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        Button(
                            onClick = onStopTimer,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_stop_timer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Stop ${config.displayName} timer",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Embedded inside SessionManagementDialog when the user picks the "Live Timer" mode tab.
 */
@Composable
fun LiveTimerEntryPanel(
    selectedActivity: ActivityType,
    activeTimer: ActiveSessionTimer?,
    settings: AppSettings,
    onStartTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onSwitchToActivity: (ActivityType) -> Unit,
    onTogglePauseResume: () -> Unit = {}
) {
    val colors = AppTheme.colors
    val selectedConfig = settings.configFor(selectedActivity)
    val selectedColor = selectedActivity.color(colors)

    when {
        activeTimer == null -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_timer_idle_panel"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = selectedColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "READY TO TRACK",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.secondaryText
                            )
                        }
                        Text(
                            text = "00:00:00",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.primaryText
                        )
                        Text(
                            text = if (selectedActivity == ActivityType.STUDY) {
                                "Turn on the timer when you start. When you stop, you'll select your concentration level before saving."
                            } else {
                                "Turn on the timer when you start and stop when you finish. Your session saves automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = onStartTimer,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("start_live_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start ${selectedConfig.displayName} Timer",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        activeTimer.activityType == selectedActivity -> {
            val elapsedMs = rememberElapsedMillis(activeTimer)
            val isPaused = activeTimer.isPaused
            val startedAtText = remember(activeTimer.startDateTimeMillis, settings.timeFormat) {
                TimeOfDay.fromEpochMillis(activeTimer.startDateTimeMillis).format(settings.timeFormat)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_timer_running_panel"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(
                        1.5.dp,
                        selectedColor.copy(alpha = if (isPaused) 0.42f else 0.75f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isPaused) {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = "Paused",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                PulsingLiveDot(color = selectedColor, size = 9.dp)
                            }
                            Text(
                                text = if (isPaused) "FLOW STATE • PAUSED" else "FLOW STATE • IN PROGRESS",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isPaused) colors.secondaryText else selectedColor
                            )
                        }
                        Text(
                            text = SessionTimerUtils.formatStopwatch(elapsedMs),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.primaryText,
                            modifier = Modifier.testTag("dialog_live_timer_elapsed")
                        )
                        Text(
                            text = if (isPaused) {
                                "Started at $startedAtText • Paused time is excluded"
                            } else {
                                "Started at $startedAtText"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                        if (selectedActivity == ActivityType.STUDY) {
                            Text(
                                text = "Concentration level will be asked when you stop",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.deepAccent,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTogglePauseResume,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pause_resume_live_timer_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = null,
                            tint = colors.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPaused) "Resume" else "Pause",
                            color = colors.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    Button(
                        onClick = onStopTimer,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("stop_live_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Stop & Finish",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                TextButton(
                    onClick = onCancelTimer,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("discard_live_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = colors.errorText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Discard Timer",
                        color = colors.errorText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        else -> {
            val runningConfig = settings.configFor(activeTimer.activityType)
            val runningColor = activeTimer.activityType.color(colors)
            val elapsedMs = rememberElapsedMillis(activeTimer)
            val stateLabel = if (activeTimer.isPaused) "Paused" else "Running"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_timer_other_running_panel"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(1.dp, runningColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeTimer.isPaused) {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = "Paused",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                PulsingLiveDot(color = runningColor, size = 8.dp)
                            }
                            Text(
                                text = "${runningConfig.displayName} Timer $stateLabel",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = SessionTimerUtils.formatStopwatch(elapsedMs),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (activeTimer.isPaused) colors.secondaryText else runningColor
                            )
                        }
                        Text(
                            text = "Only one live timer can run at a time. Switch to ${runningConfig.displayName} to manage it, or use Manual Entry to log ${selectedConfig.displayName} right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                Button(
                    onClick = { onSwitchToActivity(activeTimer.activityType) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("switch_to_running_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open ${runningConfig.displayName} Timer",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

/**
 * Shown exclusively when stopping a running STUDY live timer so the user chooses
 * their Concentration Level (Normal / Medium / High) before recording the session.
 */
@Composable
fun StudyTimerConcentrationDialog(
    pending: PendingStudyTimerStop,
    settings: AppSettings,
    onConfirmSave: (ConcentrationLevel) -> Unit,
    onResumeTimer: () -> Unit,
    onDiscard: () -> Unit,
    isPaused: Boolean = false
) {
    val colors = AppTheme.colors
    val studyConfig = settings.configFor(ActivityType.STUDY)
    var selectedConcentration by remember(pending.startDateTimeMillis, pending.endDateTimeMillis) {
        mutableStateOf(ConcentrationLevel.NORMAL)
    }

    val startLabel = remember(pending.startDateTimeMillis, settings.timeFormat) {
        TimeOfDay.fromEpochMillis(pending.startDateTimeMillis).format(settings.timeFormat)
    }
    val endLabel = remember(pending.endDateTimeMillis, settings.timeFormat) {
        TimeOfDay.fromEpochMillis(pending.endDateTimeMillis).format(settings.timeFormat)
    }

    Dialog(
        onDismissRequest = onResumeTimer,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .testTag("study_timer_concentration_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.studyColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = studyConfig.icon,
                            contentDescription = studyConfig.displayName,
                            tint = colors.studyColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${studyConfig.displayName} Session Complete",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Select your concentration level to calculate rewards",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Recorded Time",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryText
                            )
                            Text(
                                text = "$startLabel – $endLabel",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = colors.primaryText
                            )
                        }
                        Text(
                            text = TimeCalculationEngine.formatDuration(pending.durationMinutes),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.primaryAccent
                        )
                    }
                }

                ConcentrationLevelSection(
                    selected = selectedConcentration,
                    durationMinutes = pending.durationMinutes,
                    onSelect = { selectedConcentration = it }
                )

                Button(
                    onClick = { onConfirmSave(selectedConcentration) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("confirm_study_timer_save_button")
                ) {
                    Text(
                        text = "Save Study Session",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onResumeTimer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("resume_study_timer_button")
                    ) {
                        Text(
                            text = if (isPaused) "Back to Timer" else "Keep Running",
                            color = colors.primaryText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = onDiscard,
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 48.dp)
                            .testTag("discard_study_timer_button")
                    ) {
                        Text(
                            text = "Discard",
                            color = colors.errorText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
