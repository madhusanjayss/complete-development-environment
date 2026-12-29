package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BackupFormatters
import com.example.model.BackupOperationState
import com.example.model.CloudBackupSettings
import com.example.model.DriveStorageLocation
import com.example.model.GoogleAccountInfo
import com.example.model.GoogleConnectionStatus
import com.example.model.TimeFormatPreference
import com.example.model.UserProfile
import com.example.ui.theme.AppTheme

@Composable
fun ProfileSettingsCard(
    profile: UserProfile,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_profile_card")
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
                    text = "Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                TextButton(
                    onClick = onEditProfile,
                    modifier = Modifier.testTag("settings_edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = colors.deepAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", color = colors.deepAccent)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.primaryAccent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = colors.deepAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (profile.hasName) profile.name else "Set your name",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText
                    )
                    Text(
                        text = if (profile.hasAim) profile.primaryAim else "Add your main personal aim",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleDriveBackupSettingsCard(
    googleAccount: GoogleAccountInfo,
    cloudSettings: CloudBackupSettings,
    discoveredBackupCount: Int,
    operationState: BackupOperationState,
    timeFormat: TimeFormatPreference,
    onConnectGoogle: () -> Unit,
    onDisconnectGoogle: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onViewBackupHistory: () -> Unit,
    onOpenScheduleDialog: () -> Unit,
    onToggleAutoBackupQuick: (Boolean) -> Unit,
    onToggleEncryption: (Boolean) -> Unit,
    onConfigurePassphrase: () -> Unit,
    onSelectStorageLocation: (DriveStorageLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val isBusy = operationState is BackupOperationState.Running
    val status = googleAccount.connectionStatus
    val statusColor = when (status) {
        GoogleConnectionStatus.CONNECTED -> colors.deepAccent
        GoogleConnectionStatus.NEEDS_REAUTH, GoogleConnectionStatus.OFFLINE -> colors.errorText
        GoogleConnectionStatus.DISCONNECTED -> colors.secondaryText
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_google_drive_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header + Connection Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Google Drive Cloud Backup",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (googleAccount.isConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
            }

            // Live Progress / Status Feedback
            when (operationState) {
                is BackupOperationState.Running -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = operationState.stageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryText
                        )
                        if (operationState.progressFraction != null) {
                            LinearProgressIndicator(
                                progress = { operationState.progressFraction },
                                color = colors.primaryAccent,
                                trackColor = colors.border,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(
                                color = colors.primaryAccent,
                                trackColor = colors.border,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                is BackupOperationState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorText.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = colors.errorText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = operationState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.errorText
                            )
                        }
                    }
                }
                else -> Unit
            }

            if (!googleAccount.isConnected) {
                Text(
                    text = "Connect your Google account to back up sessions, discipline economy ledger, rewards, and preferences securely to Google Drive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                Button(
                    onClick = onConnectGoogle,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_connect_google_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connect Google Drive")
                }
            } else {
                // Connected Account Summary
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
                        CloudInfoRow("Google Account", googleAccount.email ?: "Connected")
                        CloudInfoRow(
                            "Last Backup",
                            BackupFormatters.formatTimestamp(cloudSettings.lastSuccessfulBackupMillis, timeFormat)
                        )
                        CloudInfoRow(
                            "Last Backup Size",
                            BackupFormatters.formatFileSize(cloudSettings.lastBackupSizeBytes)
                        )
                        CloudInfoRow(
                            "Next Scheduled",
                            if (cloudSettings.autoBackupEnabled) {
                                BackupFormatters.formatTimestamp(cloudSettings.nextScheduledBackupMillis, timeFormat)
                            } else "Paused"
                        )
                        if (!cloudSettings.lastBackupError.isNullOrBlank()) {
                            Text(
                                text = "Last notice: ${cloudSettings.lastBackupError}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.errorText
                            )
                        }
                    }
                }

                // Primary Cloud Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onBackupNow,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_backup_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back Up Now")
                    }

                    OutlinedButton(
                        onClick = onRestoreFromDrive,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_restore_drive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            tint = colors.deepAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", color = colors.primaryText)
                    }
                }

                // View Available Backups row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isBusy, onClick = onViewBackupHistory)
                        .testTag("settings_view_backup_history_button")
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = colors.deepAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "View Available Backups",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = if (discoveredBackupCount > 0) {
                                        "$discoveredBackupCount cloud snapshot(s) • inspect, restore, or manage retention"
                                    } else {
                                        "Inspect cloud history, restore points & retention policy"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                // Automatic Backup Schedule Block
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Automatic Backups",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = if (cloudSettings.autoBackupEnabled) {
                                cloudSettings.frequencySummary(timeFormat) +
                                    if (cloudSettings.wifiOnly) " • Wi-Fi only" else ""
                            } else {
                                "Off • Turn on for Daily, Weekly, or Monthly backups"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Switch(
                        checked = cloudSettings.autoBackupEnabled,
                        onCheckedChange = onToggleAutoBackupQuick,
                        modifier = Modifier.testTag("settings_auto_backup_switch")
                    )
                }

                OutlinedButton(
                    onClick = onOpenScheduleDialog,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("settings_configure_schedule_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = colors.deepAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Configure Schedule (Daily / Weekly / Monthly)", color = colors.primaryText)
                }

                HorizontalDivider(color = colors.border)

                // AES-256-GCM Encryption & Recovery Passphrase
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AES-256-GCM Encryption",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = if (cloudSettings.encryptionEnabled) {
                                if (cloudSettings.hasStoredRecoveryPassphrase) {
                                    "Active • Recovery passphrase saved in Android Keystore"
                                } else {
                                    "Active • Passphrase will be requested on backup"
                                }
                            } else {
                                "Disabled • Standard JSON with SHA-256 checksum"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Switch(
                        checked = cloudSettings.encryptionEnabled,
                        onCheckedChange = onToggleEncryption,
                        modifier = Modifier.testTag("settings_encryption_switch")
                    )
                }

                if (cloudSettings.encryptionEnabled) {
                    OutlinedButton(
                        onClick = onConfigurePassphrase,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("settings_configure_passphrase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = colors.deepAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (cloudSettings.hasStoredRecoveryPassphrase) "Update Recovery Passphrase" else "Set Recovery Passphrase",
                            color = colors.primaryText
                        )
                    }
                }

                // Drive Storage Location Selector (Private App Data vs Visible Folder)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Drive Storage Location",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.secondaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DriveStorageLocation.entries.forEach { loc ->
                            val selected = googleAccount.storageLocation == loc
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isBusy) { onSelectStorageLocation(loc) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = loc.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                // Account Management (Reconnect / Change Account / Disconnect)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onConnectGoogle,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("settings_change_google_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = null,
                            tint = colors.primaryText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (googleAccount.needsReauth) "Reconnect" else "Change Account",
                            color = colors.primaryText
                        )
                    }

                    OutlinedButton(
                        onClick = onDisconnectGoogle,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("settings_disconnect_google_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = colors.errorText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect", color = colors.errorText)
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudInfoRow(label: String, value: String) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.primaryText
        )
    }
}
