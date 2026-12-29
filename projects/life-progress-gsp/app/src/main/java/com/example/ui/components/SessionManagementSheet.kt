package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FilterCenterFocus
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.SessionEntity
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.ConcentrationLevel
import com.example.model.LocalDay
import com.example.model.SessionValidationResult
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private enum class SessionEntryMode {
    TIMER,
    MANUAL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionManagementDialog(
    initialActivity: ActivityType,
    initialDate: LocalDay,
    initialEditingSession: SessionEntity?,
    allSessions: List<SessionEntity>,
    settings: AppSettings,
    validateSession: (ActivityType, LocalDay, TimeOfDay, TimeOfDay, String?) -> SessionValidationResult,
    onSaveSession: (ActivityType, LocalDay, TimeOfDay, TimeOfDay, ConcentrationLevel, SessionEntity?) -> Unit,
    onDeleteSession: (String) -> Unit,
    onDismiss: () -> Unit,
    activeTimer: ActiveSessionTimer? = null,
    onStartTimer: (ActivityType) -> Unit = {},
    onStopTimer: () -> Unit = {},
    onCancelTimer: () -> Unit = {},
    onSwitchToActivity: (ActivityType) -> Unit = {},
    isReadyToday: Boolean = true,
    onConfirmReady: () -> Unit = {},
    onTogglePauseResume: () -> Unit = {}
) {
    val colors = AppTheme.colors
    val today = remember { LocalDay.today() }
    val yesterday = remember(today) { today.minusDays(1) }

    var selectedActivity by remember(initialActivity, initialEditingSession) {
        mutableStateOf(initialEditingSession?.activityEnum() ?: initialActivity)
    }
    var activeDate by remember(initialDate, initialEditingSession, activeTimer?.activityType) {
        mutableStateOf(
            when {
                initialEditingSession != null -> LocalDay.fromEpochMillis(initialEditingSession.startDateTime)
                activeTimer?.activityType == initialActivity && !TimeCalculationEngine.isDateEditable(initialDate, today) -> today
                else -> initialDate
            }
        )
    }
    var editingSession by remember(initialEditingSession) {
        mutableStateOf(
            initialEditingSession?.takeIf { TimeCalculationEngine.isSessionEditable(it, today) }
        )
    }
    val isActiveDateEditable = TimeCalculationEngine.isDateEditable(activeDate, today)
    val isTimerRunningForThis = activeTimer?.activityType == selectedActivity
    var isFormVisible by remember(initialEditingSession, initialActivity) {
        val initialEditAllowed = initialEditingSession != null &&
            TimeCalculationEngine.isSessionEditable(initialEditingSession, today)
        val initialTimerAllowed = activeTimer?.activityType == initialActivity
        mutableStateOf(initialEditAllowed || initialTimerAllowed)
    }
    var entryMode by remember(initialEditingSession, initialActivity) {
        mutableStateOf(
            when {
                initialEditingSession != null -> SessionEntryMode.MANUAL
                activeTimer?.activityType == initialActivity -> SessionEntryMode.TIMER
                initialDate == today -> SessionEntryMode.TIMER
                else -> SessionEntryMode.MANUAL
            }
        )
    }

    LaunchedEffect(isTimerRunningForThis) {
        if (isTimerRunningForThis && editingSession == null) {
            if (!TimeCalculationEngine.isDateEditable(activeDate, today)) {
                activeDate = today
            }
            isFormVisible = true
            entryMode = SessionEntryMode.TIMER
        }
    }

    LaunchedEffect(isActiveDateEditable) {
        if (!isActiveDateEditable) {
            isFormVisible = false
            editingSession = null
        }
    }

    // Default smart times: current hour - 1h to current hour, or editing session's exact start/end
    val defaultStartEnd = remember(initialEditingSession) {
        if (initialEditingSession != null) {
            TimeOfDay.fromEpochMillis(initialEditingSession.startDateTime) to
                TimeOfDay.fromEpochMillis(initialEditingSession.endDateTime)
        } else {
            val nowCal = Calendar.getInstance()
            val endHour = nowCal.get(Calendar.HOUR_OF_DAY)
            val endMin = (nowCal.get(Calendar.MINUTE) / 5) * 5
            val startHour = (endHour + 23) % 24
            TimeOfDay(startHour, endMin) to TimeOfDay(endHour, endMin)
        }
    }

    var startTime by remember(editingSession) {
        mutableStateOf(
            editingSession?.let { TimeOfDay.fromEpochMillis(it.startDateTime) }
                ?: defaultStartEnd.first
        )
    }
    var endTime by remember(editingSession) {
        mutableStateOf(
            editingSession?.let { TimeOfDay.fromEpochMillis(it.endDateTime) }
                ?: defaultStartEnd.second
        )
    }
    var selectedConcentration by remember(editingSession) {
        mutableStateOf(
            editingSession?.concentrationEnum() ?: ConcentrationLevel.NORMAL
        )
    }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var sessionPendingDelete by remember { mutableStateOf<SessionEntity?>(null) }

    val daySummary = remember(allSessions, activeDate) {
        TimeCalculationEngine.computeDailySummary(activeDate, allSessions)
    }
    val activityStat = daySummary.activityStats[selectedActivity]
    val activityConfig = settings.configFor(selectedActivity)
    val activityColor = selectedActivity.color(colors)

    val validation = remember(selectedActivity, activeDate, startTime, endTime, allSessions, editingSession) {
        validateSession(selectedActivity, activeDate, startTime, endTime, editingSession?.id)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .heightIn(max = 760.dp)
                .testTag("session_management_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(activityColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = activityConfig.icon,
                                contentDescription = activityConfig.displayName,
                                tint = activityColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = activityConfig.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.primaryText
                            )
                            Text(
                                text = "${activeDate.dayOfWeekName()}, ${activeDate.formatLong()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_session_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close_desc),
                            tint = colors.secondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Today's summary strip + Add New Session button
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total on ${activeDate.formatShort()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = TimeCalculationEngine.formatDuration(activityStat?.totalMinutes ?: 0),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = colors.primaryText
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val count = activityStat?.sessionCount ?: 0
                                Text(
                                    text = "• $count session${if (count == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        if (isActiveDateEditable) {
                            Button(
                                onClick = {
                                    editingSession = null
                                    selectedConcentration = ConcentrationLevel.NORMAL
                                    if (!isFormVisible) {
                                        entryMode = if (isTimerRunningForThis || activeDate == today) {
                                            SessionEntryMode.TIMER
                                        } else {
                                            SessionEntryMode.MANUAL
                                        }
                                    }
                                    isFormVisible = !isFormVisible
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryAccent,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("add_new_session_button")
                            ) {
                                Icon(
                                    imageVector = if (isTimerRunningForThis) Icons.Outlined.Timer else Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isFormVisible && editingSession == null -> "Hide Form"
                                        isTimerRunningForThis -> "Live Timer"
                                        else -> stringResource(R.string.add_new_session)
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.cardBackgroundAlt,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.testTag("date_locked_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Date locked for editing",
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Locked",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isActiveDateEditable) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackgroundAlt,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editable_date_window_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Sessions can only be added or modified for today (${today.formatShort()}) or yesterday (${yesterday.formatShort()}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = { activeDate = today },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("jump_to_today_from_dialog")
                            ) {
                                Text(
                                    text = "Jump to Today",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.primaryAccent
                                )
                            }
                        }
                    }
                }

                // Expandable Session Entry Form
                AnimatedVisibility(
                    visible = isFormVisible && isActiveDateEditable,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = if (editingSession == null) {
                                    "Record ${activityConfig.displayName} Session"
                                } else {
                                    "Edit Session"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )

                            // Mode Switcher (Live Timer | Manual Entry) when adding a new session
                            if (editingSession == null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val timerSelected = entryMode == SessionEntryMode.TIMER
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (timerSelected) colors.primaryAccent else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable { entryMode = SessionEntryMode.TIMER }
                                                .testTag("entry_mode_timer")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Timer,
                                                    contentDescription = "Live Timer mode",
                                                    tint = if (timerSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        colors.secondaryText
                                                    },
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Live Timer",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = if (timerSelected) FontWeight.SemiBold else FontWeight.Medium
                                                    ),
                                                    color = if (timerSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        colors.secondaryText
                                                    }
                                                )
                                            }
                                        }

                                        val manualSelected = entryMode == SessionEntryMode.MANUAL
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (manualSelected) colors.primaryAccent else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable { entryMode = SessionEntryMode.MANUAL }
                                                .testTag("entry_mode_manual")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.EditCalendar,
                                                    contentDescription = "Manual Entry mode",
                                                    tint = if (manualSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        colors.secondaryText
                                                    },
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Manual Entry",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = if (manualSelected) FontWeight.SemiBold else FontWeight.Medium
                                                    ),
                                                    color = if (manualSelected) {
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

                            if (editingSession == null && entryMode == SessionEntryMode.TIMER) {
                                LiveTimerEntryPanel(
                                    selectedActivity = selectedActivity,
                                    activeTimer = activeTimer,
                                    settings = settings,
                                    onStartTimer = { onStartTimer(selectedActivity) },
                                    onStopTimer = onStopTimer,
                                    onCancelTimer = onCancelTimer,
                                    onSwitchToActivity = onSwitchToActivity,
                                    isReadyToday = isReadyToday,
                                    onConfirmReady = onConfirmReady,
                                    onTogglePauseResume = onTogglePauseResume
                                )
                            } else {
                            // Date Picker Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.session_date),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.secondaryText
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val canStepPrev = activeDate > yesterday
                                    val canStepNext = activeDate < today
                                    IconButton(
                                        onClick = { if (canStepPrev) activeDate = activeDate.minusDays(1) },
                                        enabled = canStepPrev,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("session_date_prev_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.previous_day_desc),
                                            tint = if (canStepPrev) colors.primaryText else colors.secondaryText.copy(alpha = 0.35f)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showDatePicker = true }
                                            .testTag("session_date_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = null,
                                                tint = colors.deepAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = when (activeDate) {
                                                    today -> "Today (${activeDate.formatShort()})"
                                                    yesterday -> "Yesterday (${activeDate.formatShort()})"
                                                    else -> activeDate.formatLong()
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.primaryText
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { if (canStepNext) activeDate = activeDate.plusDays(1) },
                                        enabled = canStepNext,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("session_date_next_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.next_day_desc),
                                            tint = if (canStepNext) colors.primaryText else colors.secondaryText.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }

                            // Start Time manual + picker
                            TimeInputSection(
                                label = stringResource(R.string.start_time),
                                time = startTime,
                                timeFormat = settings.timeFormat,
                                testTagPrefix = "start_time",
                                onTimeChange = { startTime = it },
                                onOpenPicker = { showStartPicker = true }
                            )

                            // End Time manual + picker
                            TimeInputSection(
                                label = stringResource(R.string.end_time),
                                time = endTime,
                                timeFormat = settings.timeFormat,
                                testTagPrefix = "end_time",
                                onTimeChange = { endTime = it },
                                onOpenPicker = { showEndPicker = true }
                            )

                            // Live Calculated Duration card
                            val durationInfo = when (validation) {
                                is SessionValidationResult.Valid -> validation.durationMinutes to validation.crossesMidnight
                                is SessionValidationResult.Invalid -> {
                                    val (sMs, eMs, cross) = TimeCalculationEngine.resolveSessionTimestamps(activeDate, startTime, endTime)
                                    TimeCalculationEngine.calculateDurationMinutes(sMs, eMs) to cross
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.cardBackgroundAlt)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.calculated_duration),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.secondaryText
                                    )
                                    if (durationInfo.second && durationInfo.first > 0) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.NightsStay,
                                                contentDescription = null,
                                                tint = colors.deepAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.crosses_midnight_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.deepAccent
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (durationInfo.first > 0) {
                                        TimeCalculationEngine.formatDuration(durationInfo.first)
                                    } else {
                                        "0m"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.primaryText,
                                    modifier = Modifier.testTag("calculated_duration_text")
                                )
                            }

                            // Validation Error or Overlap Warning
                            when (validation) {
                                is SessionValidationResult.Invalid -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.errorContainer)
                                            .padding(12.dp)
                                            .testTag("validation_error_banner"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = colors.errorText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = validation.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.errorText
                                        )
                                    }
                                }

                                is SessionValidationResult.Valid -> {
                                    if (validation.overlappingSessions.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.warningContainer)
                                                .padding(12.dp)
                                                .testTag("overlap_warning_banner")
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Outlined.WarningAmber,
                                                    contentDescription = null,
                                                    tint = colors.warningText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.overlap_warning_title),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colors.warningText
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val firstConflict = validation.overlappingSessions.first()
                                            val conflictName = settings.configFor(firstConflict.activityEnum()).displayName
                                            val conflictRange = TimeCalculationEngine.formatSessionTimeRange(
                                                firstConflict,
                                                settings.timeFormat
                                            )
                                            val extra = validation.overlappingSessions.size - 1
                                            val extraText = if (extra > 0) " (+$extra more)" else ""
                                            Text(
                                                text = "Overlaps with $conflictName ($conflictRange)$extraText. Overlapping minutes are never double-counted.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.warningText
                                            )
                                        }
                                    }
                                }
                            }

                            // CONCENTRATION LEVEL section (Study sessions only — placed immediately above Save Session)
                            if (selectedActivity == ActivityType.STUDY) {
                                ConcentrationLevelSection(
                                    selected = selectedConcentration,
                                    durationMinutes = durationInfo.first,
                                    onSelect = { selectedConcentration = it }
                                )
                            }

                            // Form action buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editingSession = null
                                        selectedConcentration = ConcentrationLevel.NORMAL
                                        isFormVisible = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.cancel),
                                        color = colors.primaryText
                                    )
                                }

                                val isValid = validation is SessionValidationResult.Valid
                                val hasOverlap = (validation as? SessionValidationResult.Valid)
                                    ?.overlappingSessions?.isNotEmpty() == true

                                Button(
                                    onClick = {
                                        if (isValid) {
                                            onSaveSession(
                                                selectedActivity,
                                                activeDate,
                                                startTime,
                                                endTime,
                                                selectedConcentration,
                                                editingSession
                                            )
                                            editingSession = null
                                            selectedConcentration = ConcentrationLevel.NORMAL
                                            isFormVisible = false
                                        }
                                    },
                                    enabled = isValid,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryAccent,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .heightIn(min = 48.dp)
                                        .testTag("save_session_button")
                                ) {
                                    Text(
                                        text = when {
                                            editingSession != null -> stringResource(R.string.update_session)
                                            hasOverlap -> stringResource(R.string.save_anyway)
                                            else -> stringResource(R.string.save_session)
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Chronological session list for this day & activity
                Text(
                    text = "${stringResource(R.string.recorded_sessions_heading)} (${activeDate.formatShort()})",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.secondaryText
                )

                Spacer(modifier = Modifier.height(10.dp))

                val sessionsForActivity = activityStat?.sessions.orEmpty()
                if (sessionsForActivity.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.no_sessions_for_day),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sessionsForActivity.forEachIndexed { index, session ->
                            val startDay = LocalDay.fromEpochMillis(session.startDateTime)
                            val carriedOver = startDay < activeDate
                            val crossesMidnight = TimeCalculationEngine.sessionCrossesMidnight(session)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("session_row_${session.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Session ${index + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.secondaryText
                                            )
                                            if (carriedOver) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "• Started ${startDay.formatShort()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.deepAccent
                                                )
                                            } else if (crossesMidnight) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "• +1 day",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.deepAccent
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = TimeCalculationEngine.formatSessionTimeRange(
                                                session,
                                                settings.timeFormat
                                            ),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = colors.primaryText
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Duration: ${TimeCalculationEngine.formatDuration(session.durationMinutes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText
                                            )
                                            if (session.activityEnum() == ActivityType.STUDY) {
                                                val conc = session.concentrationEnum()
                                                val est = DisciplineEconomyEngine.studySessionEarnings(session.durationMinutes, conc)
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = when (conc) {
                                                        ConcentrationLevel.HIGH -> colors.primaryAccent
                                                        ConcentrationLevel.MEDIUM -> colors.studyColor.copy(alpha = 0.22f)
                                                        ConcentrationLevel.NORMAL -> colors.cardBackgroundAlt
                                                    }
                                                ) {
                                                    Text(
                                                        text = "${conc.label} ${String.format(Locale.US, "%.2fx", conc.multiplier)} • +${DisciplineEconomyEngine.formatMoney(est)} M",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                        color = if (conc == ConcentrationLevel.HIGH) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            colors.primaryText
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val canModify = TimeCalculationEngine.isSessionEditable(session, today)
                                    if (canModify) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    editingSession = session
                                                    activeDate = LocalDay.fromEpochMillis(session.startDateTime)
                                                    startTime = TimeOfDay.fromEpochMillis(session.startDateTime)
                                                    endTime = TimeOfDay.fromEpochMillis(session.endDateTime)
                                                    selectedConcentration = session.concentrationEnum()
                                                    entryMode = SessionEntryMode.MANUAL
                                                    isFormVisible = true
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("edit_session_${session.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = stringResource(R.string.edit_action_desc),
                                                    tint = colors.primaryText,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { sessionPendingDelete = session },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("delete_session_${session.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = stringResource(R.string.delete_action_desc),
                                                    tint = colors.errorText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("locked_session_${session.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Lock,
                                                contentDescription = "Locked session",
                                                tint = colors.secondaryText.copy(alpha = 0.65f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Start TimePicker Dialog
    if (showStartPicker) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.start_time),
            initialTime = startTime,
            is24Hour = settings.timeFormat == TimeFormatPreference.HOUR_24,
            onConfirm = { picked ->
                startTime = picked
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false }
        )
    }

    // End TimePicker Dialog
    if (showEndPicker) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.end_time),
            initialTime = endTime,
            is24Hour = settings.timeFormat == TimeFormatPreference.HOUR_24,
            onConfirm = { picked ->
                endTime = picked
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false }
        )
    }

    // Date Picker Dialog (constrained to yesterday..today for adding/modifying sessions)
    if (showDatePicker) {
        LocalDayDatePickerDialog(
            initialDay = activeDate,
            minDay = yesterday,
            maxDay = today,
            onConfirm = { pickedDay ->
                activeDate = pickedDay
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    // Delete Confirmation Dialog
    sessionPendingDelete?.let { toDelete ->
        DeleteSessionConfirmDialog(
            session = toDelete,
            settings = settings,
            onConfirm = {
                onDeleteSession(toDelete.id)
                sessionPendingDelete = null
            },
            onDismiss = { sessionPendingDelete = null }
        )
    }
}

@Composable
private fun TimeInputSection(
    label: String,
    time: TimeOfDay,
    timeFormat: TimeFormatPreference,
    testTagPrefix: String,
    onTimeChange: (TimeOfDay) -> Unit,
    onOpenPicker: () -> Unit
) {
    val colors = AppTheme.colors
    val is24Hour = timeFormat == TimeFormatPreference.HOUR_24

    val displayHour = remember(time.hour, is24Hour) {
        if (is24Hour) {
            String.format(Locale.US, "%02d", time.hour)
        } else {
            val h12 = when {
                time.hour == 0 -> 12
                time.hour > 12 -> time.hour - 12
                else -> time.hour
            }
            String.format(Locale.US, "%02d", h12)
        }
    }
    val displayMinute = remember(time.minute) { String.format(Locale.US, "%02d", time.minute) }
    val isPm = time.hour >= 12

    var hourText by remember { mutableStateOf(displayHour) }
    var minuteText by remember { mutableStateOf(displayMinute) }

    LaunchedEffect(displayHour) {
        if (hourText.toIntOrNull() != displayHour.toIntOrNull()) {
            hourText = displayHour
        }
    }
    LaunchedEffect(displayMinute) {
        if (minuteText.toIntOrNull() != displayMinute.toIntOrNull()) {
            minuteText = displayMinute
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryText
            )
            Text(
                text = time.format(timeFormat),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = colors.primaryText
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = hourText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(2)
                    hourText = digits
                    val parsed = digits.toIntOrNull() ?: return@OutlinedTextField
                    if (is24Hour) {
                        if (parsed in 0..23) onTimeChange(time.copy(hour = parsed))
                    } else {
                        if (parsed in 1..12) {
                            val h24 = when {
                                !isPm && parsed == 12 -> 0
                                !isPm -> parsed
                                isPm && parsed == 12 -> 12
                                else -> parsed + 12
                            }
                            onTimeChange(time.copy(hour = h24))
                        }
                    }
                },
                label = { Text("Hr") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_hour_input")
            )

            Text(
                text = ":",
                style = MaterialTheme.typography.titleLarge,
                color = colors.secondaryText
            )

            OutlinedTextField(
                value = minuteText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(2)
                    minuteText = digits
                    val parsed = digits.toIntOrNull() ?: return@OutlinedTextField
                    if (parsed in 0..59) {
                        onTimeChange(time.copy(minute = parsed))
                    }
                },
                label = { Text("Min") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_minute_input")
            )

            if (!is24Hour) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(false to "AM", true to "PM").forEach { (pmFlag, text) ->
                            val selected = isPm == pmFlag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background)
                                    .clickable {
                                        if (isPm != pmFlag) {
                                            val newHour = if (pmFlag) {
                                                (time.hour % 12) + 12
                                            } else {
                                                time.hour % 12
                                            }
                                            onTimeChange(time.copy(hour = newHour))
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 12.dp)
                                    .testTag("${testTagPrefix}_${text.lowercase(Locale.US)}_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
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

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenPicker)
                    .testTag("${testTagPrefix}_picker_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = "Open $label clock picker",
                        tint = colors.primaryText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialTimePickerDialog(
    title: String,
    initialTime: TimeOfDay,
    is24Hour: Boolean,
    onConfirm: (TimeOfDay) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = is24Hour
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(TimeOfDay(state.hour, state.minute)) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalDayDatePickerDialog(
    initialDay: LocalDay,
    onConfirm: (LocalDay) -> Unit,
    onDismiss: () -> Unit,
    minDay: LocalDay? = null,
    maxDay: LocalDay? = null
) {
    val clampedInitial = remember(initialDay, minDay, maxDay) {
        var d = initialDay
        if (minDay != null && d < minDay) d = minDay
        if (maxDay != null && d > maxDay) d = maxDay
        d
    }
    val initialUtcMillis = remember(clampedInitial) {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(clampedInitial.year, clampedInitial.month - 1, clampedInitial.day, 12, 0, 0)
        utc.timeInMillis
    }
    val datePickerState = if (minDay == null && maxDay == null) {
        rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
    } else {
        rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                    utc.timeInMillis = utcTimeMillis
                    val day = LocalDay(
                        year = utc.get(Calendar.YEAR),
                        month = utc.get(Calendar.MONTH) + 1,
                        day = utc.get(Calendar.DAY_OF_MONTH)
                    )
                    val afterMin = minDay == null || day >= minDay
                    val beforeMax = maxDay == null || day <= maxDay
                    return afterMin && beforeMax
                }

                override fun isSelectableYear(year: Int): Boolean {
                    val afterMin = minDay == null || year >= minDay.year
                    val beforeMax = maxDay == null || year <= maxDay.year
                    return afterMin && beforeMax
                }
            }
        )
    }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = datePickerState.selectedDateMillis
                    if (selected != null) {
                        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                        utc.timeInMillis = selected
                        val picked = LocalDay(
                            year = utc.get(Calendar.YEAR),
                            month = utc.get(Calendar.MONTH) + 1,
                            day = utc.get(Calendar.DAY_OF_MONTH)
                        )
                        val afterMin = minDay == null || picked >= minDay
                        val beforeMax = maxDay == null || picked <= maxDay
                        if (afterMin && beforeMax) {
                            onConfirm(picked)
                        } else {
                            onDismiss()
                        }
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
internal fun ConcentrationLevelSection(
    selected: ConcentrationLevel,
    durationMinutes: Int,
    onSelect: (ConcentrationLevel) -> Unit
) {
    val colors = AppTheme.colors
    val estimatedEarnings = remember(durationMinutes, selected) {
        DisciplineEconomyEngine.studySessionEarnings(durationMinutes, selected)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("concentration_level_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CONCENTRATION LEVEL",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText
            )
            Text(
                text = "Selected: ${selected.label}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = when (selected) {
                    ConcentrationLevel.HIGH -> colors.primaryAccent
                    ConcentrationLevel.MEDIUM -> colors.studyColor
                    ConcentrationLevel.NORMAL -> colors.secondaryText
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConcentrationLevel.entries.forEach { level ->
                val isSelected = selected == level
                val icon = when (level) {
                    ConcentrationLevel.NORMAL -> Icons.Outlined.CenterFocusWeak
                    ConcentrationLevel.MEDIUM -> Icons.Outlined.FilterCenterFocus
                    ConcentrationLevel.HIGH -> Icons.Outlined.Psychology
                }
                val accentColor = when (level) {
                    ConcentrationLevel.NORMAL -> colors.secondaryText
                    ConcentrationLevel.MEDIUM -> colors.studyColor
                    ConcentrationLevel.HIGH -> colors.primaryAccent
                }
                val containerColor = when {
                    isSelected && level == ConcentrationLevel.HIGH -> colors.primaryAccent
                    isSelected && level == ConcentrationLevel.MEDIUM -> colors.studyColor.copy(alpha = 0.22f)
                    isSelected && level == ConcentrationLevel.NORMAL -> colors.cardBackgroundAlt
                    else -> MaterialTheme.colorScheme.background
                }
                val contentColor = when {
                    isSelected && level == ConcentrationLevel.HIGH -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> colors.primaryText
                }
                val secondaryContentColor = when {
                    isSelected && level == ConcentrationLevel.HIGH -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                    else -> colors.secondaryText
                }
                val borderColor = if (isSelected) accentColor else colors.border

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 96.dp)
                        .then(
                            if (isSelected) {
                                Modifier.shadow(
                                    elevation = 8.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = accentColor,
                                    spotColor = accentColor
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(level) }
                        .testTag("concentration_card_${level.storageKey}"),
                    shape = RoundedCornerShape(14.dp),
                    color = containerColor,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = level.label,
                            tint = if (isSelected && level == ConcentrationLevel.HIGH) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                accentColor
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = level.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = contentColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", level.multiplier),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isSelected && level == ConcentrationLevel.HIGH) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else if (level == ConcentrationLevel.NORMAL) {
                                colors.primaryText
                            } else {
                                accentColor
                            }
                        )
                        Text(
                            text = level.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryContentColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Live Estimated Earnings preview banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.primaryAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("estimated_earnings_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Estimated Earnings",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText
                    )
                    Text(
                        text = "Rate: 0.20/hr × ${String.format(Locale.US, "%.2fx", selected.multiplier)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
                Text(
                    text = "+${DisciplineEconomyEngine.formatMoney(estimatedEarnings)} Money",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.studyColor,
                    modifier = Modifier.testTag("estimated_earnings_value")
                )
            }
        }
    }
}

@Composable
fun DeleteSessionConfirmDialog(
    session: SessionEntity,
    settings: AppSettings,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val actName = settings.configFor(session.activityEnum()).displayName
    val range = TimeCalculationEngine.formatSessionTimeRange(session, settings.timeFormat)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_session_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.delete_session_message))
                HorizontalDivider(color = colors.border)
                Text(
                    text = "$actName • $range (${TimeCalculationEngine.formatDuration(session.durationMinutes)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primaryText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorText,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_session_button")
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
