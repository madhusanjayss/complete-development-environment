package com.example.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.TransactionEntity
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityType
import com.example.model.AppDestination
import com.example.model.AppSettings
import com.example.model.BackupOperationState
import com.example.model.CloudBackupFile
import com.example.model.CloudBackupSettings
import com.example.model.EconomySnapshot
import com.example.model.GoogleAccountInfo
import com.example.model.LocalDay
import com.example.model.TimerStatus
import com.example.model.TransactionCategory
import com.example.model.UserProfile
import com.example.timer.LiveTimerNotificationHelper
import com.example.ui.components.BackupDetailsDialog
import com.example.ui.components.BackupDiscoveryDialog
import com.example.ui.components.CloudOverwriteConflictDialog
import com.example.ui.components.EconomyAnimationOverlay
import com.example.ui.components.RecoveryPassphraseDialog
import com.example.ui.components.SessionManagementDialog
import com.example.ui.components.StartLiveTimerConfirmDialog
import com.example.ui.components.StopLiveTimerConfirmDialog
import com.example.ui.components.StudyTimerConcentrationDialog
import com.example.ui.components.TopActiveTimerPill
import com.example.ui.components.VirtualMoneyBalancePill
import com.example.ui.screens.BackupHistoryScreen
import com.example.ui.screens.DisciplineEconomyScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.RewardStoreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class NavItemSpec(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(AppDestination.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavItemSpec(AppDestination.PROGRESS, R.string.nav_progress, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavItemSpec(AppDestination.REWARDS, R.string.nav_rewards, Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard),
    NavItemSpec(AppDestination.HISTORY, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    NavItemSpec(AppDestination.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun LifeProgressApp(
    viewModel: MainViewModel
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isProfileLoaded by viewModel.isProfileLoaded.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val googleAccount by viewModel.googleAccount.collectAsStateWithLifecycle()
    val cloudBackupSettings by viewModel.cloudBackupSettings.collectAsStateWithLifecycle()
    val cloudBackups by viewModel.cloudBackups.collectAsStateWithLifecycle()
    val backupOperationState by viewModel.backupOperationState.collectAsStateWithLifecycle()
    val pendingAuthResolution by viewModel.pendingAuthResolution.collectAsStateWithLifecycle()
    val pendingBackupDiscovery by viewModel.pendingBackupDiscovery.collectAsStateWithLifecycle()
    val pendingCloudConflict by viewModel.pendingCloudConflict.collectAsStateWithLifecycle()
    val pendingPassphrasePrompt by viewModel.pendingPassphrasePrompt.collectAsStateWithLifecycle()

    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val selectedHomeDate by viewModel.selectedHomeDate.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val activeActivitySheet by viewModel.activeActivitySheet.collectAsStateWithLifecycle()
    val editingSession by viewModel.editingSession.collectAsStateWithLifecycle()
    val openLiveTimerSessions by viewModel.openLiveTimerSessions.collectAsStateWithLifecycle()
    val activeTimer by viewModel.activeTimer.collectAsStateWithLifecycle()
    val isReadyToday by viewModel.isReadyToday.collectAsStateWithLifecycle()
    val pendingStartTimerActivity by viewModel.pendingStartTimerActivity.collectAsStateWithLifecycle()
    val pendingStopTimerActivity by viewModel.pendingStopTimerActivity.collectAsStateWithLifecycle()
    val socialReminderVibrateEnabled by viewModel.socialReminderVibrateEnabled.collectAsStateWithLifecycle()
    val pendingStudyTimerStop by viewModel.pendingStudyTimerStop.collectAsStateWithLifecycle()
    val openPausedSessionsCount = remember(openLiveTimerSessions) {
        openLiveTimerSessions.count { it.status == TimerStatus.PAUSED.storageKey }
    }

    val economySnapshot by viewModel.economySnapshot.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val transactionCategoryFilter by viewModel.transactionCategoryFilter.collectAsStateWithLifecycle()
    val activeAnimationEvent by viewModel.activeAnimationEvent.collectAsStateWithLifecycle()

    val progressPeriod by viewModel.progressPeriod.collectAsStateWithLifecycle()
    val barAggregation by viewModel.barAggregation.collectAsStateWithLifecycle()
    val enabledLineActivities by viewModel.enabledLineActivities.collectAsStateWithLifecycle()
    val weeklyAnalytics by viewModel.weeklyAnalytics.collectAsStateWithLifecycle()
    val monthlyAnalytics by viewModel.monthlyAnalytics.collectAsStateWithLifecycle()
    val yearlyAnalytics by viewModel.yearlyAnalytics.collectAsStateWithLifecycle()

    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val historyUiState by viewModel.historyUiState.collectAsStateWithLifecycle()
    val saveFeedback by viewModel.saveFeedback.collectAsStateWithLifecycle()

    var pendingImportContent by remember { mutableStateOf<String?>(null) }
    var inspectingBackupFile by remember { mutableStateOf<CloudBackupFile?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshClockAndTimers()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val timeChangeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.refreshClockAndTimers()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            timeChangeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(timeChangeReceiver) }
        }
    }

    // Runtime notification permission launcher for Android 13+ (POST_NOTIFICATIONS)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshClockAndTimers()
        }
    }

    val ensureNotificationPermissionThen: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !LiveTimerNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        action()
    }

    // Official Google Play Services Authorization Consent Launcher
    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        viewModel.onGoogleAuthActivityResult(activityResult.resultCode, activityResult.data)
    }

    LaunchedEffect(pendingAuthResolution) {
        val pendingIntent = pendingAuthResolution ?: return@LaunchedEffect
        viewModel.consumePendingAuthResolution()
        runCatching {
            googleAuthLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }.onFailure { err ->
            viewModel.emitFeedback(err.message ?: "Unable to launch Google Drive sign-in prompt")
        }
    }

    // SAF zero-permission launchers for local CSV export, JSON backup, and restore
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.generateCsvContent()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.emitFeedback(if (ok) "CSV exported successfully" else "CSV export failed")
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.generateJsonBackupContent()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.emitFeedback(if (ok) "JSON backup saved" else "JSON backup failed")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (content.isNullOrBlank()) {
                    viewModel.emitFeedback("Unable to read selected file")
                } else {
                    pendingImportContent = content
                }
            }
        }
    }

    // Wait briefly for initial DataStore profile emission to avoid onboarding flicker on returning installs
    if (!isProfileLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    // First-launch generic onboarding experience (non-blocking, with optional Google Drive backup discovery)
    if (!userProfile.onboardingCompleted) {
        OnboardingScreen(
            initialProfile = userProfile,
            googleAccount = googleAccount,
            operationState = backupOperationState,
            discoveredBackup = pendingBackupDiscovery,
            timeFormat = settings.timeFormat,
            onSaveProfile = viewModel::saveUserProfile,
            onConnectGoogleDrive = {
                viewModel.startGoogleDriveConnect(
                    fromOnboarding = true,
                    activityContext = context
                )
            },
            onRestoreBackup = { file ->
                viewModel.restoreCloudBackup(file = file, completeOnboardingAfter = true)
            },
            onViewBackupDetails = { file -> inspectingBackupFile = file },
            onSkipCloudAndFinish = {
                viewModel.dismissBackupDiscovery(completeOnboardingIfPending = true)
            }
        )

        inspectingBackupFile?.let { file ->
            BackupDetailsDialog(
                file = file,
                timeFormat = settings.timeFormat,
                onDismiss = { inspectingBackupFile = null },
                onRestore = {
                    inspectingBackupFile = null
                    viewModel.restoreCloudBackup(file = file, completeOnboardingAfter = true)
                }
            )
        }

        pendingPassphrasePrompt?.let { req ->
            RecoveryPassphraseDialog(
                request = req,
                onSubmit = viewModel::submitPassphrasePrompt,
                onDismiss = viewModel::dismissPassphrasePrompt
            )
        }
        return
    }

    // Back handling: dismiss animation overlay first, return BACKUP_HISTORY -> SETTINGS, else HOME
    BackHandler(enabled = activeAnimationEvent != null || currentDestination != AppDestination.HOME) {
        val currentEvent = activeAnimationEvent
        if (currentEvent is com.example.model.EconomyAnimationEvent.RewardDayActivated) {
            viewModel.acknowledgeRewardActivation(currentEvent.reservationId)
        } else if (currentEvent != null) {
            viewModel.dismissCurrentAnimationEvent()
        } else if (currentDestination == AppDestination.BACKUP_HISTORY) {
            viewModel.selectDestination(AppDestination.SETTINGS)
        } else {
            viewModel.selectDestination(AppDestination.HOME)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.background,
                    header = {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(colors.primaryAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timelapse,
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    },
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("tablet_navigation_rail")
                ) {
                    NAV_ITEMS.forEach { item ->
                        val selected = currentDestination == item.destination ||
                            (item.destination == AppDestination.SETTINGS && currentDestination == AppDestination.BACKUP_HISTORY)
                        val label = stringResource(item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectDestination(item.destination) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = colors.primaryText,
                                indicatorColor = colors.primaryAccent,
                                unselectedIconColor = colors.secondaryText,
                                unselectedTextColor = colors.secondaryText
                            ),
                            modifier = Modifier.testTag("nav_item_${item.destination.name.lowercase(Locale.US)}")
                        )
                    }
                }

                VerticalDivider(color = colors.border, thickness = 1.dp)

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    TopEconomyHeaderBar(
                        userProfile = userProfile,
                        balance = economySnapshot.wallet.balance,
                        onOpenEconomy = { viewModel.selectDestination(AppDestination.ECONOMY) },
                        isTablet = true,
                        activeTimer = activeTimer,
                        settings = settings,
                        onOpenTimerActivity = viewModel::openActivitySheet
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        DestinationContent(
                            destination = currentDestination,
                            userProfile = userProfile,
                            googleAccount = googleAccount,
                            cloudBackupSettings = cloudBackupSettings,
                            cloudBackups = cloudBackups,
                            backupOperationState = backupOperationState,
                            selectedHomeDate = selectedHomeDate,
                            dailySummary = dailySummary,
                            economySnapshot = economySnapshot,
                            filteredTransactions = filteredTransactions,
                            transactionCategoryFilter = transactionCategoryFilter,
                            settings = settings,
                            activeTimer = activeTimer,
                            openPausedSessionsCount = openPausedSessionsCount,
                            socialReminderVibrateEnabled = socialReminderVibrateEnabled,
                            allSessionCount = allSessions.size,
                            progressPeriod = progressPeriod,
                            barAggregation = barAggregation,
                            enabledLineActivities = enabledLineActivities,
                            weeklyAnalytics = weeklyAnalytics,
                            monthlyAnalytics = monthlyAnalytics,
                            yearlyAnalytics = yearlyAnalytics,
                            historyFilter = historyFilter,
                            historyUiState = historyUiState,
                            viewModel = viewModel,
                            onExportCsv = {
                                csvExportLauncher.launch("life_progress_${LocalDay.today().isoString}.csv")
                            },
                            onExportJson = {
                                jsonExportLauncher.launch("life_progress_backup_${LocalDay.today().isoString}.json")
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                            }
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopEconomyHeaderBar(
                        userProfile = userProfile,
                        balance = economySnapshot.wallet.balance,
                        onOpenEconomy = { viewModel.selectDestination(AppDestination.ECONOMY) },
                        isTablet = false,
                        activeTimer = activeTimer,
                        settings = settings,
                        onOpenTimerActivity = viewModel::openActivitySheet,
                        modifier = Modifier.statusBarsPadding()
                    )
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            modifier = Modifier.testTag("mobile_navigation_bar")
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = currentDestination == item.destination ||
                                    (item.destination == AppDestination.SETTINGS && currentDestination == AppDestination.BACKUP_HISTORY)
                                val label = stringResource(item.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = colors.primaryText,
                                        indicatorColor = colors.primaryAccent,
                                        unselectedIconColor = colors.secondaryText,
                                        unselectedTextColor = colors.secondaryText
                                    ),
                                    modifier = Modifier.testTag("nav_item_${item.destination.name.lowercase(Locale.US)}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    DestinationContent(
                        destination = currentDestination,
                        userProfile = userProfile,
                        googleAccount = googleAccount,
                        cloudBackupSettings = cloudBackupSettings,
                        cloudBackups = cloudBackups,
                        backupOperationState = backupOperationState,
                        selectedHomeDate = selectedHomeDate,
                        dailySummary = dailySummary,
                        economySnapshot = economySnapshot,
                        filteredTransactions = filteredTransactions,
                        transactionCategoryFilter = transactionCategoryFilter,
                        settings = settings,
                        activeTimer = activeTimer,
                        openPausedSessionsCount = openPausedSessionsCount,
                        socialReminderVibrateEnabled = socialReminderVibrateEnabled,
                        allSessionCount = allSessions.size,
                        progressPeriod = progressPeriod,
                        barAggregation = barAggregation,
                        enabledLineActivities = enabledLineActivities,
                        weeklyAnalytics = weeklyAnalytics,
                        monthlyAnalytics = monthlyAnalytics,
                        yearlyAnalytics = yearlyAnalytics,
                        historyFilter = historyFilter,
                        historyUiState = historyUiState,
                        viewModel = viewModel,
                        onExportCsv = {
                            csvExportLauncher.launch("life_progress_${LocalDay.today().isoString}.csv")
                        },
                        onExportJson = {
                            jsonExportLauncher.launch("life_progress_backup_${LocalDay.today().isoString}.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                        }
                    )
                }
            }
        }

        // Subtle floating success micro-animation pill
        AnimatedVisibility(
            visible = saveFeedback != null && activeAnimationEvent == null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp)
        ) {
            saveFeedback?.let { event ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.primaryAccent,
                    border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("save_success_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(colors.deepAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = event.message,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Full-screen / centered Money Earning, Money Loss, Milestone & Reward Day Activation Overlay
        AnimatedVisibility(
            visible = activeAnimationEvent != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            activeAnimationEvent?.let { event ->
                EconomyAnimationOverlay(
                    event = event,
                    onDismiss = viewModel::dismissCurrentAnimationEvent,
                    onAcknowledgeRewardDay = viewModel::acknowledgeRewardActivation
                )
            }
        }
    }

    // Session Entry & Management Modal (supports both Live Timer and Manual Entry)
    activeActivitySheet?.let { activityType ->
        SessionManagementDialog(
            initialActivity = activityType,
            initialDate = selectedHomeDate,
            initialEditingSession = editingSession,
            allSessions = allSessions,
            settings = settings,
            validateSession = { act, date, start, end, editId ->
                viewModel.validateCandidateSession(act, date, start, end, editId)
            },
            onSaveSession = { act, date, start, end, concentration, existing ->
                viewModel.saveOrUpdateSession(act, date, start, end, concentration, existing)
            },
            onDeleteSession = { id ->
                viewModel.deleteSession(id)
            },
            onDismiss = { viewModel.closeActivitySheet() },
            activeTimer = activeTimer,
            onStartTimer = { act ->
                ensureNotificationPermissionThen { viewModel.startLiveSession(act) }
            },
            onStopTimer = viewModel::requestStopLiveSession,
            onCancelTimer = viewModel::cancelLiveSession,
            onSwitchToActivity = viewModel::openActivitySheet,
            isReadyToday = isReadyToday,
            onConfirmReady = viewModel::confirmDailyReady,
            onTogglePauseResume = viewModel::togglePauseResumeLiveSession
        )
    }

    // Long-press live timer confirmation dialog (with once-per-day Ready gate)
    pendingStartTimerActivity?.let { pendingStart ->
        StartLiveTimerConfirmDialog(
            activityType = pendingStart,
            settings = settings,
            activeTimer = activeTimer,
            isReadyToday = isReadyToday,
            onConfirmReady = viewModel::confirmDailyReady,
            onConfirmStart = {
                ensureNotificationPermissionThen {
                    viewModel.confirmStartFromDialog(pendingStart)
                }
            },
            onDismiss = viewModel::dismissStartTimerDialog
        )
    }

    // Context-aware long-press Stop confirmation dialog for the currently RUNNING activity
    pendingStopTimerActivity?.let { pendingStop ->
        StopLiveTimerConfirmDialog(
            activityType = pendingStop,
            settings = settings,
            onConfirmStopAndSave = { viewModel.confirmStopFromDialog(pendingStop) },
            onDismiss = viewModel::dismissStopTimerDialog
        )
    }

    // Study-only Concentration Level prompt when stopping a running Study live timer
    pendingStudyTimerStop?.let { pending ->
        StudyTimerConcentrationDialog(
            pending = pending,
            settings = settings,
            onConfirmSave = viewModel::confirmStopStudySession,
            onResumeTimer = viewModel::resumePendingStudyTimer,
            onDiscard = viewModel::cancelLiveSession
        )
    }

    // Existing Cloud Backup Discovery Dialog (after Google Sign-In or manual check)
    pendingBackupDiscovery?.let { discovery ->
        BackupDiscoveryDialog(
            discovery = discovery,
            timeFormat = settings.timeFormat,
            onRestoreLatest = { file -> viewModel.restoreCloudBackup(file) },
            onKeepCurrent = { viewModel.dismissBackupDiscovery() },
            onViewDetails = { file -> inspectingBackupFile = file }
        )
    }

    inspectingBackupFile?.let { file ->
        BackupDetailsDialog(
            file = file,
            timeFormat = settings.timeFormat,
            onDismiss = { inspectingBackupFile = null },
            onRestore = if (file.isRestorable) {
                {
                    inspectingBackupFile = null
                    viewModel.restoreCloudBackup(file)
                }
            } else null
        )
    }

    // Newer Cloud Backup Conflict Dialog
    pendingCloudConflict?.let { conflict ->
        CloudOverwriteConflictDialog(
            conflict = conflict,
            timeFormat = settings.timeFormat,
            onRestoreNewerCloud = { file -> viewModel.restoreCloudBackup(file) },
            onProceedUploadAnyway = viewModel::confirmOverwriteNewerCloudBackup,
            onDismiss = viewModel::dismissCloudConflict
        )
    }

    // AES-256-GCM Recovery Passphrase Setup / Unlock Dialog
    pendingPassphrasePrompt?.let { req ->
        RecoveryPassphraseDialog(
            request = req,
            onSubmit = viewModel::submitPassphrasePrompt,
            onDismiss = viewModel::dismissPassphrasePrompt
        )
    }

    // Local File Import Mode Dialog (Merge vs Replace)
    pendingImportContent?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingImportContent = null },
            title = { Text("Restore Backup") },
            text = {
                Text("Choose whether to merge imported sessions with your existing data or replace all current data and economy records.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackupContent(raw, replaceExisting = false)
                        pendingImportContent = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { pendingImportContent = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.restoreBackupContent(raw, replaceExisting = true)
                            pendingImportContent = null
                        },
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text("Replace All", color = colors.primaryText)
                    }
                }
            }
        )
    }
}

