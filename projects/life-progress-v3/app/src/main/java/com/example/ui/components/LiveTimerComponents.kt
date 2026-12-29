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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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
 * Computes live elapsed active milliseconds strictly from persisted timestamps.
 * - When [activeTimer] is RUNNING, re-evaluates every second via wall clock.
 * - When [activeTimer] is PAUSED, freezes immediately with zero background ticking.
 */
@Composable
fun rememberActiveElapsedMillis(activeTimer: ActiveSessionTimer): Long {
    var elapsed by remember(
        activeTimer.sessionId,
        activeTimer.status,
        activeTimer.activeSegmentStartMillis,
        activeTimer.accumulatedActiveMillis
    ) {
        mutableLongStateOf(activeTimer.elapsedActiveMillis(System.currentTimeMillis()))
    }
    LaunchedEffect(
        activeTimer.sessionId,
        activeTimer.status,
        activeTimer.activeSegmentStartMillis,
        activeTimer.accumulatedActiveMillis
    ) {
        if (!activeTimer.isRunning) {
            elapsed = activeTimer.accumulatedActiveMillis.coerceAtLeast(0L)
            return@LaunchedEffect
        }
        while (true) {
            elapsed = activeTimer.elapsedActiveMillis(System.currentTimeMillis())
            delay(1000L)
        }
    }
    return elapsed
}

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
 * Minimal "Flow State" label.
 * - Gently breathes in opacity when [isRunning] is true.
 * - Immediately stops animating and stays static when [isRunning] is false (PAUSED).
 */
@Composable
fun FlowStateLabel(
    isRunning: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    if (isRunning) {
        val transition = rememberInfiniteTransition(label = "flow_state_breathe")
        val alpha by transition.animateFloat(
            initialValue = 0.42f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flow_state_alpha"
        )
        Text(
            text = stringResource(R.string.flow_state_label),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = activeColor,
            modifier = modifier
                .alpha(alpha)
                .testTag("flow_state_label_running")
        )
    } else {
        Text(
            text = stringResource(R.string.flow_state_label),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.secondaryText,
            modifier = modifier.testTag("flow_state_label_paused")
        )
    }
}

/**
 * Compact pill displayed in the persistent top utility bar whenever a live timer is active.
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
    val elapsedMs = rememberActiveElapsedMillis(activeTimer)

    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("top_active_timer_pill"),
        shape = RoundedCornerShape(999.dp),
        color = if (activeTimer.isRunning) activityColor.copy(alpha = 0.16f) else colors.cardBackgroundAlt,
        border = BorderStroke(
            1.dp,
            if (activeTimer.isRunning) activityColor.copy(alpha = 0.65f) else colors.border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (activeTimer.isRunning) {
                PulsingLiveDot(color = activityColor, size = 7.dp)
            } else {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = "Paused",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(13.dp)
                )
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
                color = if (activeTimer.isRunning) activityColor else colors.secondaryText
            )
        }
    }
}

/**
 * Prominent live session banner on Home Screen allowing instant monitoring,
 * Pause/Resume toggle (synchronized with the notification), and Stop & Finish.
 */
