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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.CalendarToday
import com.example.R
import com.example.model.ActivityCategory
import com.example.model.ActivityConfig
import com.example.model.ActivityIconKey
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.BackupFrequency
import com.example.model.BackupOperationState
import com.example.model.CloudBackupSettings
import com.example.model.DriveStorageLocation
import com.example.model.EconomyConfig
import com.example.model.GoogleAccountInfo
import com.example.model.LocalDay
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.UserProfile
import com.example.model.WeekStartDay
import com.example.ui.components.AutoBackupScheduleDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.GoogleDriveBackupSettingsCard
import com.example.ui.components.LocalDayDatePickerDialog
import com.example.ui.components.ProfileSettingsCard
import com.example.ui.theme.AppTheme
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    userProfile: UserProfile,
    googleAccount: GoogleAccountInfo,
    cloudBackupSettings: CloudBackupSettings,
    discoveredBackupCount: Int,
    backupOperationState: BackupOperationState,
    totalSessionCount: Int,
    onUpdateProfile: (name: String, aim: String) -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onViewBackupHistory: () -> Unit,
    onUpdateAutoBackupSchedule: (Boolean, BackupFrequency, Int, Int, Int, Int, Boolean) -> Unit,
    onToggleBackupEncryption: (Boolean) -> Unit,
    onConfigurePassphrase: () -> Unit,
    onSelectDriveStorageLocation: (DriveStorageLocation) -> Unit,
    onUpdateTheme: (ThemePreference) -> Unit,
    onUpdateTimeFormat: (TimeFormatPreference) -> Unit,
    onUpdateWeekStartDay: (WeekStartDay) -> Unit,
    onUpdateActivityConfig: (ActivityType, String, ActivityIconKey, ActivityCategory) -> Unit,
    onResetActivityConfigs: () -> Unit,
    onUpdateEconomyConfig: (EconomyConfig) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportBackup: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier,
    socialReminderVibrateEnabled: Boolean = false,
    onToggleSocialReminderVibrate: (Boolean) -> Unit = {}
) {
    val colors = AppTheme.colors
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDisconnectConfirm by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingActivityConfig by remember { mutableStateOf<ActivityConfig?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) {
        val isWide = maxWidth >= 860.dp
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
                    .widthIn(max = 1120.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Personalize your profile, Google Drive cloud backups, appearance, and workspace",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            ProfileSettingsCard(
                                profile = userProfile,
                                onEditProfile = { showEditProfileDialog = true }
                            )
                            AppearanceSettingsCard(
                                selected = settings.theme,
                                onSelect = onUpdateTheme
                            )
                            TimeAndCalendarCard(
                                timeFormat = settings.timeFormat,
                                weekStartDay = settings.weekStartDay,
                                onSelectTimeFormat = onUpdateTimeFormat,
                                onSelectWeekStartDay = onUpdateWeekStartDay
                            )
                            DisciplineEconomyRulesCard(
                                config = settings.economyConfig,
                                onUpdateConfig = onUpdateEconomyConfig
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            GoogleDriveBackupSettingsCard(
                                googleAccount = googleAccount,
                                cloudSettings = cloudBackupSettings,
                                discoveredBackupCount = discoveredBackupCount,
                                operationState = backupOperationState,
                                timeFormat = settings.timeFormat,
                                onConnectGoogle = onConnectGoogleDrive,
                                onDisconnectGoogle = { showDisconnectConfirm = true },
                                onBackupNow = onBackupNow,
                                onRestoreFromDrive = onRestoreFromDrive,
                                onViewBackupHistory = onViewBackupHistory,
                                onOpenScheduleDialog = { showScheduleDialog = true },
                                onToggleAutoBackupQuick = { enabled ->
                                    onUpdateAutoBackupSchedule(
                                        enabled,
                                        cloudBackupSettings.frequency,
                                        cloudBackupSettings.scheduledHour,
                                        cloudBackupSettings.scheduledMinute,
                                        cloudBackupSettings.weeklyDayOfWeek,
                                        cloudBackupSettings.monthlyDayOfMonth,
                                        cloudBackupSettings.wifiOnly
                                    )
                                },
                                onToggleEncryption = onToggleBackupEncryption,
                                onConfigurePassphrase = onConfigurePassphrase,
                                onSelectStorageLocation = onSelectDriveStorageLocation
                            )
                            ActivityCustomizationCard(
                                settings = settings,
                                socialReminderVibrateEnabled = socialReminderVibrateEnabled,
                                onToggleSocialReminderVibrate = onToggleSocialReminderVibrate,
                                onEditConfig = { editingActivityConfig = it },
                                onResetDefaults = onResetActivityConfigs
                            )
                            DataManagementCard(
                                totalSessionCount = totalSessionCount,
                                onExportCsv = onExportCsv,
                                onExportJson = onExportJson,
                                onImportBackup = onImportBackup,
                                onRequestClearAll = { showClearConfirm = true }
                            )
                        }
                    }
                } else {
                    ProfileSettingsCard(
                        profile = userProfile,
                        onEditProfile = { showEditProfileDialog = true }
                    )
                    GoogleDriveBackupSettingsCard(
                        googleAccount = googleAccount,
                        cloudSettings = cloudBackupSettings,
                        discoveredBackupCount = discoveredBackupCount,
                        operationState = backupOperationState,
                        timeFormat = settings.timeFormat,
                        onConnectGoogle = onConnectGoogleDrive,
                        onDisconnectGoogle = { showDisconnectConfirm = true },
                        onBackupNow = onBackupNow,
                        onRestoreFromDrive = onRestoreFromDrive,
                        onViewBackupHistory = onViewBackupHistory,
                        onOpenScheduleDialog = { showScheduleDialog = true },
                        onToggleAutoBackupQuick = { enabled ->
                            onUpdateAutoBackupSchedule(
                                enabled,
                                cloudBackupSettings.frequency,
                                cloudBackupSettings.scheduledHour,
                                cloudBackupSettings.scheduledMinute,
                                cloudBackupSettings.weeklyDayOfWeek,
                                cloudBackupSettings.monthlyDayOfMonth,
                                cloudBackupSettings.wifiOnly
                            )
                        },
                        onToggleEncryption = onToggleBackupEncryption,
                        onConfigurePassphrase = onConfigurePassphrase,
                        onSelectStorageLocation = onSelectDriveStorageLocation
                    )
                    AppearanceSettingsCard(
                        selected = settings.theme,
                        onSelect = onUpdateTheme
                    )
                    TimeAndCalendarCard(
                        timeFormat = settings.timeFormat,
                        weekStartDay = settings.weekStartDay,
                        onSelectTimeFormat = onUpdateTimeFormat,
                        onSelectWeekStartDay = onUpdateWeekStartDay
                    )
                    DisciplineEconomyRulesCard(
                        config = settings.economyConfig,
                        onUpdateConfig = onUpdateEconomyConfig
                    )
                    ActivityCustomizationCard(
                        settings = settings,
                        socialReminderVibrateEnabled = socialReminderVibrateEnabled,
                        onToggleSocialReminderVibrate = onToggleSocialReminderVibrate,
                        onEditConfig = { editingActivityConfig = it },
                        onResetDefaults = onResetActivityConfigs
                    )
                    DataManagementCard(
                        totalSessionCount = totalSessionCount,
                        onExportCsv = onExportCsv,
                        onExportJson = onExportJson,
                        onImportBackup = onImportBackup,
                        onRequestClearAll = { showClearConfirm = true }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = userProfile,
            onSave = { name, aim ->
                onUpdateProfile(name, aim)
                showEditProfileDialog = false
            },
            onDismiss = { showEditProfileDialog = false }
        )
    }

    if (showScheduleDialog) {
        AutoBackupScheduleDialog(
            settings = cloudBackupSettings,
            timeFormat = settings.timeFormat,
            onSave = { enabled, freq, hr, min, dow, dom, wifi ->
                onUpdateAutoBackupSchedule(enabled, freq, hr, min, dow, dom, wifi)
                showScheduleDialog = false
            },
            onDismiss = { showScheduleDialog = false }
        )
    }

    if (showDisconnectConfirm) {
        AlertDialog(
            onDismissRequest = { showDisconnectConfirm = false },
            title = { Text("Disconnect Google Drive?") },
            text = {
                Text("Automatic cloud backups will be paused and your Google account will be unlinked. All local sessions, rewards, and settings on this device will remain untouched.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisconnectConfirm = false
                        onDisconnectGoogleDrive()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorText,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Disconnect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    editingActivityConfig?.let { current ->
        CustomizeActivityDialog(
            config = current,
            onSave = { newName, newIcon, newCategory ->
                onUpdateActivityConfig(current.type, newName, newIcon, newCategory)
                editingActivityConfig = null
            },
            onDismiss = { editingActivityConfig = null }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.clear_all_confirm_title)) },
            text = { Text(stringResource(R.string.clear_all_confirm_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorText,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_all_button")
                ) {
                    Text(stringResource(R.string.clear_all_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun AppearanceSettingsCard(
    selected: ThemePreference,
    onSelect: (ThemePreference) -> Unit
) {
    val colors = AppTheme.colors
    SettingsSectionCard(title = stringResource(R.string.settings_appearance)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemeOptionTile(
                label = stringResource(R.string.theme_light),
                icon = Icons.Outlined.LightMode,
                selected = selected == ThemePreference.LIGHT,
                onClick = { onSelect(ThemePreference.LIGHT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_option_light")
            )
            ThemeOptionTile(
                label = stringResource(R.string.theme_dark),
                icon = Icons.Outlined.DarkMode,
                selected = selected == ThemePreference.DARK,
                onClick = { onSelect(ThemePreference.DARK) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_option_dark")
            )
            ThemeOptionTile(
                label = stringResource(R.string.theme_system),
                icon = Icons.Outlined.SettingsBrightness,
                selected = selected == ThemePreference.SYSTEM,
                onClick = { onSelect(ThemePreference.SYSTEM) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_option_system")
            )
        }
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.primaryText
            )
        }
    }
}

@Composable
private fun TimeAndCalendarCard(
    timeFormat: TimeFormatPreference,
    weekStartDay: WeekStartDay,
    onSelectTimeFormat: (TimeFormatPreference) -> Unit,
    onSelectWeekStartDay: (WeekStartDay) -> Unit
) {
    val colors = AppTheme.colors
    SettingsSectionCard(title = stringResource(R.string.settings_time_calendar)) {
        Text(
            text = stringResource(R.string.time_format_label),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SelectableChoiceChip(
                label = stringResource(R.string.time_format_12h),
                selected = timeFormat == TimeFormatPreference.HOUR_12,
                onClick = { onSelectTimeFormat(TimeFormatPreference.HOUR_12) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("time_format_12h")
            )
            SelectableChoiceChip(
                label = stringResource(R.string.time_format_24h),
                selected = timeFormat == TimeFormatPreference.HOUR_24,
                onClick = { onSelectTimeFormat(TimeFormatPreference.HOUR_24) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("time_format_24h")
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.first_day_of_week_label),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WeekStartDay.entries.forEach { day ->
                SelectableChoiceChip(
                    label = day.label,
                    selected = weekStartDay == day,
                    onClick = { onSelectWeekStartDay(day) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("week_start_${day.storageKey}")
                )
            }
        }
    }
}

@Composable
private fun SelectableChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.primaryText
            )
        }
    }
}

@Composable
private fun ActivityCustomizationCard(
    settings: AppSettings,
    socialReminderVibrateEnabled: Boolean,
    onToggleSocialReminderVibrate: (Boolean) -> Unit,
    onEditConfig: (ActivityConfig) -> Unit,
    onResetDefaults: () -> Unit
) {
    val colors = AppTheme.colors
    SettingsSectionCard(
        title = stringResource(R.string.settings_customize_activities),
        trailing = {
            TextButton(onClick = onResetDefaults) {
                Text(
                    text = stringResource(R.string.reset_defaults),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.deepAccent
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityType.entries.forEach { type ->
                val cfg = settings.configFor(type)
                val actColor = type.color(colors)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEditConfig(cfg) }
                        .testTag("customize_activity_${type.storageKey.lowercase(Locale.US)}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(actColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = cfg.icon,
                                    contentDescription = cfg.displayName,
                                    tint = actColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = cfg.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = "${cfg.category.displayLabel} • Default: ${type.defaultDisplayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Customize ${cfg.displayName}",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.border, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vibrate on silent warnings",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "5-minute social media warnings are always silent (no sound).",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = socialReminderVibrateEnabled,
                    onCheckedChange = onToggleSocialReminderVibrate,
                    modifier = Modifier.testTag("social_reminder_vibrate_switch")
                )
            }
        }
    }
}

@Composable
private fun DataManagementCard(
    totalSessionCount: Int,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportBackup: () -> Unit,
    onRequestClearAll: () -> Unit
) {
    val colors = AppTheme.colors
    SettingsSectionCard(title = stringResource(R.string.settings_data_management)) {
        Text(
            text = "$totalSessionCount recorded session${if (totalSessionCount == 1) "" else "s"} stored locally in SQLite.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )

        DataActionRow(
            icon = Icons.Outlined.TableChart,
            title = stringResource(R.string.export_csv),
            subtitle = "Spreadsheet-ready session log (.csv)",
            onClick = onExportCsv,
            testTag = "settings_export_csv"
        )
        DataActionRow(
            icon = Icons.Outlined.Backup,
            title = stringResource(R.string.export_json),
            subtitle = "Full backup with sessions & preferences (.json)",
            onClick = onExportJson,
            testTag = "settings_export_json"
        )
        DataActionRow(
            icon = Icons.Outlined.Restore,
            title = stringResource(R.string.import_backup),
            subtitle = "Restore or merge from a JSON or CSV file",
            onClick = onImportBackup,
            testTag = "settings_import_backup"
        )

        HorizontalDivider(color = colors.border)

        OutlinedButton(
            onClick = onRequestClearAll,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("settings_clear_all_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteForever,
                contentDescription = null,
                tint = colors.errorText,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.clear_all_data),
                color = colors.errorText
            )
        }
    }
}

@Composable
private fun DataActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.deepAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomizeActivityDialog(
    config: ActivityConfig,
    onSave: (String, ActivityIconKey, ActivityCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var name by remember(config) { mutableStateOf(config.displayName) }
    var selectedIcon by remember(config) { mutableStateOf(config.iconKey) }
    var selectedCategory by remember(config) { mutableStateOf(config.category) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize ${config.type.defaultDisplayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Classification (Notification & Reminders)",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.secondaryText
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        SelectableChoiceChip(
                            label = cat.displayLabel,
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            modifier = Modifier.testTag("category_chip_${cat.storageKey.lowercase(Locale.US)}")
                        )
                    }
                }

                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.secondaryText
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityIconKey.entries.forEach { iconKey ->
                        val isSelected = selectedIcon == iconKey
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) colors.primaryAccent else colors.cardBackground
                                )
                                .clickable { selectedIcon = iconKey },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconKey.icon,
                                contentDescription = iconKey.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    colors.primaryText
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim().ifEmpty { config.type.defaultDisplayName },
                        selectedIcon,
                        selectedCategory
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun DisciplineEconomyRulesCard(
    config: EconomyConfig,
    onUpdateConfig: (EconomyConfig) -> Unit
) {
    val colors = AppTheme.colors
    var showChallengeStartPicker by remember { mutableStateOf(false) }

    SettingsSectionCard(title = "Discipline Economy Rules") {
        Text(
            text = "Daily Minimum Study Target",
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(180 to "3h", 240 to "4h", 300 to "5h", 360 to "6h").forEach { (mins, label) ->
                SelectableChoiceChip(
                    label = label,
                    selected = config.dailyMinStudyMinutes == mins,
                    onClick = { onUpdateConfig(config.copy(dailyMinStudyMinutes = mins)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Overdue Milestone Decay (% per day)",
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(3.0 to "3%", 5.0 to "5%", 10.0 to "10%").forEach { (pct, label) ->
                SelectableChoiceChip(
                    label = label,
                    selected = config.overdueDecayPercentPerDay == pct,
                    onClick = { onUpdateConfig(config.copy(overdueDecayPercentPerDay = pct)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Discipline Economy & Reward Economy 4.0 Rates",
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "• Social Media & YouTube (combined): -0.05 / 10m up to 2h, then -0.25 / 10m excess",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText
                )
                Text(
                    text = "• Video Games (independent): -0.025 / 10m up to 1h, then -0.25 / 10m excess",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText
                )
                Text(
                    text = "• Study Focus Bonus: Normal 1.00× • Medium 1.05× (+5%) • High 1.10× (+10%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText
                )
                Text(
                    text = "• Independent Rewards: 100h + 20 M (Cheat Day Lite) or 150h + 30 M (Premium); claiming resets cycle progress only",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText
                )
                Text(
                    text = "• Negative Balances: Active (rewards lock while balance < 0.00)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
        }

        HorizontalDivider(color = colors.border)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "20-Day Challenge Start Date",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText
                )
                Text(
                    text = config.challenge1StartDateIso ?: "Auto (earliest session / today)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            OutlinedButton(
                onClick = { showChallengeStartPicker = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = colors.deepAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Set Date", color = colors.primaryText)
            }
        }
    }

    if (showChallengeStartPicker) {
        val initial = config.challenge1StartDateIso?.let { LocalDay.parseIso(it) } ?: LocalDay.today()
        LocalDayDatePickerDialog(
            initialDay = initial,
            onConfirm = { picked ->
                onUpdateConfig(config.copy(challenge1StartDateIso = picked.isoString))
                showChallengeStartPicker = false
            },
            onDismiss = { showChallengeStartPicker = false }
        )
    }
}
