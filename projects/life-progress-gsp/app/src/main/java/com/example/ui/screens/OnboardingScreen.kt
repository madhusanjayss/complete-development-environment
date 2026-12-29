package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.model.BackupDiscoveryResult
import com.example.model.BackupFormatters
import com.example.model.BackupOperationState
import com.example.model.CloudBackupFile
import com.example.model.GoogleAccountInfo
import com.example.model.TimeFormatPreference
import com.example.model.UserProfile
import com.example.ui.theme.AppTheme

private val GENERIC_AIM_SUGGESTIONS = listOf(
    "Improve productivity",
    "Manage daily activities",
    "Track personal progress",
    "Build better habits",
    "Prepare for an examination",
    "Improve focus & consistency"
)

/**
 * Generic, non-blocking 3-step first-launch onboarding experience:
 * 1. Name ("What should we call you?")
 * 2. Primary aim ("What is your main aim?")
 * 3. Optional Google Drive cloud backup & automatic existing-backup recovery
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    googleAccount: GoogleAccountInfo,
    operationState: BackupOperationState,
    discoveredBackup: BackupDiscoveryResult?,
    timeFormat: TimeFormatPreference,
    onSaveProfile: (name: String, aim: String, markComplete: Boolean?) -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onRestoreBackup: (CloudBackupFile) -> Unit,
    onViewBackupDetails: (CloudBackupFile) -> Unit,
    onSkipCloudAndFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(initialProfile.name) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var aim by rememberSaveable { mutableStateOf(initialProfile.primaryAim) }
    var aimError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("onboarding_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Brand badge + step indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primaryAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timelapse,
                                    contentDescription = "Life Progress",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Life Progress",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = "Step ${step + 1} of 3",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) { idx ->
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (idx == step) 26.dp else 10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx <= step) colors.primaryAccent
                                            else colors.border
                                        )
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        label = "onboarding_step_transition"
                    ) { currentStep ->
                        when (currentStep) {
                            0 -> {
                                // Step 1: Name
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        text = "What should we call you?",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "Personalize your daily dashboard and activity workspace. You can edit your name anytime in Settings.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.secondaryText
                                    )
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = {
                                            if (it.length <= UserProfile.MAX_NAME_LENGTH) {
                                                name = it
                                                nameError = null
                                            }
                                        },
                                        label = { Text("Your name") },
                                        placeholder = { Text("e.g., Alex") },
                                        singleLine = true,
                                        isError = nameError != null,
                                        supportingText = {
                                            nameError?.let { err ->
                                                Text(err, color = colors.errorText)
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = {
                                                val err = UserProfile.validateName(name)
                                                if (err != null) {
                                                    nameError = err
                                                } else {
                                                    onSaveProfile(name.trim(), aim.trim(), null)
                                                    step = 1
                                                }
                                            }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input")
                                    )
                                    Button(
                                        onClick = {
                                            val err = UserProfile.validateName(name)
                                            if (err != null) {
                                                nameError = err
                                            } else {
                                                onSaveProfile(name.trim(), aim.trim(), null)
                                                step = 1
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primaryAccent,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("onboarding_step1_continue")
                                    ) {
                                        Text("Continue", style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            1 -> {
                                // Step 2: Primary Aim
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        text = "What is your main aim?",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "Describe your personal focus in your own words, or tap an idea below. Editable anytime in Settings.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.secondaryText
                                    )
                                    OutlinedTextField(
                                        value = aim,
                                        onValueChange = {
                                            if (it.length <= UserProfile.MAX_AIM_LENGTH) {
                                                aim = it
                                                aimError = null
                                            }
                                        },
                                        label = { Text("Your primary aim (optional)") },
                                        placeholder = { Text("e.g., Build consistent daily focus habits") },
                                        minLines = 2,
                                        maxLines = 3,
                                        isError = aimError != null,
                                        supportingText = {
                                            aimError?.let { err ->
                                                Text(err, color = colors.errorText)
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.Done
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_aim_input")
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GENERIC_AIM_SUGGESTIONS.forEach { suggestion ->
                                            val selected = aim.trim().equals(suggestion, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) colors.deepAccent else colors.border
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { aim = suggestion }
                                            ) {
                                                Text(
                                                    text = suggestion,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.primaryText,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { step = 0 },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, colors.border),
                                            modifier = Modifier
                                                .heightIn(min = 52.dp)
                                                .testTag("onboarding_step2_back")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                                contentDescription = "Back",
                                                tint = colors.primaryText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val err = UserProfile.validateAim(aim)
                                                if (err != null) {
                                                    aimError = err
                                                } else {
                                                    onSaveProfile(name.trim(), aim.trim(), null)
                                                    step = 2
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primaryAccent,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .testTag("onboarding_step2_continue")
                                        ) {
                                            Text("Continue", style = MaterialTheme.typography.titleSmall)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Step 3: Optional Google Drive Cloud Backup & Auto-Recovery
                                val latestFound = discoveredBackup?.latestValidBackup
                                val isBusy = operationState is BackupOperationState.Running

                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        text = "Keep your data safe with Google Drive.",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "Back up your sessions, discipline ledger, rewards, and settings to your private Google Drive app storage. If you already have a backup, we can restore it automatically.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.secondaryText
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OnboardingFeatureRow(
                                                icon = Icons.Outlined.Lock,
                                                text = "AES-256-GCM encrypted & stored privately in your Google Drive"
                                            )
                                            OnboardingFeatureRow(
                                                icon = Icons.Outlined.CloudUpload,
                                                text = "Automatic daily, weekly, or monthly cloud backups"
                                            )
                                            OnboardingFeatureRow(
                                                icon = Icons.Outlined.Restore,
                                                text = "Instant backup discovery & safe restore on any device"
                                            )
                                        }
                                    }

                                    if (operationState is BackupOperationState.Running) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            CircularProgressIndicator(
                                                color = colors.primaryAccent,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = operationState.stageLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.primaryText
                                            )
                                        }
                                    }

                                    if (operationState is BackupOperationState.Error) {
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

                                    // Inline existing backup discovery card
                                    if (latestFound != null) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = colors.primaryAccent.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, colors.deepAccent),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("onboarding_backup_found_card")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CloudDone,
                                                        contentDescription = null,
                                                        tint = colors.deepAccent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = "Existing backup found!",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = colors.primaryText
                                                    )
                                                }
                                                Text(
                                                    text = "Latest backup: ${BackupFormatters.formatTimestamp(latestFound.createdAtMillis, timeFormat)} • ${BackupFormatters.formatFileSize(latestFound.sizeBytes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.secondaryText
                                                )
                                                Button(
                                                    onClick = { onRestoreBackup(latestFound) },
                                                    enabled = !isBusy,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = colors.primaryAccent,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("onboarding_restore_backup_button")
                                                ) {
                                                    Text("Restore Backup")
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    TextButton(
                                                        onClick = { onViewBackupDetails(latestFound) },
                                                        enabled = !isBusy
                                                    ) {
                                                        Text("View Details", color = colors.deepAccent)
                                                    }
                                                    TextButton(
                                                        onClick = {
                                                            onSaveProfile(name.trim(), aim.trim(), true)
                                                            onSkipCloudAndFinish()
                                                        },
                                                        enabled = !isBusy
                                                    ) {
                                                        Text("Start Fresh", color = colors.secondaryText)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                onSaveProfile(name.trim(), aim.trim(), null)
                                                onConnectGoogleDrive()
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primaryAccent,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("onboarding_continue_google_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CloudUpload,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (googleAccount.isConnected) "Check Google Drive Backups" else "Continue with Google",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = { step = 1 },
                                                enabled = !isBusy
                                            ) {
                                                Text("Back", color = colors.secondaryText)
                                            }
                                            TextButton(
                                                onClick = {
                                                    onSaveProfile(name.trim(), aim.trim(), true)
                                                    onSkipCloudAndFinish()
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("onboarding_skip_cloud_button")
                                            ) {
                                                Text("Skip for now", color = colors.primaryText)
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
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.deepAccent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.primaryText
        )
    }
}
