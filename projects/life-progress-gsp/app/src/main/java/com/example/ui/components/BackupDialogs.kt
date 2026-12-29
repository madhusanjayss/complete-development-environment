package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.backup.BackupEncryptionManager
import com.example.model.BackupConflictInfo
import com.example.model.BackupDiscoveryResult
import com.example.model.BackupFormatters
import com.example.model.BackupFrequency
import com.example.model.CloudBackupFile
import com.example.model.CloudBackupSettings
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.model.UserProfile
import com.example.ui.theme.AppTheme
import com.example.viewmodel.PassphrasePromptMode
import com.example.viewmodel.PassphrasePromptRequest

/**
 * Shown when signing into Google Drive discovers existing valid backup(s) for the account.
 * Never overwrites local data automatically; always gives explicit choices.
 */
@Composable
fun BackupDiscoveryDialog(
    discovery: BackupDiscoveryResult,
    timeFormat: TimeFormatPreference,
    onRestoreLatest: (CloudBackupFile) -> Unit,
    onKeepCurrent: () -> Unit,
    onViewDetails: (CloudBackupFile) -> Unit
) {
    val colors = AppTheme.colors
    val latest = discovery.latestValidBackup ?: return

    AlertDialog(
        onDismissRequest = onKeepCurrent,
        icon = {
            Icon(
                imageVector = Icons.Outlined.CloudDone,
                contentDescription = null,
                tint = colors.deepAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = { Text("Existing backup found!") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "A valid Google Drive backup was discovered for ${discovery.accountEmail ?: "your Google account"}. Would you like to restore it?",
                    style = MaterialTheme.typography.bodyMedium,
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
                        MetadataPairRow("Date & Time", BackupFormatters.formatTimestamp(latest.createdAtMillis, timeFormat))
                        MetadataPairRow("File Size", BackupFormatters.formatFileSize(latest.sizeBytes))
                        MetadataPairRow("Sessions", latest.sessionCount?.toString() ?: "Included")
                        MetadataPairRow("Security", if (latest.encrypted) "AES-256-GCM Encrypted" else "Standard JSON")
                        MetadataPairRow("Available Backups", "${discovery.backups.count { it.isRestorable }} valid snapshot(s)")
                    }
                }
                if (discovery.localSessionCount > 0) {
                    Text(
                        text = "Restoring will safely replace your ${discovery.localSessionCount} local session(s) after verifying backup integrity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onRestoreLatest(latest) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("discovery_restore_button")
            ) {
                Text("Restore Backup")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { onViewDetails(latest) },
                    modifier = Modifier.testTag("discovery_view_details_button")
                ) {
                    Text("View Details", color = colors.deepAccent)
                }
                TextButton(
                    onClick = onKeepCurrent,
                    modifier = Modifier.testTag("discovery_keep_current_button")
                ) {
                    Text("Keep Current Data")
                }
            }
        }
    )
}

