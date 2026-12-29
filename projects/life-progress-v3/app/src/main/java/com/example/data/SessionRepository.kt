package com.example.data

import com.example.domain.BackupSerializer
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityIconKey
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.EconomyAnimationEvent
import com.example.model.EconomyConfig
import com.example.model.EconomyReconciliationResult
import com.example.model.LocalDay
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.model.TimerStatus
import com.example.model.TransactionCategory
import com.example.model.WeekStartDay
import com.example.timer.LiveTimerCoordinator
import com.example.timer.TimerTransitionResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class SessionRepository(
    private val sessionDao: SessionDao,
    private val economyDao: EconomyDao,
    private val settingsDataStore: SettingsDataStore,
    private val liveTimerCoordinator: LiveTimerCoordinator? = null
) {
    private val reconcileMutex = Mutex()

    val allSessions: Flow<List<SessionEntity>> = sessionDao.observeAllSessions()
    val settings: Flow<AppSettings> = settingsDataStore.settingsFlow
    val wallet: Flow<WalletEntity?> = economyDao.observeWallet()
    val transactions: Flow<List<TransactionEntity>> = economyDao.observeTransactions()
    val challenges: Flow<List<StudyChallengeEntity>> = economyDao.observeChallenges()
    val dailyDisciplines: Flow<List<DailyDisciplineEntity>> = economyDao.observeDailyDiscipline()
    val rewards: Flow<List<RewardEntity>> = economyDao.observeRewards()
    val rewardClaims: Flow<List<RewardClaimEntity>> = economyDao.observeRewardClaims()
    val rewardReservations: Flow<List<RewardReservationEntity>> = economyDao.observeRewardReservations()
    val rewardBenefits: Flow<List<RewardBenefitEntity>> = economyDao.observeRewardBenefits()
    val rewardCycles: Flow<List<RewardCycleEntity>> = economyDao.observeRewardCycles()
    val activeTimer: Flow<ActiveSessionTimer?> =
        liveTimerCoordinator?.activeTimerFlow ?: kotlinx.coroutines.flow.flowOf(null)
    val openLiveTimerSessions: Flow<List<LiveTimerSessionEntity>> =
        liveTimerCoordinator?.openLiveSessionsFlow ?: kotlinx.coroutines.flow.flowOf(emptyList())
    val notificationLiveTimerSessions: Flow<List<LiveTimerSessionEntity>> =
        liveTimerCoordinator?.notificationSessionsFlow ?: kotlinx.coroutines.flow.flowOf(emptyList())
    val readyConfirmedDateIso: Flow<String?> = settingsDataStore.readyConfirmedDateFlow

    suspend fun migrateLegacyTimerIfNeeded() {
        liveTimerCoordinator?.migrateLegacyTimerIfNeeded()
    }

    suspend fun markReadyForToday() {
        liveTimerCoordinator?.markReadyForToday()
            ?: settingsDataStore.markReadyForDay(LocalDay.today().isoString)
    }

    suspend fun startNewLiveSession(
        activityType: ActivityType,
        startMillis: Long = System.currentTimeMillis()
    ): Pair<TimerTransitionResult?, EconomyReconciliationResult?> {
        val transition = liveTimerCoordinator?.startNewSession(activityType, startMillis)
        val econ = if (transition != null && transition.finalizedSessions.isNotEmpty()) {
            settingsDataStore.touchLocalDataModified(startMillis)
            reconcileEconomy(emitAnimations = true, triggeredSession = transition.finalizedSessions.last())
        } else {
            null
        }
        return transition to econ
    }

    suspend fun pauseLiveSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<TimerTransitionResult?, EconomyReconciliationResult?> {
        val transition = liveTimerCoordinator?.pauseSession(sessionId, nowMillis)
        val econ = if (transition != null && transition.finalizedSessions.isNotEmpty()) {
            settingsDataStore.touchLocalDataModified(nowMillis)
            reconcileEconomy(emitAnimations = true, triggeredSession = transition.finalizedSessions.last())
        } else {
            null
        }
        return transition to econ
    }

    suspend fun resumeLiveSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<TimerTransitionResult?, EconomyReconciliationResult?> {
        val transition = liveTimerCoordinator?.resumeSession(sessionId, nowMillis)
        val econ = if (transition != null && transition.finalizedSessions.isNotEmpty()) {
            settingsDataStore.touchLocalDataModified(nowMillis)
            reconcileEconomy(emitAnimations = true, triggeredSession = transition.finalizedSessions.last())
        } else {
            null
        }
        return transition to econ
    }

    suspend fun togglePauseResumeLiveSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<TimerTransitionResult?, EconomyReconciliationResult?> {
        val transition = liveTimerCoordinator?.togglePauseResume(sessionId, nowMillis)
        val econ = if (transition != null && transition.finalizedSessions.isNotEmpty()) {
            settingsDataStore.touchLocalDataModified(nowMillis)
            reconcileEconomy(emitAnimations = true, triggeredSession = transition.finalizedSessions.last())
        } else {
            null
        }
        return transition to econ
    }

    suspend fun stopAndSaveLiveSession(
        sessionId: String,
        concentrationLevel: com.example.model.ConcentrationLevel = com.example.model.ConcentrationLevel.NORMAL,
        nowMillis: Long = System.currentTimeMillis(),
        explicitEndMillis: Long? = null,
        explicitAccumulatedMillis: Long? = null
    ): Pair<TimerTransitionResult?, EconomyReconciliationResult?> {
        val transition = liveTimerCoordinator?.stopAndSaveSession(
            sessionId = sessionId,
            concentrationLevel = concentrationLevel,
            nowMillis = nowMillis,
            explicitEndMillis = explicitEndMillis,
            explicitAccumulatedMillis = explicitAccumulatedMillis
        )
        val econ = if (transition != null && transition.finalizedSessions.isNotEmpty()) {
            settingsDataStore.touchLocalDataModified(nowMillis)
            reconcileEconomy(emitAnimations = true, triggeredSession = transition.finalizedSessions.last())
        } else {
            null
        }
        return transition to econ
    }

    suspend fun snapshotLiveSessionForCompletion(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<LiveTimerSessionEntity, Long>? {
        return liveTimerCoordinator?.snapshotSessionForCompletion(sessionId, nowMillis)
    }

    suspend fun discardLiveSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): TimerTransitionResult? {
        return liveTimerCoordinator?.discardSession(sessionId, nowMillis)
    }

    suspend fun clearSessionTimer() {
        liveTimerCoordinator?.clearAllLiveSessions() ?: settingsDataStore.clearActiveTimer()
    }

    suspend fun addTimedSession(
        activityType: ActivityType,
        startMillis: Long,
        endMillis: Long,
        concentrationLevel: com.example.model.ConcentrationLevel = com.example.model.ConcentrationLevel.NORMAL,
        liveTimerSessionId: String? = null,
        accumulatedActiveMillis: Long? = null
    ): EconomyReconciliationResult {
        val safeEndMs = if (endMillis > startMillis) endMillis else startMillis + 60_000L
        val duration = TimeCalculationEngine.calculateDurationMinutes(startMillis, safeEndMs).coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val effectiveConc = if (activityType == ActivityType.STUDY) {
            concentrationLevel
        } else {
            com.example.model.ConcentrationLevel.NORMAL
        }
        val entityId = if (liveTimerSessionId != null) {
            LiveTimerCoordinator.sessionIdForLiveRecord(liveTimerSessionId)
        } else {
            UUID.randomUUID().toString()
        }
        val entity = SessionEntity(
            id = entityId,
            activityType = activityType.storageKey,
            startDateTime = startMillis,
            endDateTime = safeEndMs,
            durationMinutes = duration,
            createdAt = now,
            updatedAt = now,
            concentrationLevel = effectiveConc.storageKey,
            concentrationMultiplier = effectiveConc.multiplier
        )
        sessionDao.insertSession(entity)
        if (liveTimerSessionId != null && liveTimerCoordinator != null) {
            val finalMs = accumulatedActiveMillis ?: (safeEndMs - startMillis).coerceAtLeast(0L)
            liveTimerCoordinator.markSessionCompleted(
                sessionId = liveTimerSessionId,
                completedSessionId = entityId,
                finalAccumulatedMillis = finalMs,
                completionMillis = now,
                stopReason = LiveTimerSessionEntity.STOP_REASON_STOPPED,
                keepNotificationVisible = false
            )
        }
        settingsDataStore.touchLocalDataModified(now)
        return reconcileEconomy(emitAnimations = true, triggeredSession = entity)
    }

    suspend fun addSession(
        activityType: ActivityType,
        date: LocalDay,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        concentrationLevel: com.example.model.ConcentrationLevel = com.example.model.ConcentrationLevel.NORMAL
    ): EconomyReconciliationResult {
        val (startMs, endMs, _) = TimeCalculationEngine.resolveSessionTimestamps(date, startTime, endTime)
        val duration = TimeCalculationEngine.calculateDurationMinutes(startMs, endMs)
        val now = System.currentTimeMillis()
        val effectiveConc = if (activityType == ActivityType.STUDY) {
            concentrationLevel
        } else {
            com.example.model.ConcentrationLevel.NORMAL
        }
        val entity = SessionEntity(
            id = UUID.randomUUID().toString(),
            activityType = activityType.storageKey,
            startDateTime = startMs,
            endDateTime = endMs,
            durationMinutes = duration,
            createdAt = now,
            updatedAt = now,
            concentrationLevel = effectiveConc.storageKey,
            concentrationMultiplier = effectiveConc.multiplier
        )
        sessionDao.insertSession(entity)
        settingsDataStore.touchLocalDataModified(now)
        return reconcileEconomy(emitAnimations = true, triggeredSession = entity)
    }

    suspend fun updateSession(
        existing: SessionEntity,
        activityType: ActivityType,
        date: LocalDay,
        startTime: TimeOfDay,
        endTime: TimeOfDay,
        concentrationLevel: com.example.model.ConcentrationLevel = existing.concentrationEnum()
    ): EconomyReconciliationResult {
        val (startMs, endMs, _) = TimeCalculationEngine.resolveSessionTimestamps(date, startTime, endTime)
        val duration = TimeCalculationEngine.calculateDurationMinutes(startMs, endMs)
        val effectiveConc = if (activityType == ActivityType.STUDY) {
            concentrationLevel
        } else {
            com.example.model.ConcentrationLevel.NORMAL
        }
        val updated = existing.copy(
            activityType = activityType.storageKey,
            startDateTime = startMs,
            endDateTime = endMs,
            durationMinutes = duration,
            updatedAt = System.currentTimeMillis(),
            concentrationLevel = effectiveConc.storageKey,
            concentrationMultiplier = effectiveConc.multiplier
        )
        sessionDao.updateSession(updated)
        settingsDataStore.touchLocalDataModified(updated.updatedAt)
        return reconcileEconomy(emitAnimations = true, triggeredSession = updated)
    }

    suspend fun deleteSession(id: String): EconomyReconciliationResult {
        val existing = sessionDao.getSessionById(id)
        sessionDao.deleteSessionById(id)
        settingsDataStore.touchLocalDataModified()
        return reconcileEconomy(emitAnimations = true, triggeredSession = existing)
    }

    suspend fun clearAllSessions(): EconomyReconciliationResult {
        reconcileMutex.withLock {
            sessionDao.deleteAllSessions()
            economyDao.deleteAllTransactions()
            economyDao.deleteAllChallenges()
            economyDao.deleteAllDailyDiscipline()
            economyDao.deleteAllRewards()
            economyDao.deleteAllRewardClaims()
            economyDao.deleteAllRewardReservations()
            economyDao.deleteAllRewardBenefits()
            economyDao.deleteAllRewardCycles()
            economyDao.deleteAllRewardDefinitions()
            economyDao.deleteWallet()
            settingsDataStore.clearChallengeStartDate()
            liveTimerCoordinator?.clearAllLiveSessions() ?: settingsDataStore.clearActiveTimer()
            settingsDataStore.touchLocalDataModified()
        }
        return reconcileEconomy(emitAnimations = false)
    }

    /**
     * Deterministically reconciles all Discipline Economy tables from current sessions,
     * scheduled reward reservations/benefits, and immutable ledger.
     */
    suspend fun reconcileEconomy(
        emitAnimations: Boolean,
        triggeredSession: SessionEntity? = null
    ): EconomyReconciliationResult = reconcileMutex.withLock {
        val currentSessions = sessionDao.getAllSessionsOnce()
        val currentTx = economyDao.getAllTransactionsOnce()
        val currentChallenges = economyDao.getChallengesOnce()
        val currentClaims = economyDao.getRewardClaimsOnce()
        val currentReservations = economyDao.getRewardReservationsOnce()
        val currentBenefits = economyDao.getRewardBenefitsOnce()
        val currentCycles = economyDao.getRewardCyclesOnce()
        val currentSettings = settingsDataStore.settingsFlow.first()

        // Mark expired active legacy exemption claims cleanly as COMPLETED
        val now = System.currentTimeMillis()
        val updatedClaims = currentClaims.map { claim ->
            if (claim.status == RewardClaimEntity.STATUS_ACTIVE &&
                claim.benefitEnd != null &&
                now >= claim.benefitEnd
            ) {
                val finished = claim.copy(status = RewardClaimEntity.STATUS_COMPLETED)
                economyDao.updateRewardClaim(finished)
                finished
            } else {
                claim
            }
        }

        val result = DisciplineEconomyEngine.reconcile(
            sessions = currentSessions,
            existingTransactions = currentTx,
            existingChallenges = currentChallenges,
            existingClaims = updatedClaims,
            config = currentSettings.economyConfig,
            nowMillis = now,
            emitAnimations = emitAnimations,
            triggeredSession = triggeredSession,
            existingReservations = currentReservations,
            existingBenefits = currentBenefits,
            existingCycles = currentCycles
        )

        // Append any new immutable ledger transactions
        for (tx in result.newTransactions) {
            economyDao.insertTransaction(tx)
        }

        // Persist updated Wallet, Challenges, DailyDiscipline, Rewards, Definitions, Cycles, Claims, Reservations & Benefits
        economyDao.upsertWallet(result.snapshot.wallet)

        val challengesToSave = buildList {
            add(result.snapshot.challenge1Entity)
            result.snapshot.challenge2Entity?.let { add(it) }
        }
        economyDao.upsertChallenges(challengesToSave)

        economyDao.deleteAllDailyDiscipline()
        if (result.snapshot.dailyRecords.isNotEmpty()) {
            economyDao.upsertDailyDisciplines(result.snapshot.dailyRecords)
        }

        economyDao.upsertRewards(listOf(result.snapshot.reward1, result.snapshot.reward2))
        economyDao.upsertRewardDefinitions(result.snapshot.rewardDefinitions)

        if (result.updatedCycles.isNotEmpty()) {
            economyDao.upsertRewardCycles(result.updatedCycles)
        }
        if (result.updatedClaims.isNotEmpty()) {
            economyDao.upsertRewardClaims(result.updatedClaims)
        }
        if (result.updatedReservations.isNotEmpty()) {
            economyDao.upsertRewardReservations(result.updatedReservations)
        }
        if (result.updatedBenefits.isNotEmpty()) {
            economyDao.upsertRewardBenefits(result.updatedBenefits)
        }

        result
    }

    /**
     * Claims Reward 01 (Cheat Day Lite — 20.00 Money) or Reward 02 (Premium Celebration — 30.00 Money)
     * and schedules it for a future [selectedDate].
     *
     * Rules enforced:
     * - [selectedDate] must be strictly after today (benefits do not activate immediately).
     * - Two rewards cannot occupy the same scheduled date.
     * - Strict milestone + balance + non-negative wallet validation.
     * - Records an immutable REWARD_CLAIM ledger entry and persists reservation + benefits.
     */
    suspend fun claimRewardForDate(
        rewardId: String,
        selectedDate: LocalDay
    ): Result<EconomyReconciliationResult> {
        val today = LocalDay.today()
        if (selectedDate <= today) {
            return Result.failure(
                IllegalArgumentException("Please select a future date after today (${today.formatShort()}) for your Reward Day.")
            )
        }

        val preState = reconcileEconomy(emitAnimations = false)
        val snap = preState.snapshot
        val now = System.currentTimeMillis()
        val currentSettings = settingsDataStore.settingsFlow.first()

        val (cost, name, includesExemption) = when (rewardId) {
            RewardEntity.ID_CHEAT_DAY_LITE -> {
                if (!snap.canClaimReward1) {
                    return Result.failure(
                        IllegalStateException(snap.reward1BlockReason ?: "Cheat Day Lite is currently locked.")
                    )
                }
                Triple(DisciplineEconomyEngine.REWARD_1_COST, "Cheat Day Lite", true)
            }

            RewardEntity.ID_PREMIUM_CELEBRATION -> {
                if (!snap.canClaimReward2) {
                    return Result.failure(
                        IllegalStateException(snap.reward2BlockReason ?: "Premium Celebration is currently locked.")
                    )
                }
                Triple(DisciplineEconomyEngine.REWARD_2_COST, "Premium Celebration", false)
            }

            else -> return Result.failure(IllegalArgumentException("Unknown reward ID."))
        }

        reconcileMutex.withLock {
            val existingReservations = economyDao.getRewardReservationsOnce()
            if (existingReservations.any { it.selectedDate == selectedDate.isoString }) {
                return Result.failure(
                    IllegalStateException("Another reward is already scheduled for ${selectedDate.formatLong()}. Please pick a different date.")
                )
            }

            val currentTx = economyDao.getAllTransactionsOnce()
            val prevMilli = currentTx.lastOrNull()?.let { DisciplineEconomyEngine.toMilli(it.newBalance) }
                ?: DisciplineEconomyEngine.toMilli(snap.wallet.balance)
            val costMilli = DisciplineEconomyEngine.toMilli(cost)
            val newMilli = prevMilli - costMilli
            val txNow = maxOf(now, (currentTx.maxOfOrNull { it.createdAt } ?: 0L) + 1L)

            val reservationId = UUID.randomUUID().toString()
            val txId = UUID.randomUUID().toString()
            val activeCycle = snap.activeCycleEntity
            val cycleNum = activeCycle.cycleNumber
            val reqSummary = if (rewardId == RewardEntity.ID_CHEAT_DAY_LITE) {
                "100h Study + 20.00 Money"
            } else {
                "150h Study + 30.00 Money"
            }

            val tx = TransactionEntity(
                id = txId,
                type = TransactionCategory.REWARD_CLAIM.storageKey,
                amount = -cost,
                description = "Reward claimed (Cycle #$cycleNum): $name for ${selectedDate.formatLong()}",
                referenceSessionIds = "reward:$rewardId:$reservationId:cycle$cycleNum",
                previousBalance = DisciplineEconomyEngine.fromMilli(prevMilli),
                newBalance = DisciplineEconomyEngine.fromMilli(newMilli),
                createdAt = txNow,
                calculationReference = "reward_schedule:$rewardId:${selectedDate.isoString}:c$cycleNum"
            )

            val initialStatus = if (today.daysUntil(selectedDate) <= 3) {
                RewardReservationEntity.STATUS_UPCOMING
            } else {
                RewardReservationEntity.STATUS_RESERVED
            }
            val reservation = RewardReservationEntity(
                id = reservationId,
                rewardId = rewardId,
                amountPaid = cost,
                claimedAt = txNow,
                selectedDate = selectedDate.isoString,
                status = initialStatus,
                activatedAt = null,
                completedAt = null,
                activationAcknowledged = false
            )

            val benefits = DisciplineEconomyEngine.createBenefitsForReservation(
                reservation = reservation,
                rewardDayStudyMinutes = currentSettings.economyConfig.rewardDayStudyMinutes
            )

            // Permanent Reward Claim History record (survives all cycle resets)
            val claim = RewardClaimEntity(
                id = reservationId,
                rewardId = rewardId,
                amountSpent = cost,
                claimedAt = txNow,
                benefitStart = null,
                benefitEnd = null,
                status = initialStatus,
                cycleId = activeCycle.id,
                cycleNumber = cycleNum,
                selectedRewardDate = selectedDate.isoString,
                activatedAt = null,
                completedAt = null,
                transactionId = txId,
                cycleStudyMinutes = snap.cycleProgress.cycleStudyMinutes,
                cycleEarnedMoney = snap.cycleProgress.cycleEligibleEarnedMoney,
                rewardName = name,
                unlockRequirementSummary = reqSummary
            )

            // Close current RewardCycle and open a brand-new RewardCycle (resetting ONLY reward-cycle progress)
            val closedCycle = activeCycle.copy(
                endDate = today.isoString,
                studyMinutes = snap.cycleProgress.cycleStudyMinutes,
                eligibleEarnedMoney = snap.cycleProgress.cycleEligibleEarnedMoney,
                status = RewardCycleEntity.STATUS_COMPLETED,
                claimedRewardId = rewardId
            )
            val nextCycleNum = cycleNum + 1
            val nextCycle = RewardCycleEntity(
                id = "cycle_${nextCycleNum}_${UUID.randomUUID().toString().take(8)}",
                cycleNumber = nextCycleNum,
                startTimestampMillis = txNow,
                startDate = today.isoString,
                endDate = null,
                studyMinutes = 0,
                eligibleEarnedMoney = 0.0,
                status = RewardCycleEntity.STATUS_ACTIVE,
                claimedRewardId = null
            )

            // Execute entire claim + reward cycle reset atomically inside a single SQLite transaction
            economyDao.executeAtomicRewardClaim(
                transaction = tx,
                reservation = reservation,
                benefits = benefits,
                claim = claim,
                closedCycle = closedCycle,
                nextCycle = nextCycle
            )
            settingsDataStore.touchLocalDataModified(txNow)
        }

        val post = reconcileEconomy(emitAnimations = false)
        val claimEvent = EconomyAnimationEvent.RewardClaimed(
            eventId = now + 1,
            rewardName = name,
            cost = cost,
            includesExemption = includesExemption,
            scheduledDate = selectedDate
        )
        return Result.success(
            post.copy(triggeredEvents = listOf(claimEvent) + post.triggeredEvents)
        )
    }

    /**
     * Permanently marks a scheduled Reward Day activation overlay as acknowledged so it does not repeat.
     */
    suspend fun acknowledgeRewardActivation(reservationId: String) {
        reconcileMutex.withLock {
            economyDao.markReservationAcknowledged(reservationId)
        }
        reconcileEconomy(emitAnimations = false)
    }

    /**
     * Legacy fallback: activates a pre-3.0 2-hour social media penalty exemption window if present.
     */
    suspend fun activateSocialMediaExemption(claimId: String): Result<EconomyReconciliationResult> {
        reconcileMutex.withLock {
            val claims = economyDao.getRewardClaimsOnce()
            val target = claims.firstOrNull { it.id == claimId }
                ?: return Result.failure(IllegalArgumentException("Claim record not found."))
            if (target.status != RewardClaimEntity.STATUS_READY || target.benefitStart != null) {
                return Result.failure(IllegalStateException("This 2-hour exemption window was already activated."))
            }
            val now = System.currentTimeMillis()
            val end = now + DisciplineEconomyEngine.EXEMPTION_DURATION_MILLIS
            economyDao.updateRewardClaim(
                target.copy(
                    benefitStart = now,
                    benefitEnd = end,
                    status = RewardClaimEntity.STATUS_ACTIVE
                )
            )
        }
        return Result.success(reconcileEconomy(emitAnimations = false))
    }

    suspend fun buildJsonBackup(): String {
        val sessions = sessionDao.getAllSessionsOnce()
        val currentSettings = settingsDataStore.settingsFlow.first()
        val userProfile = settingsDataStore.userProfileFlow.first()
        val cloudSettings = settingsDataStore.cloudBackupSettingsFlow.first()
        val wallet = economyDao.getWalletOnce()
        val tx = economyDao.getAllTransactionsOnce()
        val ch = economyDao.getChallengesOnce()
        val daily = economyDao.getDailyDisciplineOnce()
        val rwd = economyDao.getRewardsOnce()
        val cl = economyDao.getRewardClaimsOnce()
        val reservations = economyDao.getRewardReservationsOnce()
        val benefits = economyDao.getRewardBenefitsOnce()
        val cycles = economyDao.getRewardCyclesOnce()
        val definitions = economyDao.getRewardDefinitionsOnce()
        return BackupSerializer.exportToJson(
            sessions = sessions,
            settings = currentSettings,
            transactions = tx,
            challenges = ch,
            rewardClaims = cl,
            rewardReservations = reservations,
            rewardBenefits = benefits,
            rewardCycles = cycles,
            wallet = wallet,
            dailyDisciplines = daily,
            rewards = rwd,
            rewardDefinitions = definitions,
            userProfile = userProfile,
            backupScheduleSettings = cloudSettings
        )
    }

    suspend fun buildCsvExport(): String {
        val sessions = sessionDao.getAllSessionsOnce()
        val currentSettings = settingsDataStore.settingsFlow.first()
        return BackupSerializer.exportToCsv(sessions, currentSettings)
    }

    suspend fun restoreFromBackup(rawContent: String, replaceExisting: Boolean): Result<Int> {
        val parsedResult = BackupSerializer.parseBackup(rawContent)
        return parsedResult.map { parsed ->
            reconcileMutex.withLock {
                if (replaceExisting) {
                    sessionDao.deleteAllSessions()
                    economyDao.deleteAllTransactions()
                    economyDao.deleteAllChallenges()
                    economyDao.deleteAllDailyDiscipline()
                    economyDao.deleteAllRewards()
                    economyDao.deleteAllRewardClaims()
                    economyDao.deleteAllRewardReservations()
                    economyDao.deleteAllRewardBenefits()
                    economyDao.deleteAllRewardCycles()
                    economyDao.deleteAllRewardDefinitions()
                    economyDao.deleteWallet()
                }
                if (parsed.sessions.isNotEmpty()) {
                    sessionDao.insertSessions(parsed.sessions)
                }
                if (replaceExisting && parsed.wallet != null) {
                    economyDao.upsertWallet(parsed.wallet)
                }
                if (replaceExisting && parsed.transactions.isNotEmpty()) {
                    economyDao.insertTransactions(parsed.transactions)
                }
                if (replaceExisting && parsed.challenges.isNotEmpty()) {
                    economyDao.upsertChallenges(parsed.challenges)
                }
                if (replaceExisting && parsed.dailyDisciplines.isNotEmpty()) {
                    economyDao.upsertDailyDisciplines(parsed.dailyDisciplines)
                }
                if (replaceExisting && parsed.rewards.isNotEmpty()) {
                    economyDao.upsertRewards(parsed.rewards)
                }
                if (replaceExisting && parsed.rewardClaims.isNotEmpty()) {
                    economyDao.upsertRewardClaims(parsed.rewardClaims)
                }
                if (replaceExisting && parsed.rewardReservations.isNotEmpty()) {
                    economyDao.upsertRewardReservations(parsed.rewardReservations)
                }
                if (replaceExisting && parsed.rewardBenefits.isNotEmpty()) {
                    economyDao.upsertRewardBenefits(parsed.rewardBenefits)
                }
                if (replaceExisting && parsed.rewardCycles.isNotEmpty()) {
                    economyDao.upsertRewardCycles(parsed.rewardCycles)
                }
                if (replaceExisting && parsed.rewardDefinitions.isNotEmpty()) {
                    economyDao.upsertRewardDefinitions(parsed.rewardDefinitions)
                }
                if (replaceExisting && (parsed.settings != null || parsed.userProfile != null)) {
                    val targetSettings = parsed.settings ?: settingsDataStore.settingsFlow.first()
                    settingsDataStore.applyImportedSettings(
                        settings = targetSettings,
                        importedProfile = parsed.userProfile,
                        importedBackupSchedule = parsed.backupScheduleSettings
                    )
                } else {
                    settingsDataStore.touchLocalDataModified()
                }
            }
            reconcileEconomy(emitAnimations = false)
            parsed.sessions.size
        }
    }

    suspend fun setTheme(theme: ThemePreference) = settingsDataStore.setTheme(theme)
    suspend fun setTimeFormat(format: TimeFormatPreference) = settingsDataStore.setTimeFormat(format)
    suspend fun setWeekStartDay(day: WeekStartDay) = settingsDataStore.setWeekStartDay(day)
    suspend fun updateActivityConfig(
        type: ActivityType,
        name: String,
        iconKey: ActivityIconKey,
        category: com.example.model.ActivityCategory = type.defaultCategory
    ) = settingsDataStore.updateActivityConfig(type, name, iconKey, category)
    suspend fun resetActivityConfigs() = settingsDataStore.resetActivityConfigs()

    suspend fun setSocialReminderVibrateEnabled(enabled: Boolean) =
        settingsDataStore.setSocialReminderVibrateEnabled(enabled)

    suspend fun updateEconomyConfig(config: EconomyConfig): EconomyReconciliationResult {
        settingsDataStore.updateEconomyConfig(config)
        return reconcileEconomy(emitAnimations = false)
    }
}
