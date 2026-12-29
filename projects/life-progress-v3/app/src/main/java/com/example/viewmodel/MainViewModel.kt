package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupRepository
import com.example.backup.BackupRunOutcome
import com.example.backup.GoogleAuthOutcome
import com.example.backup.RestoreRunOutcome
import com.example.data.AppDatabase
import com.example.data.LiveTimerSessionEntity
import com.example.data.RewardBenefitEntity
import com.example.data.RewardClaimEntity
import com.example.data.RewardCycleEntity
import com.example.data.RewardReservationEntity
import com.example.data.SessionEntity
import com.example.data.SessionRepository
import com.example.data.SettingsDataStore
import com.example.data.StudyChallengeEntity
import com.example.data.TransactionEntity
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.timer.LiveTimerCoordinator
import com.example.timer.LiveTimerForegroundService
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityIconKey
import com.example.model.ActivityType
import com.example.model.AppDestination
import com.example.model.AppSettings
import com.example.model.BackupConflictInfo
import com.example.model.BackupDiscoveryResult
import com.example.model.BackupFrequency
import com.example.model.BackupOperationState
import com.example.model.BackupTriggerType
import com.example.model.BarAggregation
import com.example.model.CloudBackupFile
import com.example.model.CloudBackupSettings
import com.example.model.ConcentrationLevel
import com.example.model.DailySummary
import com.example.model.DriveStorageLocation
import com.example.model.EconomyAnimationEvent
import com.example.model.EconomyConfig
import com.example.model.EconomySnapshot
import com.example.model.GoogleAccountInfo
import com.example.model.HistoryDayGroup
import com.example.model.HistoryRangeFilter
import com.example.model.LocalDay
import com.example.model.MonthlyAnalytics
import com.example.model.PendingStudyTimerStop
import com.example.model.ProgressPeriod
import com.example.model.SessionTimerUtils
import com.example.model.SessionValidationResult
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.model.TransactionCategory
import com.example.model.UserProfile
import com.example.model.WeekStartDay
import com.example.model.WeeklyAnalytics
import com.example.model.YearlyAnalytics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryFilterState(
    val activityFilter: ActivityType? = null,
    val rangeFilter: HistoryRangeFilter = HistoryRangeFilter.ALL,
    val anchorDay: LocalDay = LocalDay.today(),
    val searchQuery: String = ""
)

data class HistoryUiState(
    val groups: List<HistoryDayGroup> = emptyList(),
    val totalFilteredMinutes: Int = 0,
    val totalSessionCount: Int = 0
)

data class SaveFeedbackEvent(
    val id: Long,
    val message: String
)

enum class PassphrasePromptMode {
    CREATE_FOR_BACKUP,
    UNLOCK_FOR_RESTORE,
    CONFIGURE_IN_SETTINGS
}