@Composable
private fun TopEconomyHeaderBar(
    userProfile: UserProfile,
    balance: Double,
    onOpenEconomy: () -> Unit,
    isTablet: Boolean,
    activeTimer: ActiveSessionTimer?,
    settings: AppSettings,
    onOpenTimerActivity: (ActivityType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val hPad = if (isTablet) 28.dp else 18.dp
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.deepAccent
                )
                if ((isTablet || activeTimer == null) && userProfile.hasName) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• ${userProfile.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeTimer?.let { timer ->
                    TopActiveTimerPill(
                        activeTimer = timer,
                        settings = settings,
                        onClick = { onOpenTimerActivity(timer.activityType) }
                    )
                }
                VirtualMoneyBalancePill(
                    balance = balance,
                    onClick = onOpenEconomy
                )
            }
        }
        HorizontalDivider(color = colors.border.copy(alpha = 0.7f), thickness = 1.dp)
    }
}

@Composable
private fun DestinationContent(
    destination: AppDestination,
    userProfile: UserProfile,
    googleAccount: GoogleAccountInfo,
    cloudBackupSettings: CloudBackupSettings,
    cloudBackups: List<CloudBackupFile>,
    backupOperationState: BackupOperationState,
    selectedHomeDate: LocalDay,
    dailySummary: com.example.model.DailySummary,
    economySnapshot: EconomySnapshot,
    filteredTransactions: List<TransactionEntity>,
    transactionCategoryFilter: TransactionCategory?,
    settings: AppSettings,
    activeTimer: ActiveSessionTimer?,
    openPausedSessionsCount: Int,
    socialReminderVibrateEnabled: Boolean,
    allSessionCount: Int,
    progressPeriod: com.example.model.ProgressPeriod,
    barAggregation: com.example.model.BarAggregation,
    enabledLineActivities: Set<ActivityType>,
    weeklyAnalytics: com.example.model.WeeklyAnalytics,
    monthlyAnalytics: com.example.model.MonthlyAnalytics,
    yearlyAnalytics: com.example.model.YearlyAnalytics,
    historyFilter: com.example.viewmodel.HistoryFilterState,
    historyUiState: com.example.viewmodel.HistoryUiState,
    viewModel: MainViewModel,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportBackup: () -> Unit
) {
    val context = LocalContext.current
    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(160))
        },
        label = "screen_transition"
    ) { target ->
        when (target) {
            AppDestination.HOME -> HomeScreen(
                selectedDate = selectedHomeDate,
                dailySummary = dailySummary,
                economySnapshot = economySnapshot,
                settings = settings,
                userProfile = userProfile,
                onSelectDate = viewModel::selectHomeDate,
                onShiftDate = viewModel::shiftHomeDate,
                onJumpToday = viewModel::jumpHomeToToday,
                onActivityClick = viewModel::openActivitySheet,
                onOpenEconomy = { viewModel.selectDestination(AppDestination.ECONOMY) },
                onOpenRewards = { viewModel.selectDestination(AppDestination.REWARDS) },
                activeTimer = activeTimer,
                onStopTimer = viewModel::requestStopLiveSession,
                onActivityLongClick = viewModel::requestStartTimerDialog,
                onTogglePauseResumeTimer = viewModel::togglePauseResumeLiveSession,
                openPausedSessionsCount = openPausedSessionsCount
            )

            AppDestination.PROGRESS -> ProgressScreen(
                period = progressPeriod,
                barAggregation = barAggregation,
                enabledLineActivities = enabledLineActivities,
                weeklyAnalytics = weeklyAnalytics,
                monthlyAnalytics = monthlyAnalytics,
                yearlyAnalytics = yearlyAnalytics,
                settings = settings,
                onSelectPeriod = viewModel::selectProgressPeriod,
                onShiftPeriod = viewModel::shiftProgressPeriod,
                onResetToToday = viewModel::resetProgressToToday,
                onSelectBarAggregation = viewModel::selectBarAggregation,
                onToggleLineActivity = viewModel::toggleLineActivity
            )

            AppDestination.REWARDS -> RewardStoreScreen(
                snapshot = economySnapshot,
                onClaimRewardForDate = viewModel::claimRewardForDate,
                onActivateExemption = viewModel::activateSocialMediaExemption
            )

            AppDestination.ECONOMY -> DisciplineEconomyScreen(
                snapshot = economySnapshot,
                transactions = filteredTransactions,
                selectedCategory = transactionCategoryFilter,
                settings = settings,
                onSelectCategory = viewModel::selectTransactionCategoryFilter,
                onOpenRewardStore = { viewModel.selectDestination(AppDestination.REWARDS) },
                onLogStudy = { viewModel.openActivitySheet(ActivityType.STUDY) },
                onBack = { viewModel.selectDestination(AppDestination.HOME) }
            )

            AppDestination.HISTORY -> HistoryScreen(
                filterState = historyFilter,
                uiState = historyUiState,
                settings = settings,
                onActivityFilterChange = viewModel::updateHistoryActivityFilter,
                onRangeFilterChange = viewModel::updateHistoryRangeFilter,
                onAnchorDayChange = viewModel::updateHistoryAnchorDay,
                onSearchQueryChange = viewModel::updateHistorySearchQuery,
                onEditSession = viewModel::openEditSession,
                onDeleteSession = viewModel::deleteSession
            )

            AppDestination.SETTINGS -> SettingsScreen(
                settings = settings,
                userProfile = userProfile,
                googleAccount = googleAccount,
                cloudBackupSettings = cloudBackupSettings,
                discoveredBackupCount = cloudBackups.size,
                backupOperationState = backupOperationState,
                totalSessionCount = allSessionCount,
                onUpdateProfile = { name, aim -> viewModel.saveUserProfile(name, aim) },
                onConnectGoogleDrive = {
                    viewModel.startGoogleDriveConnect(
                        fromOnboarding = false,
                        activityContext = context,
                        forceAccountSelection = googleAccount.isConnected
                    )
                },
                onDisconnectGoogleDrive = viewModel::disconnectGoogleAccount,
                onBackupNow = { viewModel.triggerManualCloudBackup() },
                onRestoreFromDrive = { viewModel.refreshCloudBackups(showDiscoveryDialogIfFound = true) },
                onViewBackupHistory = { viewModel.selectDestination(AppDestination.BACKUP_HISTORY) },
                onUpdateAutoBackupSchedule = viewModel::updateAutoBackupSchedule,
                onToggleBackupEncryption = viewModel::setBackupEncryptionEnabled,
                onConfigurePassphrase = viewModel::openConfigurePassphraseDialog,
                onSelectDriveStorageLocation = viewModel::setDriveStorageLocation,
                onUpdateTheme = viewModel::updateTheme,
                onUpdateTimeFormat = viewModel::updateTimeFormat,
                onUpdateWeekStartDay = viewModel::updateWeekStartDay,
                onUpdateActivityConfig = viewModel::updateActivityConfig,
                onResetActivityConfigs = viewModel::resetActivityConfigs,
                onUpdateEconomyConfig = viewModel::updateEconomyConfig,
                onExportCsv = onExportCsv,
                onExportJson = onExportJson,
                onImportBackup = onImportBackup,
                onClearAllData = viewModel::clearAllData,
                socialReminderVibrateEnabled = socialReminderVibrateEnabled,
                onToggleSocialReminderVibrate = viewModel::setSocialReminderVibrateEnabled
            )

            AppDestination.BACKUP_HISTORY -> BackupHistoryScreen(
                googleAccount = googleAccount,
                cloudSettings = cloudBackupSettings,
                backups = cloudBackups,
                operationState = backupOperationState,
                localSessionCount = allSessionCount,
                timeFormat = settings.timeFormat,
                onRefresh = { viewModel.refreshCloudBackups(showDiscoveryDialogIfFound = false) },
                onBackupNow = { viewModel.triggerManualCloudBackup() },
                onRestoreBackup = { file -> viewModel.restoreCloudBackup(file) },
                onDeleteBackup = viewModel::deleteCloudBackup,
                onUpdateRetention = viewModel::updateRetentionPolicy,
                onBack = { viewModel.selectDestination(AppDestination.SETTINGS) }
            )
        }
    }
}