@Composable
fun BackupDetailsDialog(
    file: CloudBackupFile,
    timeFormat: TimeFormatPreference,
    onDismiss: () -> Unit,
    onRestore: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Backup Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetadataPairRow("File Name", file.fileName)
                MetadataPairRow("Created", BackupFormatters.formatTimestamp(file.createdAtMillis, timeFormat))
                MetadataPairRow("Size", BackupFormatters.formatFileSize(file.sizeBytes))
                MetadataPairRow("Backup Type", file.backupType.label)
                MetadataPairRow("Status", file.status.label)
                MetadataPairRow("Encryption", if (file.encrypted) "AES-256-GCM" else "Unencrypted JSON")
                MetadataPairRow("Schema Version", "v${file.schemaVersion}")
                MetadataPairRow("App Version", file.appVersion)
                file.sessionCount?.let { MetadataPairRow("Sessions", it.toString()) }
                file.deviceName?.let { MetadataPairRow("Source Device", it) }
                file.accountEmail?.let { MetadataPairRow("Google Account", it) }
                MetadataPairRow("Drive Space", file.storageLocation.label)
                file.validationMessage?.let { msg ->
                    HorizontalDivider(color = colors.border)
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
        },
        confirmButton = {
            if (onRestore != null && file.isRestorable) {
                Button(
                    onClick = onRestore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text("Restore")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun RestoreConfirmationDialog(
    file: CloudBackupFile,
    localModifiedAtMillis: Long,
    localSessionCount: Int,
    timeFormat: TimeFormatPreference,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val backupIsOlder = localModifiedAtMillis > file.createdAtMillis + 60_000L && localSessionCount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (backupIsOlder) colors.errorText else colors.deepAccent
            )
        },
        title = { Text("Restore Cloud Backup?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This will replace your current local sessions, wallet ledger, reward history, and preferences with the backup from ${BackupFormatters.formatTimestamp(file.createdAtMillis, timeFormat)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primaryText
                )
                if (backupIsOlder) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.errorText.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Warning: This backup is older than your latest local changes (${BackupFormatters.formatTimestamp(localModifiedAtMillis, timeFormat)}). Recent local edits will be replaced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.errorText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text(
                    text = "Restore runs inside an atomic transaction with automatic rollback protection if anything fails.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("confirm_cloud_restore_button")
            ) {
                Text("Restore Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CloudOverwriteConflictDialog(
    conflict: BackupConflictInfo,
    timeFormat: TimeFormatPreference,
    onRestoreNewerCloud: (CloudBackupFile) -> Unit,
    onProceedUploadAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val cloudFile = conflict.cloudFile

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = colors.errorText
            )
        },
        title = { Text("Newer Cloud Backup Exists") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Google Drive already has a newer backup than the local changes on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primaryText
                )
                MetadataPairRow(
                    "Latest Cloud Backup",
                    BackupFormatters.formatTimestamp(conflict.cloudTimestampMillis, timeFormat)
                )
                MetadataPairRow(
                    "Local Last Modified",
                    BackupFormatters.formatTimestamp(conflict.localTimestampMillis.takeIf { it > 0L }, timeFormat)
                )
                Text(
                    text = "Would you like to restore the newer cloud backup instead, or upload this device's data as a new snapshot?",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
        },
        confirmButton = {
            if (cloudFile != null) {
                Button(
                    onClick = { onRestoreNewerCloud(cloudFile) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text("Restore Newer Cloud")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                OutlinedButton(
                    onClick = onProceedUploadAnyway,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text("Back Up Anyway", color = colors.primaryText)
                }
            }
        }
    )
}

@Composable
fun RecoveryPassphraseDialog(
    request: PassphrasePromptRequest,
    onSubmit: (passphrase: String, saveInKeyStore: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var passphrase by remember(request) { mutableStateOf("") }
    var confirmPassphrase by remember(request) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var saveLocally by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val needsConfirm = request.mode == PassphrasePromptMode.CREATE_FOR_BACKUP ||
        request.mode == PassphrasePromptMode.CONFIGURE_IN_SETTINGS

    val title = when (request.mode) {
        PassphrasePromptMode.CREATE_FOR_BACKUP -> "Set Backup Recovery Passphrase"
        PassphrasePromptMode.UNLOCK_FOR_RESTORE -> "Unlock Encrypted Backup"
        PassphrasePromptMode.CONFIGURE_IN_SETTINGS -> "Backup Encryption Passphrase"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = colors.deepAccent
            )
        },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = request.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        errorText = null
                    },
                    label = { Text("Recovery Passphrase") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Hide passphrase" else "Show passphrase"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passphrase_input")
                )

                if (needsConfirm) {
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = {
                            confirmPassphrase = it
                            errorText = null
                        },
                        label = { Text("Confirm Passphrase") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passphrase_confirm_input")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { saveLocally = !saveLocally }
                ) {
                    Checkbox(
                        checked = saveLocally,
                        onCheckedChange = { saveLocally = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Store encrypted in Android Keystore for automatic background backups",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primaryText
                    )
                }

                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.errorText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validationErr = BackupEncryptionManager.validatePassphrase(passphrase)
                    if (validationErr != null) {
                        errorText = validationErr
                        return@Button
                    }
                    if (needsConfirm && passphrase != confirmPassphrase) {
                        errorText = "Passphrases do not match."
                        return@Button
                    }
                    onSubmit(passphrase, saveLocally)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("passphrase_submit_button")
            ) {
                Text(if (request.mode == PassphrasePromptMode.UNLOCK_FOR_RESTORE) "Decrypt & Restore" else "Save & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoBackupScheduleDialog(
    settings: CloudBackupSettings,
    timeFormat: TimeFormatPreference,
    onSave: (
        enabled: Boolean,
        frequency: BackupFrequency,
        hour: Int,
        minute: Int,
        weeklyDow: Int,
        monthlyDom: Int,
        wifiOnly: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var enabled by remember(settings) { mutableStateOf(settings.autoBackupEnabled) }
    var frequency by remember(settings) { mutableStateOf(settings.frequency) }
    var hour by remember(settings) { mutableIntStateOf(settings.scheduledHour) }
    var minute by remember(settings) { mutableIntStateOf(settings.scheduledMinute) }
    var weeklyDow by remember(settings) { mutableIntStateOf(settings.weeklyDayOfWeek) }
    var monthlyDom by remember(settings) { mutableIntStateOf(settings.monthlyDayOfMonth) }
    var wifiOnly by remember(settings) { mutableStateOf(settings.wifiOnly) }

    val preview = CloudBackupSettings(
        autoBackupEnabled = enabled,
        frequency = frequency,
        scheduledHour = hour,
        scheduledMinute = minute,
        weeklyDayOfWeek = weeklyDow,
        monthlyDayOfMonth = monthlyDom,
        wifiOnly = wifiOnly
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Automatic Backup Schedule") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enable Automatic Backups",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.testTag("schedule_enabled_switch")
                    )
                }

                Text("Frequency", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupFrequency.entries.forEach { freq ->
                        val selected = frequency == freq
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { frequency = freq }
                                .testTag("schedule_freq_${freq.storageKey}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text(
                                    text = freq.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.primaryText
                                )
                            }
                        }
                    }
                }

                if (frequency == BackupFrequency.WEEKLY) {
                    Text("Day of Week", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..7).forEach { isoDay ->
                            val selected = weeklyDow == isoDay
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { weeklyDow = isoDay }
                            ) {
                                Text(
                                    text = CloudBackupSettings.isoDayOfWeekShort(isoDay),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.primaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (frequency == BackupFrequency.MONTHLY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Day of Month: ${CloudBackupSettings.ordinalDay(monthlyDom)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Automatically adjusts to the last day in shorter months",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { monthlyDom = if (monthlyDom <= 1) 31 else monthlyDom - 1 },
                                border = BorderStroke(1.dp, colors.border)
                            ) { Text("-") }
                            OutlinedButton(
                                onClick = { monthlyDom = if (monthlyDom >= 31) 1 else monthlyDom + 1 },
                                border = BorderStroke(1.dp, colors.border)
                            ) { Text("+") }
                        }
                    }
                }

                // Backup Time selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Backup Time", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                        Text(
                            text = TimeOfDay(hour, minute).format(timeFormat),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { hour = (hour + 23) % 24 },
                            border = BorderStroke(1.dp, colors.border)
                        ) { Text("-1h") }
                        OutlinedButton(
                            onClick = { hour = (hour + 1) % 24 },
                            border = BorderStroke(1.dp, colors.border)
                        ) { Text("+1h") }
                        OutlinedButton(
                            onClick = { minute = (minute + 15) % 60 },
                            border = BorderStroke(1.dp, colors.border)
                        ) { Text("+15m") }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wi-Fi Only", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                        Text(
                            text = "Wait for an unmetered network before uploading",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                    Switch(
                        checked = wifiOnly,
                        onCheckedChange = { wifiOnly = it }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.primaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (enabled) "Schedule: ${preview.frequencySummary(timeFormat)}"
                        else "Automatic backups are paused.",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(enabled, frequency, hour, minute, weeklyDow, monthlyDom, wifiOnly)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("schedule_save_button")
            ) {
                Text("Save Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    onSave: (name: String, aim: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var name by remember(profile) { mutableStateOf(profile.name) }
    var aim by remember(profile) { mutableStateOf(profile.primaryAim) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= UserProfile.MAX_NAME_LENGTH) {
                            name = it
                            error = null
                        }
                    },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )
                OutlinedTextField(
                    value = aim,
                    onValueChange = {
                        if (it.length <= UserProfile.MAX_AIM_LENGTH) {
                            aim = it
                            error = null
                        }
                    },
                    label = { Text("Primary Aim") },
                    placeholder = { Text("e.g., Improve focus and build better daily habits") },
                    minLines = 2,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_aim_input")
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = colors.errorText)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = UserProfile.validateName(name) ?: UserProfile.validateAim(aim)
                    if (err != null) {
                        error = err
                    } else {
                        onSave(name.trim(), aim.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RetentionPolicyDialog(
    settings: CloudBackupSettings,
    onSave: (daily: Int, weekly: Int, monthly: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var daily by remember(settings) { mutableIntStateOf(settings.retainDailyCount) }
    var weekly by remember(settings) { mutableIntStateOf(settings.retainWeeklyCount) }
    var monthly by remember(settings) { mutableIntStateOf(settings.retainMonthlyCount) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Backup Retention Policy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Older backups beyond these limits are cleaned up only after a new backup succeeds. Your last valid backup is never deleted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                RetentionCounterRow("Daily snapshots", daily, 1..30) { daily = it }
                RetentionCounterRow("Weekly snapshots", weekly, 1..12) { weekly = it }
                RetentionCounterRow("Monthly snapshots", monthly, 1..24) { monthly = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(daily, weekly, monthly) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("Save Policy")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RetentionCounterRow(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { if (value > range.first) onChange(value - 1) },
                border = BorderStroke(1.dp, colors.border)
            ) { Text("-") }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText
            )
            OutlinedButton(
                onClick = { if (value < range.last) onChange(value + 1) },
                border = BorderStroke(1.dp, colors.border)
            ) { Text("+") }
        }
    }
}

@Composable
private fun MetadataPairRow(label: String, value: String) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.primaryText
        )
    }
}