data class PassphrasePromptRequest(
    val mode: PassphrasePromptMode,
    val message: String,
    val targetFile: CloudBackupFile? = null,
    val forceOverwriteOnBackup: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsDataStore = SettingsDataStore(application)
    private val liveTimerCoordinator = LiveTimerCoordinator(
        dao = database.liveTimerSessionDao(),
        settingsDataStore = settingsDataStore,
        sessionDao = database.sessionDao(),
        database = database
    )
    private val repository: SessionRepository = SessionRepository(
        sessionDao = database.sessionDao(),
        economyDao = database.economyDao(),
        settingsDataStore = settingsDataStore,
        liveTimerCoordinator = liveTimerCoordinator
    )
    private val backupRepository: BackupRepository = BackupRepository.create(
        context = application,
        database = database,
        sessionRepository = repository,
        settingsDataStore = settingsDataStore
    )

    val allSessions: StateFlow<List<SessionEntity>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    // User profile & first-launch onboarding state
    val userProfile: StateFlow<UserProfile> = settingsDataStore.userProfileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserProfile()
        )

    val isProfileLoaded: StateFlow<Boolean> = settingsDataStore.userProfileFlow
        .map { true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    // Google Drive account & cloud backup state
    val googleAccount: StateFlow<GoogleAccountInfo> = backupRepository.googleAccount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GoogleAccountInfo()
        )

    val cloudBackupSettings: StateFlow<CloudBackupSettings> = backupRepository.cloudBackupSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CloudBackupSettings()
        )

    private val _cloudBackups = MutableStateFlow<List<CloudBackupFile>>(emptyList())
    val cloudBackups: StateFlow<List<CloudBackupFile>> = _cloudBackups.asStateFlow()

    private val _backupOperationState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupOperationState: StateFlow<BackupOperationState> = _backupOperationState.asStateFlow()

    private val _pendingAuthResolution = MutableStateFlow<PendingIntent?>(null)
    val pendingAuthResolution: StateFlow<PendingIntent?> = _pendingAuthResolution.asStateFlow()

    private val _pendingBackupDiscovery = MutableStateFlow<BackupDiscoveryResult?>(null)
    val pendingBackupDiscovery: StateFlow<BackupDiscoveryResult?> = _pendingBackupDiscovery.asStateFlow()

    private val _pendingCloudConflict = MutableStateFlow<BackupConflictInfo?>(null)
    val pendingCloudConflict: StateFlow<BackupConflictInfo?> = _pendingCloudConflict.asStateFlow()

    private val _pendingPassphrasePrompt = MutableStateFlow<PassphrasePromptRequest?>(null)
    val pendingPassphrasePrompt: StateFlow<PassphrasePromptRequest?> = _pendingPassphrasePrompt.asStateFlow()

    private var pendingAuthStorageLocation: DriveStorageLocation? = null
    private var pendingAuthFromOnboarding: Boolean = false

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val allChallenges: StateFlow<List<StudyChallengeEntity>> = repository.challenges
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val allRewardClaims: StateFlow<List<RewardClaimEntity>> = repository.rewardClaims
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val allRewardReservations: StateFlow<List<RewardReservationEntity>> = repository.rewardReservations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val allRewardBenefits: StateFlow<List<RewardBenefitEntity>> = repository.rewardBenefits
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val allRewardCycles: StateFlow<List<RewardCycleEntity>> = repository.rewardCycles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _selectedHomeDate = MutableStateFlow(LocalDay.today())
    val selectedHomeDate: StateFlow<LocalDay> = _selectedHomeDate.asStateFlow()

    private val _clockTickMillis = MutableStateFlow(System.currentTimeMillis())
    val clockTickMillis: StateFlow<Long> = _clockTickMillis.asStateFlow()

    val openLiveTimerSessions: StateFlow<List<LiveTimerSessionEntity>> = repository.openLiveTimerSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeTimer: StateFlow<ActiveSessionTimer?> = repository.activeTimer
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val readyConfirmedDateIso: StateFlow<String?> = repository.readyConfirmedDateIso
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val isReadyToday: StateFlow<Boolean> = combine(
        readyConfirmedDateIso,
        _clockTickMillis
    ) { savedIso, nowMs ->
        val todayIso = LocalDay.fromEpochMillis(nowMs).isoString
        savedIso == todayIso
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false
    )

    private val _pendingStartTimerActivity = MutableStateFlow<ActivityType?>(null)
    val pendingStartTimerActivity: StateFlow<ActivityType?> = _pendingStartTimerActivity.asStateFlow()

    private val _pendingStopTimerActivity = MutableStateFlow<ActivityType?>(null)
    val pendingStopTimerActivity: StateFlow<ActivityType?> = _pendingStopTimerActivity.asStateFlow()

    val notificationLiveTimerSessions: StateFlow<List<LiveTimerSessionEntity>> =
        repository.notificationLiveTimerSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val socialReminderVibrateEnabled: StateFlow<Boolean> =
        settingsDataStore.socialReminderVibrateFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    private val _pendingStudyTimerStop = MutableStateFlow<PendingStudyTimerStop?>(null)
    val pendingStudyTimerStop: StateFlow<PendingStudyTimerStop?> = _pendingStudyTimerStop.asStateFlow()

    // Session management sheet state
    private val _activeActivitySheet = MutableStateFlow<ActivityType?>(null)
    val activeActivitySheet: StateFlow<ActivityType?> = _activeActivitySheet.asStateFlow()

    private val _editingSession = MutableStateFlow<SessionEntity?>(null)
    val editingSession: StateFlow<SessionEntity?> = _editingSession.asStateFlow()

    // Progress screen state
    private val _progressPeriod = MutableStateFlow(ProgressPeriod.WEEK)
    val progressPeriod: StateFlow<ProgressPeriod> = _progressPeriod.asStateFlow()

    private val _progressAnchorDate = MutableStateFlow(LocalDay.today())
    val progressAnchorDate: StateFlow<LocalDay> = _progressAnchorDate.asStateFlow()

    private val _barAggregation = MutableStateFlow(BarAggregation.DAILY)
    val barAggregation: StateFlow<BarAggregation> = _barAggregation.asStateFlow()

    private val _enabledLineActivities = MutableStateFlow(ActivityType.entries.toSet())
    val enabledLineActivities: StateFlow<Set<ActivityType>> = _enabledLineActivities.asStateFlow()

    // History screen state
    private val _historyFilter = MutableStateFlow(HistoryFilterState())
    val historyFilter: StateFlow<HistoryFilterState> = _historyFilter.asStateFlow()

    // Economy transaction category filter
    private val _transactionCategoryFilter = MutableStateFlow<TransactionCategory?>(null)
    val transactionCategoryFilter: StateFlow<TransactionCategory?> = _transactionCategoryFilter.asStateFlow()

    // Save success micro-animation feedback
    private val _saveFeedback = MutableStateFlow<SaveFeedbackEvent?>(null)
    val saveFeedback: StateFlow<SaveFeedbackEvent?> = _saveFeedback.asStateFlow()

    // Queue of full-screen / centered Money Earning, Money Loss, and Milestone Achievement animations
    private val _animationQueue = MutableStateFlow<List<EconomyAnimationEvent>>(emptyList())
    val activeAnimationEvent: StateFlow<EconomyAnimationEvent?> = _animationQueue
        .combine(_saveFeedback) { queue, _ -> queue.firstOrNull() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val initialEconomySnapshot = DisciplineEconomyEngine.reconcile(
        sessions = emptyList(),
        existingTransactions = emptyList(),
        existingChallenges = emptyList(),
        existingClaims = emptyList(),
        config = EconomyConfig(),
        emitAnimations = false
    ).snapshot

    private data class CoreEconomyInputs(
        val sessions: List<SessionEntity>,
        val transactions: List<TransactionEntity>,
        val challenges: List<StudyChallengeEntity>,
        val claims: List<RewardClaimEntity>
    )

    private data class RewardScheduleInputs(
        val reservations: List<RewardReservationEntity>,
        val benefits: List<RewardBenefitEntity>,
        val cycles: List<RewardCycleEntity>,
        val appSettings: AppSettings
    )

    // Live reactive Discipline Economy Snapshot combining persisted Room entities & settings
    val economySnapshot: StateFlow<EconomySnapshot> = combine(
        combine(allSessions, allTransactions, allChallenges, allRewardClaims) { s, t, ch, cl ->
            CoreEconomyInputs(s, t, ch, cl)
        },
        combine(allRewardReservations, allRewardBenefits, allRewardCycles, settings) { res, ben, cyc, st ->
            RewardScheduleInputs(res, ben, cyc, st)
        }
    ) { core, sched ->
        DisciplineEconomyEngine.reconcile(
            sessions = core.sessions,
            existingTransactions = core.transactions,
            existingChallenges = core.challenges,
            existingClaims = core.claims,
            config = sched.appSettings.economyConfig,
            emitAnimations = false,
            existingReservations = sched.reservations,
            existingBenefits = sched.benefits,
            existingCycles = sched.cycles
        ).snapshot
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialEconomySnapshot
    )

    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        transactionCategoryFilter
    ) { txs, filter ->
        if (filter == null) txs else txs.filter { it.type == filter.storageKey }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val dailySummary: StateFlow<DailySummary> = combine(
        allSessions,
        openLiveTimerSessions,
        selectedHomeDate,
        _clockTickMillis
    ) { sessions, openLive, day, nowMs ->
        TimeCalculationEngine.computeDailySummary(
            day = day,
            allSessions = sessions,
            openLiveSessions = openLive,
            nowMillis = nowMs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimeCalculationEngine.computeDailySummary(
            day = LocalDay.today(),
            allSessions = emptyList(),
            openLiveSessions = emptyList(),
            nowMillis = System.currentTimeMillis()
        )
    )

    val weeklyAnalytics: StateFlow<WeeklyAnalytics> = combine(
        allSessions,
        progressAnchorDate,
        settings
    ) { sessions, anchor, appSettings ->
        TimeCalculationEngine.computeWeeklyAnalytics(
            anchorDay = anchor,
            weekStartDay = appSettings.weekStartDay,
            allSessions = sessions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimeCalculationEngine.computeWeeklyAnalytics(
            anchorDay = LocalDay.today(),
            weekStartDay = WeekStartDay.MONDAY,
            allSessions = emptyList()
        )
    )

    val monthlyAnalytics: StateFlow<MonthlyAnalytics> = combine(
        allSessions,
        progressAnchorDate,
        settings
    ) { sessions, anchor, appSettings ->
        TimeCalculationEngine.computeMonthlyAnalytics(
            year = anchor.year,
            month = anchor.month,
            weekStartDay = appSettings.weekStartDay,
            allSessions = sessions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimeCalculationEngine.computeMonthlyAnalytics(
            year = LocalDay.today().year,
            month = LocalDay.today().month,
            weekStartDay = WeekStartDay.MONDAY,
            allSessions = emptyList()
        )
    )

    val yearlyAnalytics: StateFlow<YearlyAnalytics> = combine(
        allSessions,
        progressAnchorDate
    ) { sessions, anchor ->
        TimeCalculationEngine.computeYearlyAnalytics(
            year = anchor.year,
            allSessions = sessions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimeCalculationEngine.computeYearlyAnalytics(
            year = LocalDay.today().year,
            allSessions = emptyList()
        )
    )

    val historyUiState: StateFlow<HistoryUiState> = combine(
        allSessions,
        historyFilter,
        settings
    ) { sessions, filter, appSettings ->
        val (groups, totalMin) = TimeCalculationEngine.filterAndGroupHistory(
            sessions = sessions,
            selectedActivity = filter.activityFilter,
            rangeFilter = filter.rangeFilter,
            anchorDay = filter.anchorDay,
            weekStartDay = appSettings.weekStartDay,
            searchQuery = filter.searchQuery,
            activityDisplayName = { appSettings.configFor(it).displayName }
        )
        HistoryUiState(
            groups = groups,
            totalFilteredMinutes = totalMin,
            totalSessionCount = groups.sumOf { it.sessions.size }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    init {
        viewModelScope.launch {
            repository.migrateLegacyTimerIfNeeded()
            val active = liveTimerCoordinator.getCurrentActiveEntity()
            if (active != null && active.statusEnum().isActive) {
                LiveTimerForegroundService.startOrSync(getApplication())
            }
            val initResult = repository.reconcileEconomy(emitAnimations = true)
            val activationEvents = initResult.triggeredEvents
                .filterIsInstance<EconomyAnimationEvent.RewardDayActivated>()
            if (activationEvents.isNotEmpty()) {
                enqueueAnimations(activationEvents)
            }
        }
        // Lightweight minute-aligned clock & midnight-rollover ticker (no wake lock, pauses when ViewModel clears)
        viewModelScope.launch {
            var lastDay = LocalDay.today()
            while (true) {
                val nowMs = System.currentTimeMillis()
                val currentDay = LocalDay.fromEpochMillis(nowMs)
                if (currentDay != lastDay) {
                    if (_selectedHomeDate.value == lastDay) {
                        _selectedHomeDate.value = currentDay
                    }
                    lastDay = currentDay
                }
                _clockTickMillis.value = nowMs
                val isRunning = activeTimer.value?.isRunning == true
                val msToNextMinute = (60_000L - (nowMs % 60_000L)).coerceIn(1_000L, 60_000L)
                delay(if (isRunning) minOf(msToNextMinute, 10_000L) else msToNextMinute)
            }
        }
    }

    @Volatile
    private var lastObservedCalendarDay: LocalDay = LocalDay.today()

    fun refreshClockAndTimers() {
        val nowMs = System.currentTimeMillis()
        val currentDay = LocalDay.fromEpochMillis(nowMs)
        val previousToday = lastObservedCalendarDay
        if (currentDay != previousToday) {
            if (_selectedHomeDate.value == previousToday) {
                _selectedHomeDate.value = currentDay
            }
            lastObservedCalendarDay = currentDay
        }
        _clockTickMillis.value = nowMs
        viewModelScope.launch {
            val active = liveTimerCoordinator.getCurrentActiveEntity()
            if (active != null && active.statusEnum().isActive) {
                LiveTimerForegroundService.startOrSync(getApplication())
            }
        }
    }

    // --- Onboarding & User Profile ---

    fun saveUserProfile(
        name: String,
        primaryAim: String,
        markOnboardingComplete: Boolean? = null
    ) {
        val nameErr = UserProfile.validateName(name)
        if (nameErr != null) {
            emitFeedback(nameErr)
            return
        }
        val aimErr = UserProfile.validateAim(primaryAim)
        if (aimErr != null) {
            emitFeedback(aimErr)
            return
        }
        viewModelScope.launch {
            settingsDataStore.saveUserProfile(name, primaryAim, markOnboardingComplete)
            if (markOnboardingComplete != true) {
                emitFeedback("Profile updated")
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsDataStore.completeOnboarding()
        }
    }

    // --- Google Drive Authentication & Discovery ---

    fun startGoogleDriveConnect(
        fromOnboarding: Boolean = false,
        storageLocation: DriveStorageLocation? = null,
        activityContext: Context? = null,
        forceAccountSelection: Boolean = false
    ) {
        pendingAuthFromOnboarding = fromOnboarding
        pendingAuthStorageLocation = storageLocation
        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Running("Connecting to Google Drive...")
            when (val outcome = backupRepository.startGoogleSignIn(
                storageLocation = storageLocation,
                activityContext = activityContext,
                forceAccountSelection = forceAccountSelection
            )) {
                is GoogleAuthOutcome.Authorized -> {
                    onGoogleAuthorized(outcome.accessToken, outcome.account)
                }
                is GoogleAuthOutcome.ResolutionRequired -> {
                    _pendingAuthResolution.value = outcome.pendingIntent
                }
                is GoogleAuthOutcome.Error -> {
                    _backupOperationState.value = if (outcome.isCancelled) {
                        BackupOperationState.Idle
                    } else {
                        BackupOperationState.Error(
                            message = outcome.message,
                            isOffline = outcome.isOffline,
                            isConfigurationMissing = outcome.isConfigurationMissing
                        )
                    }
                    if (!outcome.isCancelled) emitFeedback(outcome.message)
                }
            }
        }
    }

    fun consumePendingAuthResolution() {
        _pendingAuthResolution.value = null
    }

    fun onGoogleAuthActivityResult(resultCode: Int, data: Intent?) {
        viewModelScope.launch {
            if (resultCode != Activity.RESULT_OK && data == null) {
                _backupOperationState.value = BackupOperationState.Idle
                emitFeedback("Google Drive sign-in cancelled")
                return@launch
            }
            _backupOperationState.value = BackupOperationState.Running("Verifying Google account...")
            when (val outcome = backupRepository.completeGoogleSignIn(data, pendingAuthStorageLocation)) {
                is GoogleAuthOutcome.Authorized -> {
                    onGoogleAuthorized(outcome.accessToken, outcome.account)
                }
                is GoogleAuthOutcome.ResolutionRequired -> {
                    _pendingAuthResolution.value = outcome.pendingIntent
                }
                is GoogleAuthOutcome.Error -> {
                    _backupOperationState.value = if (outcome.isCancelled) {
                        BackupOperationState.Idle
                    } else {
                        BackupOperationState.Error(
                            message = outcome.message,
                            isOffline = outcome.isOffline,
                            isConfigurationMissing = outcome.isConfigurationMissing
                        )
                    }
                    if (!outcome.isCancelled) emitFeedback(outcome.message)
                }
            }
        }
    }

    private suspend fun onGoogleAuthorized(accessToken: String, account: GoogleAccountInfo) {
        _backupOperationState.value = BackupOperationState.Running("Checking for existing backups...")
        val discovery = backupRepository.discoverCloudBackups(explicitAccessToken = accessToken)
        discovery.fold(
            onSuccess = { result ->
                _cloudBackups.value = result.backups
                if (result.hasValidBackup) {
                    _pendingBackupDiscovery.value = result
                    _backupOperationState.value = BackupOperationState.Success(
                        "Connected to ${account.email ?: "Google Drive"} • Backup found"
                    )
                } else {
                    _backupOperationState.value = BackupOperationState.Success(
                        "Connected to ${account.email ?: "Google Drive"}"
                    )
                    emitFeedback("Google Drive connected")
                    if (pendingAuthFromOnboarding) {
                        settingsDataStore.completeOnboarding()
                    }
                }
            },
            onFailure = { err ->
                _backupOperationState.value = BackupOperationState.Success(
                    "Connected to ${account.email ?: "Google Drive"}"
                )
                emitFeedback(err.message ?: "Connected to Google Drive")
                if (pendingAuthFromOnboarding) {
                    settingsDataStore.completeOnboarding()
                }
            }
        )
    }

    fun dismissBackupDiscovery(completeOnboardingIfPending: Boolean = false) {
        _pendingBackupDiscovery.value = null
        if (completeOnboardingIfPending) {
            completeOnboarding()
        }
    }

    fun refreshCloudBackups(showDiscoveryDialogIfFound: Boolean = false) {
        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Running("Scanning Google Drive backups...")
            val result = backupRepository.discoverCloudBackups()
            result.fold(
                onSuccess = { discovery ->
                    _cloudBackups.value = discovery.backups
                    _backupOperationState.value = BackupOperationState.Idle
                    if (showDiscoveryDialogIfFound) {
                        if (discovery.hasValidBackup) {
                            _pendingBackupDiscovery.value = discovery
                        } else {
                            emitFeedback("No cloud backups found on this Google account yet")
                        }
                    }
                },
                onFailure = { err ->
                    val needsReauth = err is com.example.backup.ReauthRequiredException ||
                        (err is com.example.backup.DriveApiException && err.isUnauthorized)
                    _backupOperationState.value = BackupOperationState.Error(
                        message = err.message ?: "Unable to fetch Google Drive backups.",
                        needsReauth = needsReauth,
                        isOffline = err is com.example.backup.DriveApiException.NetworkError
                    )
                    emitFeedback(err.message ?: "Could not load backups")
                }
            )
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            backupRepository.disconnectGoogleAccount()
            _cloudBackups.value = emptyList()
            _pendingBackupDiscovery.value = null
            _pendingCloudConflict.value = null
            _backupOperationState.value = BackupOperationState.Idle
            emitFeedback("Google Drive disconnected. Local data was kept intact.")
        }
    }

    // --- Manual Backup, Restore, Delete, Conflict & Passphrase ---

    fun triggerManualCloudBackup(
        forceOverwriteNewerCloud: Boolean = false,
        explicitPassphrase: String? = null
    ) {
        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Running("Starting backup...", 0.05f)
            val outcome = backupRepository.performBackup(
                triggerType = BackupTriggerType.MANUAL,
                explicitPassphrase = explicitPassphrase,
                forceOverwriteNewerCloud = forceOverwriteNewerCloud,
                onProgress = { stage, fraction ->
                    _backupOperationState.value = BackupOperationState.Running(stage, fraction)
                }
            )
            when (outcome) {
                is BackupRunOutcome.Success -> {
                    val prunedNote = if (outcome.prunedOldCount > 0) {
                        " (${outcome.prunedOldCount} older snapshot${if (outcome.prunedOldCount == 1) "" else "s"} cleaned up)"
                    } else ""
                    _backupOperationState.value = BackupOperationState.Success(
                        "Backed up to Google Drive$prunedNote"
                    )
                    emitFeedback("Google Drive backup completed")
                    // Refresh list silently
                    backupRepository.discoverCloudBackups().onSuccess {
                        _cloudBackups.value = it.backups
                    }
                }
                is BackupRunOutcome.ConflictDetected -> {
                    _backupOperationState.value = BackupOperationState.Idle
                    _pendingCloudConflict.value = outcome.conflict
                }
                is BackupRunOutcome.NeedsReauth -> {
                    _backupOperationState.value = BackupOperationState.Error(
                        message = outcome.message,
                        needsReauth = true
                    )
                    emitFeedback(outcome.message)
                }
                is BackupRunOutcome.PassphraseRequired -> {
                    _backupOperationState.value = BackupOperationState.Idle
                    _pendingPassphrasePrompt.value = PassphrasePromptRequest(
                        mode = PassphrasePromptMode.CREATE_FOR_BACKUP,
                        message = outcome.message,
                        forceOverwriteOnBackup = forceOverwriteNewerCloud
                    )
                }
                is BackupRunOutcome.Error -> {
                    _backupOperationState.value = BackupOperationState.Error(
                        message = outcome.message,
                        isOffline = outcome.isOffline
                    )
                    emitFeedback(outcome.message)
                }
            }
        }
    }

    fun confirmOverwriteNewerCloudBackup() {
        _pendingCloudConflict.value = null
        triggerManualCloudBackup(forceOverwriteNewerCloud = true)
    }

    fun dismissCloudConflict() {
        _pendingCloudConflict.value = null
    }

    fun restoreCloudBackup(
        file: CloudBackupFile,
        explicitPassphrase: String? = null,
        completeOnboardingAfter: Boolean = false
    ) {
        viewModelScope.launch {
            _pendingBackupDiscovery.value = null
            _pendingCloudConflict.value = null
            _backupOperationState.value = BackupOperationState.Running("Downloading backup...", 0.05f)
            val outcome = backupRepository.restoreFromCloudBackup(
                file = file,
                explicitPassphrase = explicitPassphrase,
                onProgress = { stage, fraction ->
                    _backupOperationState.value = BackupOperationState.Running(stage, fraction)
                }
            )
            when (outcome) {
                is RestoreRunOutcome.Success -> {
                    val summary = outcome.summary
                    if (completeOnboardingAfter || !userProfile.value.onboardingCompleted) {
                        settingsDataStore.completeOnboarding()
                    }
                    _backupOperationState.value = BackupOperationState.Success(
                        "Restored ${summary.sessionsRestored} session${if (summary.sessionsRestored == 1) "" else "s"} & all records"
                    )
                    emitFeedback("Restored ${summary.sessionsRestored} sessions from Google Drive")
                }
                is RestoreRunOutcome.NeedsReauth -> {
                    _backupOperationState.value = BackupOperationState.Error(
                        message = outcome.message,
                        needsReauth = true
                    )
                    emitFeedback(outcome.message)
                }
                is RestoreRunOutcome.PassphraseRequired -> {
                    _backupOperationState.value = BackupOperationState.Idle
                    _pendingPassphrasePrompt.value = PassphrasePromptRequest(
                        mode = PassphrasePromptMode.UNLOCK_FOR_RESTORE,
                        message = outcome.message,
                        targetFile = outcome.file
                    )
                }
                is RestoreRunOutcome.Error -> {
                    _backupOperationState.value = BackupOperationState.Error(
                        message = outcome.message,
                        isOffline = outcome.isOffline
                    )
                    emitFeedback(outcome.message)
                }
            }
        }
    }

    fun deleteCloudBackup(file: CloudBackupFile) {
        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Running("Deleting backup from Google Drive...")
            val result = backupRepository.deleteCloudBackup(file, _cloudBackups.value)
            result.fold(
                onSuccess = {
                    _cloudBackups.value = _cloudBackups.value.filterNot { it.fileId == file.fileId }
                    _backupOperationState.value = BackupOperationState.Success("Backup deleted from Google Drive")
                    emitFeedback("Backup deleted")
                },
                onFailure = { err ->
                    _backupOperationState.value = BackupOperationState.Error(
                        message = err.message ?: "Unable to delete backup."
                    )
                    emitFeedback(err.message ?: "Could not delete backup")
                }
            )
        }
    }

    fun openConfigurePassphraseDialog() {
        _pendingPassphrasePrompt.value = PassphrasePromptRequest(
            mode = PassphrasePromptMode.CONFIGURE_IN_SETTINGS,
            message = "Your recovery passphrase encrypts cloud backups with AES-256-GCM before upload. Remember it to restore on another device."
        )
    }

    fun submitPassphrasePrompt(passphrase: String, saveInKeyStore: Boolean) {
        val req = _pendingPassphrasePrompt.value ?: return
        _pendingPassphrasePrompt.value = null
        viewModelScope.launch {
            if (saveInKeyStore || req.mode == PassphrasePromptMode.CONFIGURE_IN_SETTINGS) {
                val saved = backupRepository.saveRecoveryPassphrase(passphrase)
                if (saved.isFailure) {
                    emitFeedback(saved.exceptionOrNull()?.message ?: "Invalid passphrase")
                    return@launch
                }
            }
            when (req.mode) {
                PassphrasePromptMode.CREATE_FOR_BACKUP -> {
                    triggerManualCloudBackup(
                        forceOverwriteNewerCloud = req.forceOverwriteOnBackup,
                        explicitPassphrase = passphrase
                    )
                }
                PassphrasePromptMode.UNLOCK_FOR_RESTORE -> {
                    val file = req.targetFile ?: return@launch
                    restoreCloudBackup(file = file, explicitPassphrase = passphrase)
                }
                PassphrasePromptMode.CONFIGURE_IN_SETTINGS -> {
                    emitFeedback("Recovery passphrase saved securely in Android Keystore")
                }
            }
        }
    }

    fun dismissPassphrasePrompt() {
        _pendingPassphrasePrompt.value = null
    }

    fun clearSavedRecoveryPassphrase() {
        viewModelScope.launch {
            backupRepository.clearRecoveryPassphrase()
            emitFeedback("Saved recovery passphrase removed from this device")
        }
    }

    fun setBackupEncryptionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            backupRepository.setEncryptionEnabled(enabled)
            emitFeedback(
                if (enabled) "End-to-end AES-256-GCM backup encryption enabled"
                else "Cloud backup encryption disabled"
            )
        }
    }

    fun updateAutoBackupSchedule(
        enabled: Boolean,
        frequency: BackupFrequency,
        hour: Int,
        minute: Int,
        weeklyDayOfWeek: Int,
        monthlyDayOfMonth: Int,
        wifiOnly: Boolean
    ) {
        viewModelScope.launch {
            backupRepository.updateAutoBackupSchedule(
                autoBackupEnabled = enabled,
                frequency = frequency,
                hour = hour,
                minute = minute,
                weeklyDayOfWeek = weeklyDayOfWeek,
                monthlyDayOfMonth = monthlyDayOfMonth,
                wifiOnly = wifiOnly
            )
            emitFeedback(
                if (enabled) "Automatic backup schedule updated"
                else "Automatic backups paused (existing cloud backups kept)"
            )
        }
    }

    fun updateRetentionPolicy(daily: Int, weekly: Int, monthly: Int) {
        viewModelScope.launch {
            backupRepository.updateRetentionPolicy(daily, weekly, monthly)
            emitFeedback("Backup retention policy saved")
        }
    }

    fun setDriveStorageLocation(location: DriveStorageLocation) {
        viewModelScope.launch {
            backupRepository.setDriveStorageLocation(location)
            if (googleAccount.value.isConnected) {
                // Re-authorize if switching to visible folder so drive.file scope is granted cleanly
                startGoogleDriveConnect(fromOnboarding = false, storageLocation = location)
            }
        }
    }

    fun clearBackupOperationBanner() {
        if (_backupOperationState.value !is BackupOperationState.Running) {
            _backupOperationState.value = BackupOperationState.Idle
        }
    }

    // --- Navigation & Core App Actions ---

    fun selectDestination(destination: AppDestination) {
        _currentDestination.value = destination
        if (destination == AppDestination.BACKUP_HISTORY && googleAccount.value.isConnected) {
            refreshCloudBackups(showDiscoveryDialogIfFound = false)
        }
    }

    fun selectHomeDate(day: LocalDay) {
        _selectedHomeDate.value = day
    }

    fun shiftHomeDate(deltaDays: Int) {
        _selectedHomeDate.value = _selectedHomeDate.value.plusDays(deltaDays)
    }

    fun jumpHomeToToday() {
        _selectedHomeDate.value = LocalDay.today()
    }

    fun openActivitySheet(activityType: ActivityType) {
        _editingSession.value = null
        _activeActivitySheet.value = activityType
    }

    fun openEditSession(session: SessionEntity) {
        if (!TimeCalculationEngine.isSessionEditable(session)) {
            emitFeedback("Only sessions from today or yesterday can be modified")
            return
        }
        _editingSession.value = session
        _activeActivitySheet.value = session.activityEnum()
    }

    fun closeActivitySheet() {
        _activeActivitySheet.value = null
        _editingSession.value = null
    }

    fun validateCandidateSession(
        activityType: ActivityType,
        date: LocalDay,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        editingSessionId: String?
    ): SessionValidationResult {
        return TimeCalculationEngine.validateSession(
            activityType = activityType,
            date = date,
            startTime = startTime,
            endTime = endTime,
            existingSessions = allSessions.value,
            editingSessionId = editingSessionId,
            enforceEditableDateWindow = true,
            today = LocalDay.today()
        )
    }

    fun saveOrUpdateSession(
        activityType: ActivityType,
        date: LocalDay,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        concentrationLevel: ConcentrationLevel = ConcentrationLevel.NORMAL,
        existing: SessionEntity? = null
    ) {
        val today = LocalDay.today()
        if (!TimeCalculationEngine.isDateEditable(date, today) ||
            (existing != null && !TimeCalculationEngine.isSessionEditable(existing, today))
        ) {
            val yesterday = today.minusDays(1)
            emitFeedback("Sessions can only be added or modified for today (${today.formatShort()}) or yesterday (${yesterday.formatShort()})")
            return
        }
        viewModelScope.launch {
            val result = if (existing == null) {
                repository.addSession(activityType, date, startTime, endTime, concentrationLevel)
            } else {
                repository.updateSession(existing, activityType, date, startTime, endTime, concentrationLevel)
            }
            _editingSession.value = null
            if (result.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(result.triggeredEvents)
            } else {
                emitFeedback(if (existing == null) "Session saved" else "Session updated")
            }
        }
    }

    fun deleteSession(sessionId: String) {
        val target = allSessions.value.firstOrNull { it.id == sessionId }
        if (target != null && !TimeCalculationEngine.isSessionEditable(target)) {
            emitFeedback("Only sessions from today or yesterday can be modified or deleted")
            return
        }
        viewModelScope.launch {
            val result = repository.deleteSession(sessionId)
            if (_editingSession.value?.id == sessionId) {
                _editingSession.value = null
            }
            if (result.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(result.triggeredEvents)
            } else {
                emitFeedback("Session deleted")
            }
        }
    }

    // Live Session Timer Actions (single source of truth via LiveTimerCoordinator + ForegroundService)

    /**
     * Context-aware long-press handler:
     * - First long press of the day (not Ready) -> Daily Flow Check-In dialog.
     * - Long-pressing the currently RUNNING activity -> Stop confirmation dialog.
     * - Long-pressing any other activity -> Start confirmation dialog.
     */
    fun handleActivityLongPress(activityType: ActivityType) {
        if (!isReadyToday.value) {
            _pendingStopTimerActivity.value = null
            _pendingStartTimerActivity.value = activityType
            return
        }
        val current = activeTimer.value
        if (current != null && current.isRunning && current.activityType == activityType) {
            _pendingStartTimerActivity.value = null
            _pendingStopTimerActivity.value = activityType
        } else {
            _pendingStopTimerActivity.value = null
            _pendingStartTimerActivity.value = activityType
        }
    }

    fun requestStartTimerDialog(activityType: ActivityType) {
        handleActivityLongPress(activityType)
    }

    fun dismissStartTimerDialog() {
        _pendingStartTimerActivity.value = null
    }

    fun dismissStopTimerDialog() {
        _pendingStopTimerActivity.value = null
    }

    fun confirmDailyReady() {
        viewModelScope.launch {
            repository.markReadyForToday()
            _clockTickMillis.value = System.currentTimeMillis()
            emitFeedback("Ready for today's Flow State sessions")
        }
    }

    fun confirmStartFromDialog(activityType: ActivityType) {
        _pendingStartTimerActivity.value = null
        startLiveSession(activityType)
    }

    fun confirmStopFromDialog(activityType: ActivityType) {
        _pendingStopTimerActivity.value = null
        val current = activeTimer.value
        if (current != null && current.activityType == activityType && current.isRunning) {
            requestStopLiveSession()
        }
    }

    fun startLiveSession(activityType: ActivityType) {
        viewModelScope.launch {
            _pendingStudyTimerStop.value = null
            val (transition, econ) = repository.startNewLiveSession(activityType, System.currentTimeMillis())
            _clockTickMillis.value = System.currentTimeMillis()
            syncNotificationsAndAlarmsAfterTransition(transition)
            val name = settings.value.configFor(activityType).displayName
            val switchedCount = transition?.finalizedLiveRecords?.size ?: 0
            if (econ != null && econ.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(econ.triggeredEvents)
            } else {
                emitFeedback(
                    if (switchedCount > 0) {
                        "$name session started (previous session saved & stopped)"
                    } else {
                        "$name timer started"
                    }
                )
            }
        }
    }

    fun togglePauseResumeLiveSession() {
        val current = activeTimer.value
        val fallback = notificationLiveTimerSessions.value.firstOrNull()
        val targetId = current?.sessionId ?: fallback?.id ?: return
        viewModelScope.launch {
            val (transition, econ) = repository.togglePauseResumeLiveSession(
                sessionId = targetId,
                nowMillis = System.currentTimeMillis()
            )
            _clockTickMillis.value = System.currentTimeMillis()
            syncNotificationsAndAlarmsAfterTransition(transition)
            val active = transition?.activeSession
            if (econ != null && econ.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(econ.triggeredEvents)
            } else if (active != null) {
                val name = settings.value.configFor(active.activityEnum()).displayName
                emitFeedback(
                    if (active.statusEnum() == com.example.model.TimerStatus.RUNNING) {
                        "$name started (new session)"
                    } else {
                        "$name paused & saved"
                    }
                )
            }
        }
    }

    fun pauseLiveSession() {
        val current = activeTimer.value ?: return
        viewModelScope.launch {
            val (transition, econ) = repository.pauseLiveSession(current.sessionId, System.currentTimeMillis())
            _clockTickMillis.value = System.currentTimeMillis()
            syncNotificationsAndAlarmsAfterTransition(transition)
            if (econ != null && econ.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(econ.triggeredEvents)
            }
        }
    }

    fun resumeLiveSession() {
        val target = activeTimer.value?.sessionId ?: notificationLiveTimerSessions.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            val (transition, econ) = repository.resumeLiveSession(target, System.currentTimeMillis())
            _clockTickMillis.value = System.currentTimeMillis()
            syncNotificationsAndAlarmsAfterTransition(transition)
            if (econ != null && econ.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(econ.triggeredEvents)
            }
        }
    }

    fun requestStopLiveSession() {
        val current = activeTimer.value ?: return
        viewModelScope.launch {
            val snapshot = repository.snapshotLiveSessionForCompletion(
                sessionId = current.sessionId,
                nowMillis = System.currentTimeMillis()
            ) ?: return@launch
            val (entity, accumulatedMs) = snapshot
            val (effectiveEndMs, durationMin) = SessionTimerUtils.computeDurationBoundsFromAccumulated(
                startMillis = entity.sessionStartTimestamp,
                accumulatedActiveMillis = accumulatedMs
            )

            if (entity.activityEnum() == ActivityType.STUDY) {
                _pendingStudyTimerStop.value = PendingStudyTimerStop(
                    sessionId = entity.id,
                    startDateTimeMillis = entity.sessionStartTimestamp,
                    endDateTimeMillis = effectiveEndMs,
                    durationMinutes = durationMin,
                    accumulatedActiveMillis = accumulatedMs
                )
            } else {
                val (transition, result) = repository.stopAndSaveLiveSession(
                    sessionId = entity.id,
                    concentrationLevel = ConcentrationLevel.NORMAL,
                    nowMillis = System.currentTimeMillis(),
                    explicitEndMillis = effectiveEndMs,
                    explicitAccumulatedMillis = accumulatedMs
                )
                syncNotificationsAndAlarmsAfterTransition(transition)
                _clockTickMillis.value = System.currentTimeMillis()
                val name = settings.value.configFor(entity.activityEnum()).displayName
                if (result != null && result.triggeredEvents.isNotEmpty()) {
                    enqueueAnimations(result.triggeredEvents)
                } else {
                    emitFeedback("$name saved (${TimeCalculationEngine.formatDuration(durationMin)})")
                }
            }
        }
    }

    fun confirmStopStudySession(concentrationLevel: ConcentrationLevel) {
        val pending = _pendingStudyTimerStop.value ?: return
        _pendingStudyTimerStop.value = null
        viewModelScope.launch {
            val (transition, result) = repository.stopAndSaveLiveSession(
                sessionId = pending.sessionId,
                concentrationLevel = concentrationLevel,
                nowMillis = System.currentTimeMillis(),
                explicitEndMillis = pending.endDateTimeMillis,
                explicitAccumulatedMillis = pending.accumulatedActiveMillis
            )
            syncNotificationsAndAlarmsAfterTransition(transition)
            _clockTickMillis.value = System.currentTimeMillis()
            if (result != null && result.triggeredEvents.isNotEmpty()) {
                enqueueAnimations(result.triggeredEvents)
            } else {
                emitFeedback("Study saved (${TimeCalculationEngine.formatDuration(pending.durationMinutes)})")
            }
        }
    }

    fun resumePendingStudyTimer() {
        _pendingStudyTimerStop.value = null
    }

    fun cancelLiveSession() {
        val pendingStudyId = _pendingStudyTimerStop.value?.sessionId
        val targetId = pendingStudyId ?: activeTimer.value?.sessionId
        _pendingStudyTimerStop.value = null
        viewModelScope.launch {
            val transition = repository.discardLiveSession(sessionId = targetId, nowMillis = System.currentTimeMillis())
            syncNotificationsAndAlarmsAfterTransition(transition)
            _clockTickMillis.value = System.currentTimeMillis()
            emitFeedback("Live timer discarded")
        }
    }

    fun setSocialReminderVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSocialReminderVibrateEnabled(enabled)
        }
    }

    private suspend fun syncNotificationsAndAlarmsAfterTransition(
        transition: com.example.timer.TimerTransitionResult?
    ) {
        val appCtx = getApplication<Application>()
        if (transition != null) {
            for (finalized in transition.finalizedLiveRecords) {
                val type = finalized.activityEnum()
                com.example.timer.SocialMediaReminderScheduler.cancelForActivity(appCtx, type)
                com.example.timer.LiveTimerNotificationHelper.cancelWarningForActivity(appCtx, type)
            }
            for (dismissed in transition.dismissedActivities) {
                com.example.timer.SocialMediaReminderScheduler.cancelForActivity(appCtx, dismissed)
                com.example.timer.LiveTimerNotificationHelper.cancelNotificationForActivity(appCtx, dismissed)
            }
            val newRunning = transition.activeSession?.takeIf {
                it.statusEnum() == com.example.model.TimerStatus.RUNNING
            }
            if (newRunning != null) {
                val cfg = settings.value.configFor(newRunning.activityEnum())
                if (cfg.isSocialMedia) {
                    val nextAt = System.currentTimeMillis() +
                        com.example.timer.SocialMediaReminderScheduler.REMINDER_INTERVAL_MS
                    liveTimerCoordinator.updateReminderState(newRunning.id, nextAt, 0)
                    com.example.timer.SocialMediaReminderScheduler.scheduleNextWarning(appCtx, newRunning, nextAt)
                }
            }
        }
        syncNotificationAfterSessionChange()
    }

    private suspend fun syncNotificationAfterSessionChange() {
        val appCtx = getApplication<Application>()
        val visible = liveTimerCoordinator.getNotificationSessionsOnce()
        com.example.timer.LiveTimerNotificationHelper.syncAllNotifications(
            context = appCtx,
            visibleSessions = visible,
            configs = settings.value.activityConfigs
        )
        val hasRunning = visible.any { it.statusEnum() == com.example.model.TimerStatus.RUNNING }
        when {
            hasRunning -> LiveTimerForegroundService.startOrSync(appCtx)
            visible.isNotEmpty() -> LiveTimerForegroundService.detachOrStopService(appCtx)
            else -> LiveTimerForegroundService.stopService(appCtx)
        }
    }

    // Discipline Economy Actions
    fun claimRewardForDate(rewardId: String, selectedDate: LocalDay) {
        viewModelScope.launch {
            val res = repository.claimRewardForDate(rewardId, selectedDate)
            res.onSuccess { recon ->
                if (recon.triggeredEvents.isNotEmpty()) {
                    enqueueAnimations(recon.triggeredEvents)
                } else {
                    emitFeedback("Reward scheduled for ${selectedDate.formatShort()}!")
                }
            }.onFailure { err ->
                emitFeedback(err.message ?: "Unable to schedule reward")
            }
        }
    }

    fun acknowledgeRewardActivation(reservationId: String) {
        dismissCurrentAnimationEvent()
        viewModelScope.launch {
            repository.acknowledgeRewardActivation(reservationId)
        }
    }

    fun activateSocialMediaExemption(claimId: String) {
        viewModelScope.launch {
            val res = repository.activateSocialMediaExemption(claimId)
            res.onSuccess {
                emitFeedback("2-hour social media exemption activated!")
            }.onFailure { err ->
                emitFeedback(err.message ?: "Could not activate exemption")
            }
        }
    }

    fun selectTransactionCategoryFilter(category: TransactionCategory?) {
        _transactionCategoryFilter.value = category
    }

    fun updateEconomyConfig(config: EconomyConfig) {
        viewModelScope.launch {
            repository.updateEconomyConfig(config)
            emitFeedback("Economy rules updated")
        }
    }

    private fun enqueueAnimations(events: List<EconomyAnimationEvent>) {
        if (events.isEmpty()) return
        _animationQueue.value = _animationQueue.value + events
    }

    fun dismissCurrentAnimationEvent() {
        val current = _animationQueue.value
        if (current.isNotEmpty()) {
            _animationQueue.value = current.drop(1)
        }
    }

    // Progress screen controls
    fun selectProgressPeriod(period: ProgressPeriod) {
        _progressPeriod.value = period
        _barAggregation.value = when (period) {
            ProgressPeriod.WEEK -> BarAggregation.DAILY
            ProgressPeriod.MONTH -> BarAggregation.DAILY
            ProgressPeriod.YEAR -> BarAggregation.MONTHLY
        }
    }

    fun shiftProgressPeriod(direction: Int) {
        val current = _progressAnchorDate.value
        _progressAnchorDate.value = when (_progressPeriod.value) {
            ProgressPeriod.WEEK -> current.plusDays(direction * 7)
            ProgressPeriod.MONTH -> current.plusMonths(direction)
            ProgressPeriod.YEAR -> LocalDay(current.year + direction, current.month, 1)
        }
    }

    fun resetProgressToToday() {
        _progressAnchorDate.value = LocalDay.today()
    }

    fun selectBarAggregation(aggregation: BarAggregation) {
        _barAggregation.value = aggregation
    }

    fun toggleLineActivity(type: ActivityType) {
        val current = _enabledLineActivities.value
        if (type in current && current.size == 1) return
        _enabledLineActivities.value = if (type in current) current - type else current + type
    }

    // History screen filters
    fun updateHistoryActivityFilter(type: ActivityType?) {
        _historyFilter.value = _historyFilter.value.copy(activityFilter = type)
    }

    fun updateHistoryRangeFilter(range: HistoryRangeFilter) {
        _historyFilter.value = _historyFilter.value.copy(rangeFilter = range)
    }

    fun updateHistoryAnchorDay(day: LocalDay) {
        _historyFilter.value = _historyFilter.value.copy(anchorDay = day)
    }

    fun updateHistorySearchQuery(query: String) {
        _historyFilter.value = _historyFilter.value.copy(searchQuery = query)
    }

    // Settings controls
    fun updateTheme(theme: ThemePreference) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun updateTimeFormat(format: TimeFormatPreference) {
        viewModelScope.launch { repository.setTimeFormat(format) }
    }

    fun updateWeekStartDay(day: WeekStartDay) {
        viewModelScope.launch { repository.setWeekStartDay(day) }
    }

    fun updateActivityConfig(
        type: ActivityType,
        name: String,
        iconKey: ActivityIconKey,
        category: com.example.model.ActivityCategory = type.defaultCategory
    ) {
        viewModelScope.launch {
            repository.updateActivityConfig(type, name, iconKey, category)
            syncNotificationAfterSessionChange()
            emitFeedback("Activity updated")
        }
    }

    fun resetActivityConfigs() {
        viewModelScope.launch {
            repository.resetActivityConfigs()
            emitFeedback("Activity defaults restored")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllSessions()
            emitFeedback("All sessions and economy records cleared")
        }
    }

    suspend fun generateCsvContent(): String = repository.buildCsvExport()

    suspend fun generateJsonBackupContent(): String = repository.buildJsonBackup()

    fun restoreBackupContent(
        rawContent: String,
        replaceExisting: Boolean,
        onResult: (Result<Int>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.restoreFromBackup(rawContent, replaceExisting)
            result.onSuccess { count ->
                emitFeedback("Restored $count session${if (count == 1) "" else "s"}")
            }.onFailure { err ->
                emitFeedback(err.message ?: "Could not import backup file")
            }
            onResult(result)
        }
    }

    fun emitFeedback(message: String) {
        val eventId = System.currentTimeMillis()
        _saveFeedback.value = SaveFeedbackEvent(eventId, message)
        viewModelScope.launch {
            delay(2600)
            if (_saveFeedback.value?.id == eventId) {
                _saveFeedback.value = null
            }
        }
    }
}