@Composable
fun HomeActiveTimerBanner(
    activeTimer: ActiveSessionTimer?,
    settings: AppSettings,
    onOpenTimer: (ActivityType) -> Unit,
    onStopTimer: () -> Unit,
    modifier: Modifier = Modifier,
    onTogglePauseResume: () -> Unit = {},
    openPausedSessionsCount: Int = 0
) {
    AnimatedVisibility(
        visible = activeTimer != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        activeTimer?.let { timer ->
            val colors = AppTheme.colors
            val config = settings.configFor(timer.activityType)
            val activityColor = timer.activityType.color(colors)
            val elapsedMs = rememberActiveElapsedMillis(timer)
            val startedAtText = remember(timer.sessionStartMillis, settings.timeFormat) {
                TimeOfDay.fromEpochMillis(timer.sessionStartMillis).format(settings.timeFormat)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onOpenTimer(timer.activityType) }
                    .testTag("home_active_timer_banner"),
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (timer.isRunning) activityColor.copy(alpha = 0.72f) else colors.border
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(activityColor.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = config.icon,
                                    contentDescription = config.displayName,
                                    tint = activityColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (timer.isRunning) {
                                        PulsingLiveDot(color = activityColor, size = 7.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Pause,
                                            contentDescription = "Paused",
                                            tint = colors.secondaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = if (timer.isRunning) {
                                            config.displayName.uppercase()
                                        } else {
                                            "${config.displayName.uppercase()} • PAUSED"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (timer.isRunning) activityColor else colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FlowStateLabel(
                                    isRunning = timer.isRunning,
                                    activeColor = colors.primaryAccent
                                )
                                Text(
                                    text = SessionTimerUtils.formatStopwatch(elapsedMs),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.primaryText,
                                    modifier = Modifier.testTag("home_active_timer_elapsed")
                                )
                                val extraPaused = if (timer.isRunning) openPausedSessionsCount else (openPausedSessionsCount - 1).coerceAtLeast(0)
                                val sub = buildString {
                                    append("Started at $startedAtText")
                                    if (extraPaused > 0) {
                                        append(" • $extraPaused paused session${if (extraPaused == 1) "" else "s"} saved")
                                    }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onTogglePauseResume,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (timer.isRunning) colors.border else colors.primaryAccent.copy(alpha = 0.7f)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_pause_resume_timer_button")
                            ) {
                                Icon(
                                    imageVector = if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (timer.isRunning) "Pause timer" else "Resume timer",
                                    tint = if (timer.isRunning) colors.primaryText else colors.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (timer.isRunning) {
                                        stringResource(R.string.timer_action_pause)
                                    } else {
                                        stringResource(R.string.timer_action_resume)
                                    },
                                    color = if (timer.isRunning) colors.primaryText else colors.primaryAccent,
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
                                    .heightIn(min = 48.dp)
                                    .testTag("home_stop_timer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = "Stop ${config.displayName} timer",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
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
}

/**
 * Confirmation dialog displayed when the user long-presses an ActivityCard.
 * Enforces:
 * - Never starts the timer solely on long press.
 * - First activation of each calendar day requires tapping "Ready" (persisted per day).
 * - Timer starts only after explicit "Start" confirmation.
 */
@Composable
fun StartLiveTimerConfirmDialog(
    activityType: ActivityType,
    settings: AppSettings,
    activeTimer: ActiveSessionTimer?,
    isReadyToday: Boolean,
    onConfirmReady: () -> Unit,
    onConfirmStart: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val config = settings.configFor(activityType)
    val activityColor = activityType.color(colors)
    var startClicked by remember(activityType) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 440.dp)
                .testTag("start_live_timer_confirm_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, activityColor.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(activityColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = config.icon,
                        contentDescription = config.displayName,
                        tint = activityColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isReadyToday) {
                            "Start ${config.displayName} Timer?"
                        } else {
                            "Daily Flow Check-In"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isReadyToday) {
                            "Creates a new live session for ${config.displayName} with a persistent Flow State notification."
                        } else {
                            "Tap Ready once today to unlock live timer sessions. It resets automatically at midnight."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }

                if (activeTimer != null) {
                    val existingName = settings.configFor(activeTimer.activityType).displayName
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.cardBackgroundAlt,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (activeTimer.isRunning) {
                                "Your running $existingName session will be saved and stopped. This starts a brand-new ${config.displayName} session."
                            } else {
                                "This starts a brand-new ${config.displayName} session."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (!isReadyToday) {
                    Button(
                        onClick = onConfirmReady,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("confirm_daily_ready_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.timer_action_ready),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            if (!startClicked) {
                                startClicked = true
                                onConfirmStart()
                            }
                        },
                        enabled = !startClicked,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("confirm_start_live_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.timer_action_start),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cancel_start_live_timer_dialog_button")
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.secondaryText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/**
 * Context-aware confirmation dialog displayed when long-pressing the currently RUNNING ActivityCard.
 * Matches Requirement 1.2 exactly:
 * - Title: "Stop <Activity>?"
 * - Description: "Your current <Activity> session will be saved to your daily records."
 * - Actions: "Cancel" and "Stop & Save"
 */
@Composable
fun StopLiveTimerConfirmDialog(
    activityType: ActivityType,
    settings: AppSettings,
    onConfirmStopAndSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val config = settings.configFor(activityType)
    val activityColor = activityType.color(colors)
    var stopClicked by remember(activityType) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 440.dp)
                .testTag("stop_live_timer_confirm_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, activityColor.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(activityColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.timer_action_stop_and_save),
                        tint = activityColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stop_timer_dialog_title, config.displayName),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.stop_timer_dialog_message, config.displayName),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        if (!stopClicked) {
                            stopClicked = true
                            onConfirmStopAndSave()
                        }
                    },
                    enabled = !stopClicked,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("confirm_stop_live_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.timer_action_stop_and_save),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cancel_stop_live_timer_dialog_button")
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.secondaryText,
                        style = MaterialTheme.typography.labelLarge
                    )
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
    isReadyToday: Boolean = true,
    onConfirmReady: () -> Unit = {},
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
                                text = if (isReadyToday) "READY TO TRACK" else "DAILY CHECK-IN",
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
                            text = when {
                                !isReadyToday -> "Tap Ready once for today to unlock live timer sessions."
                                selectedActivity == ActivityType.STUDY ->
                                    "Start when you begin. Pause/Resume from the Flow State notification, and pick your concentration level when finishing."
                                else ->
                                    "Start when you begin and control Pause/Resume right from the Flow State notification."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (!isReadyToday) {
                    Button(
                        onClick = onConfirmReady,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("panel_ready_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.timer_action_ready),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                } else {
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
        }

        activeTimer.activityType == selectedActivity -> {
            val elapsedMs = rememberActiveElapsedMillis(activeTimer)
            val startedAtText = remember(activeTimer.sessionStartMillis, settings.timeFormat) {
                TimeOfDay.fromEpochMillis(activeTimer.sessionStartMillis).format(settings.timeFormat)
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
                        if (activeTimer.isRunning) selectedColor.copy(alpha = 0.75f) else colors.border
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
                            if (activeTimer.isRunning) {
                                PulsingLiveDot(color = selectedColor, size = 9.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = "Paused",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            FlowStateLabel(
                                isRunning = activeTimer.isRunning,
                                activeColor = selectedColor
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
                            text = if (activeTimer.isRunning) {
                                "Started at $startedAtText"
                            } else {
                                "Paused • Started at $startedAtText"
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

                // Primary Pause / Resume toggle synchronized with the persistent notification
                OutlinedButton(
                    onClick = onTogglePauseResume,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (activeTimer.isRunning) colors.border else colors.primaryAccent.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dialog_pause_resume_timer_button")
                ) {
                    Icon(
                        imageVector = if (activeTimer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = if (activeTimer.isRunning) colors.primaryText else colors.primaryAccent,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeTimer.isRunning) {
                            stringResource(R.string.timer_action_pause)
                        } else {
                            stringResource(R.string.timer_action_resume)
                        },
                        color = if (activeTimer.isRunning) colors.primaryText else colors.primaryAccent,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancelTimer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("discard_live_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colors.errorText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Discard",
                            color = colors.errorText,
                            style = MaterialTheme.typography.labelLarge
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
                            .weight(1.5f)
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
            }
        }

        else -> {
            val runningConfig = settings.configFor(activeTimer.activityType)
            val runningColor = activeTimer.activityType.color(colors)
            val elapsedMs = rememberActiveElapsedMillis(activeTimer)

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
                            if (activeTimer.isRunning) {
                                PulsingLiveDot(color = runningColor, size = 8.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = "Paused",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "${runningConfig.displayName} ${if (activeTimer.isRunning) "Running" else "Paused"}",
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
                                color = if (activeTimer.isRunning) runningColor else colors.secondaryText
                            )
                        }
                        Text(
                            text = if (activeTimer.isRunning) {
                                "Starting a new ${selectedConfig.displayName} session will safely pause and preserve your ${runningConfig.displayName} session."
                            } else {
                                "Your paused ${runningConfig.displayName} session remains saved. Starting ${selectedConfig.displayName} creates a separate new session."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                if (!isReadyToday) {
                    Button(
                        onClick = onConfirmReady,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("panel_ready_other_button")
                    ) {
                        Text(
                            text = stringResource(R.string.timer_action_ready),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                } else {
                    Button(
                        onClick = onStartTimer,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_new_other_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start New ${selectedConfig.displayName} Session",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onSwitchToActivity(activeTimer.activityType) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("switch_to_running_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open ${runningConfig.displayName} Session",
                        color = colors.primaryText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

/**
 * Shown exclusively when stopping a STUDY live timer so the user chooses
 * their Concentration Level (Normal / Medium / High) before recording the session.
 */
@Composable
fun StudyTimerConcentrationDialog(
    pending: PendingStudyTimerStop,
    settings: AppSettings,
    onConfirmSave: (ConcentrationLevel) -> Unit,
    onResumeTimer: () -> Unit,
    onDiscard: () -> Unit
) {
    val colors = AppTheme.colors
    val studyConfig = settings.configFor(ActivityType.STUDY)
    var selectedConcentration by remember(pending.sessionId, pending.endDateTimeMillis) {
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
                            text = "Keep Session",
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
