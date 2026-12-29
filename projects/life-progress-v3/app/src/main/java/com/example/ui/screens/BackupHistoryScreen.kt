package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BackupFormatters
import com.example.model.BackupOperationState
import com.example.model.CloudBackupFile
import com.example.model.CloudBackupSettings
import com.example.model.CloudBackupStatus
import com.example.model.GoogleAccountInfo
import com.example.model.TimeFormatPreference
import com.example.ui.components.BackupDetailsDialog
import com.example.ui.components.RestoreConfirmationDialog
import com.example.ui.components.RetentionPolicyDialog
import com.example.ui.theme.AppTheme

@Composable
fun BackupHistoryScreen(
    googleAccount: GoogleAccountInfo,
    cloudSettings: CloudBackupSettings,
    backups: List<CloudBackupFile>,
    operationState: BackupOperationState,
    localSessionCount: Int,
    timeFormat: TimeFormatPreference,
    onRefresh: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreBackup: (CloudBackupFile) -> Unit,
    onDeleteBackup: (CloudBackupFile) -> Unit,
    onUpdateRetention: (daily: Int, weekly: Int, monthly: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var detailFile by remember { mutableStateOf<CloudBackupFile?>(null) }
    var restoreCandidate by remember { mutableStateOf<CloudBackupFile?>(null) }
    var deleteCandidate by remember { mutableStateOf<CloudBackupFile?>(null) }
    var showRetentionDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val isBusy = operationState is BackupOperationState.Running
    val restorableCount = backups.count { it.isRestorable }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("backup_history_screen")
    ) {
        val hPad = if (maxWidth >= 560.dp) 28.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("backup_history_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back to Settings",
                                tint = colors.primaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Backup History",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.primaryText
                            )
                            Text(
                                text = googleAccount.email ?: "Google Drive Cloud Backups",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { showRetentionDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("backup_history_retention_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Retention policy",
                                tint = colors.primaryText
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("backup_history_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh backup list",
                                tint = colors.primaryText
                            )
                        }
                    }
                }

                // Retention summary + Manual Backup button
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${backups.size} snapshot${if (backups.size == 1) "" else "s"} in ${googleAccount.storageLocation.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Retention: ${cloudSettings.retainDailyCount}d • ${cloudSettings.retainWeeklyCount}w • ${cloudSettings.retainMonthlyCount}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                        Button(
                            onClick = onBackupNow,
                            enabled = !isBusy && googleAccount.isConnected,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("backup_history_backup_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back Up Now")
                        }
                    }
                }

                // Operation progress / status banner
                when (operationState) {
                    is BackupOperationState.Running -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.deepAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = operationState.stageLabel,
                                    style = MaterialTheme.typography.labelLarge,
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
                    }
                    is BackupOperationState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorText.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = operationState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.errorText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    else -> Unit
                }

                // Backup List
                if (backups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No backups found yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Tap Back Up Now to create your first encrypted Google Drive snapshot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(backups, key = { it.fileId }) { file ->
                            val canDelete = !file.isRestorable || restorableCount > 1
                            BackupHistoryCard(
                                file = file,
                                timeFormat = timeFormat,
                                isBusy = isBusy,
                                canDelete = canDelete,
                                onViewDetails = { detailFile = file },
                                onRestore = { restoreCandidate = file },
                                onDelete = { deleteCandidate = file }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    detailFile?.let { file ->
        BackupDetailsDialog(
            file = file,
            timeFormat = timeFormat,
            onDismiss = { detailFile = null },
            onRestore = if (file.isRestorable) {
                {
                    detailFile = null
                    restoreCandidate = file
                }
            } else null
        )
    }

    restoreCandidate?.let { file ->
        RestoreConfirmationDialog(
            file = file,
            localModifiedAtMillis = cloudSettings.localDataModifiedAtMillis,
            localSessionCount = localSessionCount,
            timeFormat = timeFormat,
            onConfirmRestore = {
                restoreCandidate = null
                onRestoreBackup(file)
            },
            onDismiss = { restoreCandidate = null }
        )
    }

    deleteCandidate?.let { file ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Cloud Backup?") },
            text = {
                Text(
                    "Permanently delete the backup from ${BackupFormatters.formatTimestamp(file.createdAtMillis, timeFormat)} from Google Drive? Your local data will not be affected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        onDeleteBackup(file)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorText,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }

    if (showRetentionDialog) {
        RetentionPolicyDialog(
            settings = cloudSettings,
            onSave = { d, w, m ->
                showRetentionDialog = false
                onUpdateRetention(d, w, m)
            },
            onDismiss = { showRetentionDialog = false }
        )
    }
}

@Composable
private fun BackupHistoryCard(
    file: CloudBackupFile,
    timeFormat: TimeFormatPreference,
    isBusy: Boolean,
    canDelete: Boolean,
    onViewDetails: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AppTheme.colors
    val statusColor = when (file.status) {
        CloudBackupStatus.VALID, CloudBackupStatus.ENCRYPTED -> colors.deepAccent
        CloudBackupStatus.LEGACY -> colors.secondaryText
        CloudBackupStatus.CORRUPTED, CloudBackupStatus.UNSUPPORTED_VERSION -> colors.errorText
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            1.dp,
            if (file.isNewerThanLocal) colors.deepAccent else colors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_item_${file.fileId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = BackupFormatters.formatDateOnly(file.createdAtMillis),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText
                    )
                    Text(
                        text = "${BackupFormatters.formatTimeOnly(file.createdAtMillis, timeFormat)} • ${BackupFormatters.formatFileSize(file.sizeBytes)} • v${file.appVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }

                // Status pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (file.encrypted) Icons.Outlined.Lock else Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = file.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
            }

            // Badges row: Manual/Auto + Session count + Newer than local
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallBadge(label = file.backupType.label)
                file.sessionCount?.let { SmallBadge(label = "$it sessions") }
                if (file.isNewerThanLocal) {
                    SmallBadge(label = "Newer than local", highlight = true)
                }
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRestore,
                    enabled = !isBusy && file.isRestorable,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore")
                }

                OutlinedButton(
                    onClick = onViewDetails,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "View backup details",
                        tint = colors.primaryText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Details", color = colors.primaryText)
                }

                IconButton(
                    onClick = onDelete,
                    enabled = !isBusy && canDelete,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = if (canDelete) "Delete backup" else "Only valid backup cannot be deleted",
                        tint = if (canDelete) colors.errorText else colors.secondaryText.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallBadge(label: String, highlight: Boolean = false) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlight) colors.primaryAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (highlight) colors.deepAccent else colors.border)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) colors.deepAccent else colors.secondaryText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
