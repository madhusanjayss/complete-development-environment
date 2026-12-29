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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SessionEntity
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.ConcentrationLevel
import com.example.model.HistoryRangeFilter
import com.example.model.LocalDay
import com.example.ui.components.DeleteSessionConfirmDialog
import com.example.ui.components.LocalDayDatePickerDialog
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.HistoryFilterState
import com.example.viewmodel.HistoryUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    filterState: HistoryFilterState,
    uiState: HistoryUiState,
    settings: AppSettings,
    onActivityFilterChange: (ActivityType?) -> Unit,
    onRangeFilterChange: (HistoryRangeFilter) -> Unit,
    onAnchorDayChange: (LocalDay) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onEditSession: (SessionEntity) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var showDatePicker by remember { mutableStateOf(false) }
    var sessionPendingDelete by remember { mutableStateOf<SessionEntity?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen")
    ) {
        val isMedium = maxWidth >= 560.dp
        val hPad = if (isMedium) 28.dp else 18.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.history_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Chronological archive of all recorded sessions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }

                        // Filtered total pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.primaryAccent,
                            modifier = Modifier.testTag("history_filtered_total")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = stringResource(R.string.filtered_total),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = TimeCalculationEngine.formatDuration(uiState.totalFilteredMinutes),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Search Bar
                    OutlinedTextField(
                        value = filterState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.search_sessions_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.secondaryText
                            )
                        },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        tint = colors.secondaryText
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )

                    // Filter Card: Activity + Timeframe + Date Selector
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Activity Filter Chips
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterPill(
                                    label = stringResource(R.string.filter_all),
                                    selected = filterState.activityFilter == null,
                                    onClick = { onActivityFilterChange(null) },
                                    testTag = "history_activity_all"
                                )
                                ActivityType.entries.forEach { type ->
                                    FilterPill(
                                        label = settings.configFor(type).displayName,
                                        selected = filterState.activityFilter == type,
                                        onClick = { onActivityFilterChange(type) },
                                        testTag = "history_activity_${type.storageKey.lowercase(Locale.US)}"
                                    )
                                }
                            }

                            // Period Filter + Date Anchor
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    HistoryRangeFilter.entries.forEach { range ->
                                        FilterPill(
                                            label = range.label,
                                            selected = filterState.rangeFilter == range,
                                            onClick = { onRangeFilterChange(range) },
                                            testTag = "history_range_${range.name.lowercase(Locale.US)}"
                                        )
                                    }
                                }

                                if (filterState.rangeFilter != HistoryRangeFilter.ALL) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showDatePicker = true }
                                            .testTag("history_date_picker")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = "Choose filter date",
                                                tint = colors.deepAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = when (filterState.rangeFilter) {
                                                    HistoryRangeFilter.DAY -> filterState.anchorDay.formatShort()
                                                    HistoryRangeFilter.WEEK -> "Wk of ${filterState.anchorDay.startOfWeek(settings.weekStartDay).formatShort()}"
                                                    HistoryRangeFilter.MONTH -> filterState.anchorDay.formatMonthYear()
                                                    HistoryRangeFilter.YEAR -> "${filterState.anchorDay.year}"
                                                    HistoryRangeFilter.ALL -> ""
                                                },
                                                style = MaterialTheme.typography.labelMedium,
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

            if (uiState.groups.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_history_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.empty_history_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.groups,
                    key = { it.day.isoString }
                ) { group ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Date Group Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.day.formatUpperHeader(),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.secondaryText
                            )
                            Text(
                                text = TimeCalculationEngine.formatDuration(group.totalMinutes),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.primaryText
                            )
                        }

                        // Sessions in date group
                        group.sessions.forEach { session ->
                            HistorySessionCard(
                                session = session,
                                settings = settings,
                                onEdit = { onEditSession(session) },
                                onDelete = { sessionPendingDelete = session }
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        LocalDayDatePickerDialog(
            initialDay = filterState.anchorDay,
            onConfirm = { picked ->
                onAnchorDayChange(picked)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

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
private fun HistorySessionCard(
    session: SessionEntity,
    settings: AppSettings,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AppTheme.colors
    val act = session.activityEnum()
    val config = settings.configFor(act)
    val actColor = act.color(colors)
    val crossesMidnight = TimeCalculationEngine.sessionCrossesMidnight(session)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_session_${session.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(actColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = config.icon,
                        contentDescription = config.displayName,
                        tint = actColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = config.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        if (crossesMidnight) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Outlined.NightsStay,
                                contentDescription = "Crosses midnight",
                                tint = colors.deepAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = TimeCalculationEngine.formatSessionTimeRange(session, settings.timeFormat),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.secondaryText
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Duration: ${TimeCalculationEngine.formatDuration(session.durationMinutes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryText
                        )
                        if (act == ActivityType.STUDY) {
                            val conc = session.concentrationEnum()
                            val (chipBg, chipFg) = when (conc) {
                                ConcentrationLevel.HIGH -> colors.primaryAccent to MaterialTheme.colorScheme.onPrimaryContainer
                                ConcentrationLevel.MEDIUM -> colors.secondaryAccent.copy(alpha = 0.22f) to colors.deepAccent
                                ConcentrationLevel.NORMAL -> colors.cardBackgroundAlt to colors.secondaryText
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = chipBg
                            ) {
                                Text(
                                    text = "${conc.label} ${String.format(Locale.US, "%.2fx", conc.multiplier)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = chipFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            val canModify = TimeCalculationEngine.isSessionEditable(session)
            if (canModify) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_edit_${session.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.edit_action_desc),
                            tint = colors.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_delete_${session.id}")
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.testTag("history_locked_${session.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Locked session",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.secondaryText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
