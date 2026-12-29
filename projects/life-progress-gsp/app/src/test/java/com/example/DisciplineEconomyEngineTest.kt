package com.example

import com.example.data.RewardBenefitEntity
import com.example.data.RewardClaimEntity
import com.example.data.RewardCycleEntity
import com.example.data.RewardEntity
import com.example.data.RewardReservationEntity
import com.example.data.SessionEntity
import com.example.data.StudyChallengeEntity
import com.example.data.TransactionEntity
import com.example.domain.DisciplineEconomyEngine
import com.example.model.ActivityType
import com.example.model.ConcentrationLevel
import com.example.model.EconomyAnimationEvent
import com.example.model.EconomyConfig
import com.example.model.LocalDay
import com.example.model.PenaltySource
import com.example.model.RewardDisplayStatus
import com.example.model.TransactionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import java.util.UUID

class DisciplineEconomyEngineTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val baseDay = LocalDay(2026, 11, 1)

    private fun makeSession(
        day: LocalDay,
        activity: ActivityType,
        startHour: Int,
        startMinute: Int,
        durationMinutes: Int,
        concentration: ConcentrationLevel = ConcentrationLevel.NORMAL,
        id: String = UUID.randomUUID().toString(),
        createdAt: Long? = null
    ): SessionEntity {
        val startMs = day.startOfDayMillis(utc) + (startHour * 60L + startMinute) * 60_000L
        val endMs = startMs + durationMinutes * 60_000L
        return SessionEntity(
            id = id,
            activityType = activity.storageKey,
            startDateTime = startMs,
            endDateTime = endMs,
            durationMinutes = durationMinutes,
            concentrationLevel = concentration.storageKey,
            concentrationMultiplier = concentration.multiplier,
            createdAt = createdAt ?: endMs,
            updatedAt = createdAt ?: endMs
        )
    }

    /**
     * Simulates an atomic Reward Economy 4.0 claim:
     * - Deducts reward cost from wallet via REWARD_CLAIM transaction
     * - Persists permanent RewardClaimEntity + RewardReservationEntity + Benefits
     * - Closes the active RewardCycleEntity (COMPLETED) and opens Cycle #(N+1) (ACTIVE)
     */
    private fun executeCycleRewardClaim(
        rewardId: String,
        selectedRewardDate: LocalDay,
        balanceBefore: Double,
        claimedAt: Long,
        activeCycle: RewardCycleEntity,
        existingTx: MutableList<TransactionEntity>,
        existingClaims: MutableList<RewardClaimEntity>,
        existingReservations: MutableList<RewardReservationEntity>,
        existingBenefits: MutableList<RewardBenefitEntity>,
        existingCycles: MutableList<RewardCycleEntity>
    ): RewardClaimEntity {
        val isR1 = rewardId == RewardEntity.ID_CHEAT_DAY_LITE
        val cost = if (isR1) DisciplineEconomyEngine.REWARD_1_COST else DisciplineEconomyEngine.REWARD_2_COST
        val rewardName = if (isR1) "Cheat Day Lite" else "Premium Celebration"
        val reqSummary = if (isR1) "100h Study + 20.00 Money" else "150h Study + 30.00 Money"
        val nextBal = DisciplineEconomyEngine.round3(balanceBefore - cost)

        val txId = UUID.randomUUID().toString()
        existingTx += TransactionEntity(
            id = txId,
            type = TransactionCategory.REWARD_CLAIM.storageKey,
            amount = -cost,
            description = "Claimed $rewardName for ${selectedRewardDate.isoString} (Cycle #${activeCycle.cycleNumber})",
            referenceSessionIds = "$rewardId:${selectedRewardDate.isoString}",
            previousBalance = balanceBefore,
            newBalance = nextBal,
            createdAt = claimedAt
        )

        val resId = UUID.randomUUID().toString()
        val reservation = RewardReservationEntity(
            id = resId,
            rewardId = rewardId,
            amountPaid = cost,
            claimedAt = claimedAt,
            selectedDate = selectedRewardDate.isoString,
            status = RewardReservationEntity.STATUS_RESERVED,
            activationAcknowledged = false
        )
        existingReservations += reservation
        existingBenefits += DisciplineEconomyEngine.createBenefitsForReservation(reservation)

        val claim = RewardClaimEntity(
            id = resId,
            rewardId = rewardId,
            amountSpent = cost,
            claimedAt = claimedAt,
            benefitStart = null,
            benefitEnd = null,
            status = RewardReservationEntity.STATUS_RESERVED,
            cycleId = activeCycle.id,
            cycleNumber = activeCycle.cycleNumber,
            selectedRewardDate = selectedRewardDate.isoString,
            activatedAt = null,
            completedAt = null,
            transactionId = txId,
            cycleStudyMinutes = activeCycle.studyMinutes,
            cycleEarnedMoney = activeCycle.eligibleEarnedMoney,
            rewardName = rewardName,
            unlockRequirementSummary = reqSummary
        )
        existingClaims += claim

        val claimDay = LocalDay.fromEpochMillis(claimedAt, utc)
        val closedCycle = activeCycle.copy(
            endDate = claimDay.isoString,
            status = RewardCycleEntity.STATUS_COMPLETED,
            claimedRewardId = rewardId
        )
        val nextCycleNum = activeCycle.cycleNumber + 1
        val newCycle = RewardCycleEntity(
            id = "cycle_$nextCycleNum",
            cycleNumber = nextCycleNum,
            startTimestampMillis = claimedAt,
            startDate = claimDay.isoString,
            endDate = null,
            studyMinutes = 0,
            eligibleEarnedMoney = 0.0,
            status = RewardCycleEntity.STATUS_ACTIVE,
            claimedRewardId = null
        )

        val idx = existingCycles.indexOfFirst { it.id == activeCycle.id }
        if (idx >= 0) existingCycles[idx] = closedCycle else existingCycles += closedCycle
        existingCycles += newCycle

        return claim
    }

    // -------------------------------------------------------------------------
    // TEST A — SOCIAL MEDIA PENALTY SYSTEM (COMBINED IG + YT 2h ALLOWANCE)
    // -------------------------------------------------------------------------

    @Test
    fun testA_socialMediaPenalty_exactTableNormalAndExcessAggregationAndDeleteReversal() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)
        val table = listOf(
            // minutes -> (normalPenalty, excessPenalty, totalPenalty)
            9 to Triple(0.00, 0.00, 0.00),
            10 to Triple(0.05, 0.00, 0.05),
            30 to Triple(0.15, 0.00, 0.15),
            60 to Triple(0.30, 0.00, 0.30),
            90 to Triple(0.45, 0.00, 0.45),
            120 to Triple(0.60, 0.00, 0.60),
            129 to Triple(0.60, 0.00, 0.60),
            130 to Triple(0.60, 0.25, 0.85),
            140 to Triple(0.60, 0.50, 1.10),
            150 to Triple(0.60, 0.75, 1.35),
            180 to Triple(0.60, 1.50, 2.10)
        )

        for ((minutes, expected) in table) {
            val (expNormal, expExcess, expTotal) = expected
            val r = DisciplineEconomyEngine.reconcile(
                sessions = listOf(makeSession(baseDay, ActivityType.INSTAGRAM, 12, 0, minutes)),
                existingTransactions = emptyList(),
                existingChallenges = emptyList(),
                existingClaims = emptyList(),
                config = config,
                today = baseDay,
                nowMillis = baseDay.startOfDayMillis(utc) + 22 * 3600_000L,
                timeZone = utc
            )
            val social = r.snapshot.todaySocialMedia
            assertEquals("Social normal penalty for ${minutes}m", expNormal, social.normalPenaltyAmount, 0.0001)
            assertEquals("Social excess penalty for ${minutes}m", expExcess, social.excessPenaltyAmount, 0.0001)
            assertEquals("Social total penalty for ${minutes}m", expTotal, social.penaltyAmount, 0.0001)
            assertEquals("Wallet balance for ${minutes}m social", -expTotal, r.snapshot.wallet.balance, 0.0001)
        }

        // Aggregating multiple Instagram sessions on the same day (70m + 60m = 130m -> 0.60 normal + 0.25 excess = 0.85)
        val s1 = makeSession(baseDay, ActivityType.INSTAGRAM, 10, 0, 70, id = "ig1")
        val s2 = makeSession(baseDay, ActivityType.INSTAGRAM, 15, 0, 60, id = "ig2")
        val rAgg = DisciplineEconomyEngine.reconcile(
            sessions = listOf(s1, s2),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 20 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.60, rAgg.snapshot.todaySocialMedia.normalPenaltyAmount, 0.0001)
        assertEquals(0.25, rAgg.snapshot.todaySocialMedia.excessPenaltyAmount, 0.0001)
        assertEquals(0.85, rAgg.snapshot.todaySocialMedia.penaltyAmount, 0.0001)
        assertTrue(rAgg.triggeredEvents.any {
            it is EconomyAnimationEvent.MoneyLost &&
                it.source == PenaltySource.SOCIAL_MEDIA &&
                it.amountLost == 0.85
        })

        // Delete s2 (leaving 70m -> 0.35 normal, 0.00 excess) -> immutable CORRECTION refunds +0.50
        val rDel = DisciplineEconomyEngine.reconcile(
            sessions = listOf(s1),
            existingTransactions = rAgg.newTransactions,
            existingChallenges = listOf(rAgg.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 21 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.35, rDel.snapshot.todaySocialMedia.penaltyAmount, 0.0001)
        assertEquals(-0.35, rDel.snapshot.wallet.balance, 0.0001)
        assertEquals(TransactionCategory.CORRECTION.storageKey, rDel.newTransactions.last().type)
        assertEquals(0.50, rDel.newTransactions.last().amount, 0.0001)
    }

    // -------------------------------------------------------------------------
    // TEST B — VIDEO GAME PENALTY SYSTEM (REWARD ECONOMY 4.0: 1-HOUR THRESHOLD)
    // -------------------------------------------------------------------------

    @Test
    fun testB_gamingPenalty_exact1HourThresholdTableAndIndependenceFromSocialMedia() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)
        val table = listOf(
            // minutes -> (normalPenalty, excessPenalty, totalPenalty)
            9 to Triple(0.000, 0.000, 0.000),
            10 to Triple(0.025, 0.000, 0.025),
            20 to Triple(0.050, 0.000, 0.050),
            30 to Triple(0.075, 0.000, 0.075),
            40 to Triple(0.100, 0.000, 0.100),
            50 to Triple(0.125, 0.000, 0.125),
            60 to Triple(0.150, 0.000, 0.150),
            69 to Triple(0.150, 0.000, 0.150),
            70 to Triple(0.150, 0.250, 0.400),
            80 to Triple(0.150, 0.500, 0.650),
            90 to Triple(0.150, 0.750, 0.900),
            120 to Triple(0.150, 1.500, 1.650)
        )

        for ((minutes, expected) in table) {
            val (expNormal, expExcess, expTotal) = expected
            val r = DisciplineEconomyEngine.reconcile(
                sessions = listOf(makeSession(baseDay, ActivityType.VIDEO_GAMES, 14, 0, minutes)),
                existingTransactions = emptyList(),
                existingChallenges = emptyList(),
                existingClaims = emptyList(),
                config = config,
                today = baseDay,
                nowMillis = baseDay.startOfDayMillis(utc) + 22 * 3600_000L,
                timeZone = utc
            )
            val gaming = r.snapshot.todayGaming
            assertEquals("Gaming normal penalty for ${minutes}m", expNormal, gaming.normalPenaltyAmount, 0.0001)
            assertEquals("Gaming excess penalty for ${minutes}m", expExcess, gaming.excessPenaltyAmount, 0.0001)
            assertEquals("Gaming total penalty for ${minutes}m", expTotal, gaming.penaltyAmount, 0.0001)
            assertEquals("Wallet balance for ${minutes}m gaming", -expTotal, r.snapshot.wallet.balance, 0.0001)
            assertEquals(minutes > 60, gaming.isLimitExceeded)
        }

        // Combined day: 1h IG + 1h YT (2h combined social = 0.60, NOT excess) + 1h Gaming (0.15, NOT excess) -> -0.75 total
        val rCombined = DisciplineEconomyEngine.reconcile(
            sessions = listOf(
                makeSession(baseDay, ActivityType.INSTAGRAM, 10, 0, 60),
                makeSession(baseDay, ActivityType.YOUTUBE, 12, 0, 60),
                makeSession(baseDay, ActivityType.VIDEO_GAMES, 14, 0, 60)
            ),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 23 * 3600_000L,
            timeZone = utc
        )
        assertEquals(120, rCombined.snapshot.todaySocialMedia.totalUsageMinutes)
        assertEquals(0.60, rCombined.snapshot.todaySocialMedia.penaltyAmount, 0.0001)
        assertEquals(0.00, rCombined.snapshot.todaySocialMedia.excessPenaltyAmount, 0.0001)
        assertEquals(60, rCombined.snapshot.todayGaming.totalUsageMinutes)
        assertEquals(0.15, rCombined.snapshot.todayGaming.penaltyAmount, 0.0001)
        assertEquals(0.00, rCombined.snapshot.todayGaming.excessPenaltyAmount, 0.0001)
        assertEquals(-0.75, rCombined.snapshot.wallet.balance, 0.0001)

        // Multiple gaming sessions on the same day aggregate (40m + 40m = 80m -> 0.15 + 0.50 = 0.65)
        val rMultiGame = DisciplineEconomyEngine.reconcile(
            sessions = listOf(
                makeSession(baseDay, ActivityType.VIDEO_GAMES, 11, 0, 40),
                makeSession(baseDay, ActivityType.VIDEO_GAMES, 16, 0, 40)
            ),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 22 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.15, rMultiGame.snapshot.todayGaming.normalPenaltyAmount, 0.0001)
        assertEquals(0.50, rMultiGame.snapshot.todayGaming.excessPenaltyAmount, 0.0001)
        assertEquals(0.65, rMultiGame.snapshot.todayGaming.penaltyAmount, 0.0001)
    }

    // -------------------------------------------------------------------------
    // TEST C — STUDY CONCENTRATION MULTIPLIERS & MILESTONE INTEGRITY
    // -------------------------------------------------------------------------

    @Test
    fun testC_studyConcentrationMultipliers_exactRatesOverlapSafetyAndMilestoneHoursUninflated() {
        assertEquals(0.20, DisciplineEconomyEngine.studySessionEarnings(60, ConcentrationLevel.NORMAL), 0.0001)
        assertEquals(0.21, DisciplineEconomyEngine.studySessionEarnings(60, ConcentrationLevel.MEDIUM), 0.0001)
        assertEquals(0.22, DisciplineEconomyEngine.studySessionEarnings(60, ConcentrationLevel.HIGH), 0.0001)
        assertEquals(0.44, DisciplineEconomyEngine.studySessionEarnings(120, ConcentrationLevel.HIGH), 0.0001)
        assertEquals(1.10, DisciplineEconomyEngine.studySessionEarnings(300, ConcentrationLevel.HIGH), 0.0001)

        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)
        val sessions = listOf(
            makeSession(baseDay, ActivityType.STUDY, 8, 0, 60, ConcentrationLevel.NORMAL),
            makeSession(baseDay, ActivityType.STUDY, 10, 0, 60, ConcentrationLevel.MEDIUM),
            makeSession(baseDay, ActivityType.STUDY, 13, 0, 120, ConcentrationLevel.HIGH)
        )
        val r = DisciplineEconomyEngine.reconcile(
            sessions = sessions,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 18 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.85, r.snapshot.wallet.balance, 0.0001)
        assertEquals(0.80, r.snapshot.walletBreakdown.totalBaseStudyEarnings, 0.0001)
        assertEquals(0.05, r.snapshot.walletBreakdown.totalConcentrationBonuses, 0.0001)
        assertEquals(240, r.snapshot.milestone1.completedStudyMinutes)
        assertEquals(240, r.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(240, r.snapshot.cycleProgress.lifetimeStudyMinutes)
        assertEquals(0.85, r.snapshot.cycleProgress.cycleEligibleEarnedMoney, 0.0001)
        assertEquals(0.85, r.snapshot.cycleProgress.lifetimeEarnedMoney, 0.0001)

        // Overlapping study sessions: 09:00-12:00 (3h High) + 11:00-14:00 (3h Normal) -> merged 5h (300m)
        val overlap = listOf(
            makeSession(baseDay, ActivityType.STUDY, 9, 0, 180, ConcentrationLevel.HIGH),
            makeSession(baseDay, ActivityType.STUDY, 11, 0, 180, ConcentrationLevel.NORMAL)
        )
        val rOverlap = DisciplineEconomyEngine.reconcile(
            sessions = overlap,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 15 * 3600_000L,
            timeZone = utc
        )
        assertEquals(300, rOverlap.snapshot.milestone1.completedStudyMinutes)
        assertEquals(1.06, rOverlap.snapshot.wallet.balance, 0.0001)
    }

    // -------------------------------------------------------------------------
    // TEST D — NEGATIVE BALANCE SUPPORT & REWARD LOCKOUT
    // -------------------------------------------------------------------------

    @Test
    fun testD_negativeBalance_allowsDebtCalculatesRecoveryAndBlocksRewards() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)
        val study30m = makeSession(baseDay, ActivityType.STUDY, 8, 0, 30, ConcentrationLevel.NORMAL, id = "st_30")
        val r1 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(study30m),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 9 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.10, r1.snapshot.wallet.balance, 0.0001)

        val ig50m = makeSession(baseDay, ActivityType.INSTAGRAM, 10, 0, 50, id = "ig_50")
        val r2 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(study30m, ig50m),
            existingTransactions = r1.newTransactions,
            existingChallenges = listOf(r1.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 11 * 3600_000L,
            timeZone = utc,
            triggeredSession = ig50m
        )
        assertEquals(-0.15, r2.snapshot.wallet.balance, 0.0001)
        assertTrue(r2.snapshot.walletBreakdown.isNegative)
        assertEquals(0.15, r2.snapshot.walletBreakdown.amountToReturnToZero, 0.0001)
        assertFalse(r2.snapshot.canClaimReward1)
        assertFalse(r2.snapshot.canClaimReward2)
    }

    // -------------------------------------------------------------------------
    // TEST E — HISTORICAL EDIT OF CONCENTRATION & DURATION
    // -------------------------------------------------------------------------

    @Test
    fun testE_historicalEditFrom2hHighTo1hNormal_correctsNetEarningsTo020WithoutDoubleCounting() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)
        val initial = makeSession(baseDay, ActivityType.STUDY, 9, 0, 120, ConcentrationLevel.HIGH, id = "edit_s1")

        val r1 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(initial),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 12 * 3600_000L,
            timeZone = utc,
            triggeredSession = initial
        )
        assertEquals(0.44, r1.snapshot.wallet.balance, 0.0001)

        val edited = makeSession(baseDay, ActivityType.STUDY, 9, 0, 60, ConcentrationLevel.NORMAL, id = "edit_s1")
        val r2 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(edited),
            existingTransactions = r1.newTransactions,
            existingChallenges = listOf(r1.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 13 * 3600_000L,
            timeZone = utc,
            triggeredSession = edited
        )
        assertEquals(0.20, r2.snapshot.wallet.balance, 0.0001)
        assertEquals(1, r2.newTransactions.size)
        assertEquals(TransactionCategory.CORRECTION.storageKey, r2.newTransactions.first().type)
        assertEquals(-0.24, r2.newTransactions.first().amount, 0.0001)
        assertEquals(60, r2.snapshot.milestone1.completedStudyMinutes)

        val r3 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(edited),
            existingTransactions = r1.newTransactions + r2.newTransactions,
            existingChallenges = listOf(r2.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 14 * 3600_000L,
            timeZone = utc
        )
        assertTrue(r3.newTransactions.isEmpty())
        assertEquals(0.20, r3.snapshot.wallet.balance, 0.0001)
    }

    // -------------------------------------------------------------------------
    // TEST F & G — COMBINED IG+YT & MULTI-DAY FIFO STUDY DEFICIT COMPENSATION
    // -------------------------------------------------------------------------

    @Test
    fun testF_combinedInstagramAndYoutubePenalty_exactExamplesAndNoDoubleDeduction() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)

        val ex1 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(
                makeSession(baseDay, ActivityType.INSTAGRAM, 10, 0, 80),
                makeSession(baseDay, ActivityType.YOUTUBE, 15, 0, 50)
            ),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 20 * 3600_000L,
            timeZone = utc
        )
        assertEquals(130, ex1.snapshot.todaySocialMedia.totalUsageMinutes)
        assertEquals(0.60, ex1.snapshot.todaySocialMedia.normalPenaltyAmount, 0.0001)
        assertEquals(0.25, ex1.snapshot.todaySocialMedia.excessPenaltyAmount, 0.0001)
        assertEquals(0.85, ex1.snapshot.todaySocialMedia.penaltyAmount, 0.0001)

        val ex2 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(
                makeSession(baseDay, ActivityType.INSTAGRAM, 10, 0, 60),
                makeSession(baseDay, ActivityType.YOUTUBE, 15, 0, 60)
            ),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 20 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.60, ex2.snapshot.todaySocialMedia.penaltyAmount, 0.0001)

        val ex3 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(
                makeSession(baseDay, ActivityType.INSTAGRAM, 10, 0, 30),
                makeSession(baseDay, ActivityType.YOUTUBE, 15, 0, 40)
            ),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay,
            nowMillis = baseDay.startOfDayMillis(utc) + 20 * 3600_000L,
            timeZone = utc
        )
        assertEquals(0.35, ex3.snapshot.todaySocialMedia.penaltyAmount, 0.0001)
    }

    @Test
    fun testG_multiDayFifoStudyDeficitCompensation_preservesOriginDatesAndClearsOldestFirst() {
        val nov24 = LocalDay(2026, 11, 24)
        val nov25 = LocalDay(2026, 11, 25)
        val nov26 = LocalDay(2026, 11, 26)
        val config = EconomyConfig(challenge1StartDateIso = nov24.isoString)

        val priorSessions = listOf(
            makeSession(nov24, ActivityType.STUDY, 9, 0, 210),
            makeSession(nov25, ActivityType.STUDY, 9, 0, 180)
        )

        val morningNov26 = DisciplineEconomyEngine.reconcile(
            sessions = priorSessions,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = nov26,
            nowMillis = nov26.startOfDayMillis(utc) + 8 * 3600_000L,
            timeZone = utc
        )
        val tMorning = morningNov26.snapshot.todayStudyTarget
        assertEquals(210, tMorning.previousDeficitMinutes)
        assertEquals(510, tMorning.totalRequiredMinutes)
        assertEquals(2, tMorning.initialDayDeficits.size)

        val eveningNov26 = DisciplineEconomyEngine.reconcile(
            sessions = priorSessions + makeSession(nov26, ActivityType.STUDY, 9, 0, 420),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = nov26,
            nowMillis = nov26.startOfDayMillis(utc) + 19 * 3600_000L,
            timeZone = utc
        )
        val tEvening = eveningNov26.snapshot.todayStudyTarget
        assertEquals(120, tEvening.deficitClearedTodayMinutes)
        assertEquals(1, tEvening.outstandingDeficits.size)
        assertEquals(nov25, tEvening.outstandingDeficits[0].originDate)
        assertEquals(90, tEvening.outstandingDeficits[0].remainingMinutes)
    }

    // -------------------------------------------------------------------------
    // TEST H & I — SCHEDULED REWARD DAYS (PRESERVED IN REWARD ECONOMY 4.0)
    // -------------------------------------------------------------------------

    @Test
    fun testH_reward01ScheduledLifecycle_dormantOnClaim_activeOnSelectedDate_3hMin_2hExempt_expiresNextDay() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)
        val studyM1 = (0 until 10).map { offset ->
            makeSession(baseDay.plusDays(offset), ActivityType.STUDY, 8, 0, 600)
        }
        val day10 = baseDay.plusDays(9)
        val rewardDay = day10.plusDays(4)
        val dayBeforeReward = rewardDay.minusDays(1)
        val dayAfterReward = rewardDay.plusDays(1)
        val claimTime = day10.startOfDayMillis(utc) + 19 * 3600_000L

        val initial = DisciplineEconomyEngine.reconcile(
            sessions = studyM1,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = day10,
            nowMillis = claimTime,
            timeZone = utc
        )

        val ledger = initial.newTransactions.toMutableList()
        val claims = mutableListOf<RewardClaimEntity>()
        val reservations = mutableListOf<RewardReservationEntity>()
        val benefits = mutableListOf<RewardBenefitEntity>()
        val cycles = initial.updatedCycles.toMutableList()

        executeCycleRewardClaim(
            rewardId = RewardEntity.ID_CHEAT_DAY_LITE,
            selectedRewardDate = rewardDay,
            balanceBefore = initial.snapshot.wallet.balance,
            claimedAt = claimTime + 1000L,
            activeCycle = initial.snapshot.activeCycleEntity,
            existingTx = ledger,
            existingClaims = claims,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )

        // 1. On Claim Day: Reward Day is dormant (normal 5h study min, normal social penalty), Cycle #2 is fresh (LOCKED)
        val onClaimDay = DisciplineEconomyEngine.reconcile(
            sessions = studyM1 + makeSession(day10, ActivityType.INSTAGRAM, 20, 0, 60),
            existingTransactions = ledger,
            existingChallenges = emptyList(),
            existingClaims = claims,
            config = config,
            today = day10,
            nowMillis = day10.startOfDayMillis(utc) + 21 * 3600_000L,
            timeZone = utc,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )
        assertEquals(2, onClaimDay.snapshot.cycleProgress.cycleNumber)
        assertEquals(RewardDisplayStatus.LOCKED, onClaimDay.snapshot.reward1DisplayStatus)
        assertEquals(RewardDisplayStatus.LOCKED, onClaimDay.snapshot.reward2DisplayStatus)
        assertEquals(null, onClaimDay.snapshot.activeRewardToday)
        assertEquals(300, onClaimDay.snapshot.todayStudyTarget.normalTargetMinutes)
        assertFalse(onClaimDay.snapshot.todaySocialMedia.isReward01ExemptDay)
        assertEquals(0.30, onClaimDay.snapshot.todaySocialMedia.penaltyAmount, 0.0001)
        assertEquals(RewardDisplayStatus.RESERVED, onClaimDay.snapshot.rewardClaimHistory.first().effectiveStatus)

        // 2. On Selected Reward Day: ACTIVE_TODAY, 3h study min + preserved prior 1h deficit, 2h combined social exempt
        val fullDaysBetween = listOf(
            makeSession(day10.plusDays(1), ActivityType.STUDY, 8, 0, 300),
            makeSession(day10.plusDays(2), ActivityType.STUDY, 8, 0, 300),
            makeSession(dayBeforeReward, ActivityType.STUDY, 8, 0, 240), // 60m deficit preserved!
            makeSession(rewardDay, ActivityType.INSTAGRAM, 11, 0, 100),
            makeSession(rewardDay, ActivityType.YOUTUBE, 14, 0, 80)
        )
        val onRewardDay = DisciplineEconomyEngine.reconcile(
            sessions = studyM1 + fullDaysBetween,
            existingTransactions = ledger,
            existingChallenges = emptyList(),
            existingClaims = claims,
            config = config,
            today = rewardDay,
            nowMillis = rewardDay.startOfDayMillis(utc) + 16 * 3600_000L,
            timeZone = utc,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )
        assertEquals(RewardDisplayStatus.ACTIVE_TODAY, onRewardDay.snapshot.reward1DisplayStatus)
        assertTrue(onRewardDay.snapshot.activeRewardToday != null)
        assertTrue(onRewardDay.snapshot.activeRewardToday!!.isCheatDayLite)
        assertEquals(180, onRewardDay.snapshot.todayStudyTarget.normalTargetMinutes)
        assertEquals(60, onRewardDay.snapshot.todayStudyTarget.previousDeficitMinutes)
        assertEquals(240, onRewardDay.snapshot.todayStudyTarget.totalRequiredMinutes)
        assertTrue(onRewardDay.snapshot.todaySocialMedia.isReward01ExemptDay)
        assertEquals(120, onRewardDay.snapshot.todaySocialMedia.exemptUsageMinutes)
        assertEquals(0.00, onRewardDay.snapshot.todaySocialMedia.normalPenaltyAmount, 0.0001)
        assertEquals(1.50, onRewardDay.snapshot.todaySocialMedia.excessPenaltyAmount, 0.0001)
        assertTrue(onRewardDay.triggeredEvents.any { it is EconomyAnimationEvent.RewardDayActivated && it.isCheatDayLite })
        assertEquals(RewardDisplayStatus.ACTIVE_TODAY, onRewardDay.snapshot.rewardClaimHistory.first().effectiveStatus)

        // 3. Day After Reward Day: reservation COMPLETED, benefits EXPIRED, normal 5h study min restored
        val ackRes = onRewardDay.updatedReservations.map { it.copy(activationAcknowledged = true) }
        val onDayAfter = DisciplineEconomyEngine.reconcile(
            sessions = studyM1 + fullDaysBetween + makeSession(dayAfterReward, ActivityType.INSTAGRAM, 12, 0, 60),
            existingTransactions = ledger,
            existingChallenges = emptyList(),
            existingClaims = onRewardDay.updatedClaims,
            config = config,
            today = dayAfterReward,
            nowMillis = dayAfterReward.startOfDayMillis(utc) + 15 * 3600_000L,
            timeZone = utc,
            existingReservations = ackRes,
            existingBenefits = onRewardDay.updatedBenefits,
            existingCycles = onRewardDay.updatedCycles
        )
        assertEquals(null, onDayAfter.snapshot.activeRewardToday)
        assertTrue(onDayAfter.updatedBenefits.all { it.status == RewardBenefitEntity.STATUS_EXPIRED })
        assertEquals(300, onDayAfter.snapshot.todayStudyTarget.normalTargetMinutes)
        assertEquals(0.30, onDayAfter.snapshot.todaySocialMedia.penaltyAmount, 0.0001)
        assertEquals(RewardDisplayStatus.COMPLETED, onDayAfter.snapshot.rewardClaimHistory.first().effectiveStatus)
    }

    // -------------------------------------------------------------------------
    // TEST J — REWARD ECONOMY 4.0: INDEPENDENT REWARD MILESTONES MATRIX
    // -------------------------------------------------------------------------

    @Test
    fun testJ_independentRewardMilestones_unlockMatrixWithoutDependency() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)

        // Case 1: 100h study + 20.00 M -> Reward 01 CLAIMABLE, Reward 02 IN_PROGRESS (cannot claim)
        val study100h = (0 until 10).map { d ->
            makeSession(baseDay.plusDays(d), ActivityType.STUDY, 8, 0, 600)
        }
        val r100h = DisciplineEconomyEngine.reconcile(
            sessions = study100h,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay.plusDays(9),
            nowMillis = baseDay.plusDays(9).startOfDayMillis(utc) + 21 * 3600_000L,
            timeZone = utc
        )
        assertTrue(r100h.snapshot.canClaimReward1)
        assertFalse(r100h.snapshot.canClaimReward2)
        assertEquals(RewardDisplayStatus.CLAIMABLE, r100h.snapshot.reward1DisplayStatus)
        assertEquals(RewardDisplayStatus.IN_PROGRESS, r100h.snapshot.reward2DisplayStatus)
        assertEquals(3000, r100h.snapshot.reward2Progress.remainingStudyMinutes) // 50h remaining
        assertEquals(10.00, r100h.snapshot.reward2Progress.remainingMoney, 0.001)

        // Case 2: 150h study + 30.00 M (WITHOUT ever claiming Reward 01!) -> BOTH Reward 01 AND Reward 02 CLAIMABLE!
        val study150h = (0 until 15).map { d ->
            makeSession(baseDay.plusDays(d), ActivityType.STUDY, 8, 0, 600)
        }
        val r150h = DisciplineEconomyEngine.reconcile(
            sessions = study150h,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay.plusDays(14),
            nowMillis = baseDay.plusDays(14).startOfDayMillis(utc) + 21 * 3600_000L,
            timeZone = utc
        )
        assertTrue(r150h.snapshot.canClaimReward1)
        assertTrue(r150h.snapshot.canClaimReward2)
        assertEquals(RewardDisplayStatus.CLAIMABLE, r150h.snapshot.reward1DisplayStatus)
        assertEquals(RewardDisplayStatus.CLAIMABLE, r150h.snapshot.reward2DisplayStatus)
        assertFalse(r150h.snapshot.milestone2.isExpired)
        assertTrue(r150h.triggeredEvents.any { it is EconomyAnimationEvent.SecondMilestoneCompleted })

        // Case 3: 150h study (30.00 M gross) minus 5.00 M gaming penalties = 25.00 M net -> R1 CLAIMABLE, R2 LOCKED/IN_PROGRESS!
        // 150m gaming on 1 day: normal 60m (0.15) + excess 90m (9*0.25=2.25) = 2.40. Let's add 2 days of 150m gaming + 1 day of 30m social (~4.95+ penalty -> net < 30.00)
        val heavyPenalties = listOf(
            makeSession(baseDay.plusDays(0), ActivityType.VIDEO_GAMES, 19, 0, 150), // -2.40
            makeSession(baseDay.plusDays(1), ActivityType.VIDEO_GAMES, 19, 0, 150), // -2.40
            makeSession(baseDay.plusDays(2), ActivityType.INSTAGRAM, 19, 0, 40)     // -0.20 => total -5.00
        )
        val r150hWithPenalties = DisciplineEconomyEngine.reconcile(
            sessions = study150h + heavyPenalties,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay.plusDays(14),
            nowMillis = baseDay.plusDays(14).startOfDayMillis(utc) + 22 * 3600_000L,
            timeZone = utc
        )
        assertEquals(9000, r150hWithPenalties.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(25.00, r150hWithPenalties.snapshot.cycleProgress.cycleEligibleEarnedMoney, 0.001)
        assertTrue(r150hWithPenalties.snapshot.canClaimReward1)
        assertFalse(r150hWithPenalties.snapshot.canClaimReward2)
        assertEquals(5.00, r150hWithPenalties.snapshot.reward2Progress.remainingMoney, 0.001)

        // Case 4: 95h HIGH focus study (95h * 0.22 = 20.90 M) -> Money >= 20.00 M, Study < 100h -> CANNOT claim R1!
        val study95hHigh = (0 until 9).map { d ->
            makeSession(baseDay.plusDays(d), ActivityType.STUDY, 8, 0, 600, ConcentrationLevel.HIGH)
        } + makeSession(baseDay.plusDays(9), ActivityType.STUDY, 8, 0, 300, ConcentrationLevel.HIGH)
        val r95hHigh = DisciplineEconomyEngine.reconcile(
            sessions = study95hHigh,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = baseDay.plusDays(9),
            nowMillis = baseDay.plusDays(9).startOfDayMillis(utc) + 20 * 3600_000L,
            timeZone = utc
        )
        assertEquals(5700, r95hHigh.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(20.90, r95hHigh.snapshot.cycleProgress.cycleEligibleEarnedMoney, 0.001)
        assertFalse(r95hHigh.snapshot.canClaimReward1)
        assertEquals(300, r95hHigh.snapshot.reward1Progress.remainingStudyMinutes)
    }

    // -------------------------------------------------------------------------
    // TEST K — COMPLETE REWARD-CYCLE RESET, PRESERVATION & PERMANENT CLAIM HISTORY
    // -------------------------------------------------------------------------

    @Test
    fun testK_claimingRewardResetsCycleOnly_preservesWalletLifetimeAndAccumulatesPermanentHistory() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString)

        // Cycle #1: Study 150h with HIGH focus -> 33.00 M earned! Both R1 and R2 claimable.
        val cycle1Sessions = (0 until 15).map { d ->
            makeSession(baseDay.plusDays(d), ActivityType.STUDY, 8, 0, 600, ConcentrationLevel.HIGH)
        }
        val day15 = baseDay.plusDays(14)
        val claim1Time = day15.startOfDayMillis(utc) + 20 * 3600_000L

        val rCycle1Ready = DisciplineEconomyEngine.reconcile(
            sessions = cycle1Sessions,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = day15,
            nowMillis = claim1Time,
            timeZone = utc
        )
        assertEquals(1, rCycle1Ready.snapshot.cycleProgress.cycleNumber)
        assertEquals(9000, rCycle1Ready.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(33.00, rCycle1Ready.snapshot.wallet.balance, 0.001)
        assertTrue(rCycle1Ready.snapshot.canClaimReward1)
        assertTrue(rCycle1Ready.snapshot.canClaimReward2)

        val allSessions = cycle1Sessions.toMutableList()
        val ledger = rCycle1Ready.newTransactions.toMutableList()
        val claims = mutableListOf<RewardClaimEntity>()
        val reservations = mutableListOf<RewardReservationEntity>()
        val benefits = mutableListOf<RewardBenefitEntity>()
        val cycles = rCycle1Ready.updatedCycles.toMutableList()

        // Claim #1: Claim Reward 02 DIRECTLY (without ever claiming Reward 01!) -> costs 30.00 M, wallet stays 3.00 M!
        executeCycleRewardClaim(
            rewardId = RewardEntity.ID_PREMIUM_CELEBRATION,
            selectedRewardDate = day15.plusDays(3),
            balanceBefore = rCycle1Ready.snapshot.wallet.balance,
            claimedAt = claim1Time + 1000L,
            activeCycle = rCycle1Ready.snapshot.activeCycleEntity,
            existingTx = ledger,
            existingClaims = claims,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )

        val rAfterClaim1 = DisciplineEconomyEngine.reconcile(
            sessions = allSessions,
            existingTransactions = ledger,
            existingChallenges = emptyList(),
            existingClaims = claims,
            config = config,
            today = day15,
            nowMillis = claim1Time + 5000L,
            timeZone = utc,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )
        // Verify Cycle #2 is fresh & BOTH rewards are LOCKED
        assertEquals(2, rAfterClaim1.snapshot.cycleProgress.cycleNumber)
        assertEquals(0, rAfterClaim1.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(0.0, rAfterClaim1.snapshot.cycleProgress.cycleEligibleEarnedMoney, 0.001)
        assertFalse(rAfterClaim1.snapshot.canClaimReward1)
        assertFalse(rAfterClaim1.snapshot.canClaimReward2)
        assertEquals(RewardDisplayStatus.LOCKED, rAfterClaim1.snapshot.reward1DisplayStatus)
        assertEquals(RewardDisplayStatus.LOCKED, rAfterClaim1.snapshot.reward2DisplayStatus)
        // Verify wallet balance (3.00 M), lifetime study (150h), and lifetime earned (33.00 M) are PRESERVED!
        assertEquals(3.00, rAfterClaim1.snapshot.wallet.balance, 0.001)
        assertEquals(9000, rAfterClaim1.snapshot.cycleProgress.lifetimeStudyMinutes)
        assertEquals(33.00, rAfterClaim1.snapshot.cycleProgress.lifetimeEarnedMoney, 0.001)
        assertEquals(1, rAfterClaim1.snapshot.rewardClaimHistory.size)
        assertEquals(1, rAfterClaim1.snapshot.rewardClaimHistory[0].claimNumber)
        assertEquals("Premium Celebration", rAfterClaim1.snapshot.rewardClaimHistory[0].rewardName)
        assertEquals(1, rAfterClaim1.snapshot.rewardClaimHistory[0].cycleNumber)

        // Cycle #2: Earn fresh 100h + 20.00 M -> Reward 01 unlocks AGAIN while wallet has 23.00 M!
        val cycle2Sessions = (16 until 26).map { d ->
            makeSession(baseDay.plusDays(d), ActivityType.STUDY, 8, 0, 600, ConcentrationLevel.NORMAL)
        }
        allSessions += cycle2Sessions
        val day26 = baseDay.plusDays(25)
        val claim2Time = day26.startOfDayMillis(utc) + 20 * 3600_000L

        val rCycle2Ready = DisciplineEconomyEngine.reconcile(
            sessions = allSessions,
            existingTransactions = ledger,
            existingChallenges = emptyList(),
            existingClaims = claims,
            config = config,
            today = day26,
            nowMillis = claim2Time,
            timeZone = utc,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )
        ledger += rCycle2Ready.newTransactions
        cycles.clear()
        cycles += rCycle2Ready.updatedCycles

        assertEquals(2, rCycle2Ready.snapshot.cycleProgress.cycleNumber)
        assertEquals(6000, rCycle2Ready.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(20.00, rCycle2Ready.snapshot.cycleProgress.cycleEligibleEarnedMoney, 0.001)
        assertEquals(15000, rCycle2Ready.snapshot.cycleProgress.lifetimeStudyMinutes) // 250h lifetime!
        assertEquals(53.00, rCycle2Ready.snapshot.cycleProgress.lifetimeEarnedMoney, 0.001)
        assertEquals(23.00, rCycle2Ready.snapshot.wallet.balance, 0.001) // 3.00 leftover + 20.00 new
        assertTrue(rCycle2Ready.snapshot.canClaimReward1)
        assertFalse(rCycle2Ready.snapshot.canClaimReward2)

        // Claim #2: Claim Reward 01 -> wallet becomes 3.00 M, Cycle #3 begins, BOTH claims preserved in reverse order!
        executeCycleRewardClaim(
            rewardId = RewardEntity.ID_CHEAT_DAY_LITE,
            selectedRewardDate = day26.plusDays(2),
            balanceBefore = rCycle2Ready.snapshot.wallet.balance,
            claimedAt = claim2Time + 1000L,
            activeCycle = rCycle2Ready.snapshot.activeCycleEntity,
            existingTx = ledger,
            existingClaims = claims,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )

        val rAfterClaim2 = DisciplineEconomyEngine.reconcile(
            sessions = allSessions,
            existingTransactions = ledger,
            existingChallenges = emptyList(),
            existingClaims = claims,
            config = config,
            today = day26,
            nowMillis = claim2Time + 5000L,
            timeZone = utc,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )
        assertEquals(3, rAfterClaim2.snapshot.cycleProgress.cycleNumber)
        assertEquals(0, rAfterClaim2.snapshot.cycleProgress.cycleStudyMinutes)
        assertEquals(0.0, rAfterClaim2.snapshot.cycleProgress.cycleEligibleEarnedMoney, 0.001)
        assertFalse(rAfterClaim2.snapshot.canClaimReward1)
        assertFalse(rAfterClaim2.snapshot.canClaimReward2)
        assertEquals(3.00, rAfterClaim2.snapshot.wallet.balance, 0.001)
        assertEquals(15000, rAfterClaim2.snapshot.cycleProgress.lifetimeStudyMinutes)

        // Verify permanent REWARD CLAIM HISTORY is reverse chronological (Claim #2 newest first, Claim #1 second)
        val history = rAfterClaim2.snapshot.rewardClaimHistory
        assertEquals(2, history.size)
        assertEquals(2, history[0].claimNumber)
        assertEquals("Cheat Day Lite", history[0].rewardName)
        assertEquals(2, history[0].cycleNumber)
        assertEquals(6000, history[0].cycleStudyMinutes)
        assertEquals(20.00, history[0].cycleEarnedMoney, 0.001)
        assertEquals(RewardDisplayStatus.UPCOMING, history[0].effectiveStatus) // 2 days away

        assertEquals(1, history[1].claimNumber)
        assertEquals("Premium Celebration", history[1].rewardName)
        assertEquals(1, history[1].cycleNumber)
        assertEquals(9000, history[1].cycleStudyMinutes)
        assertEquals(33.00, history[1].cycleEarnedMoney, 0.001)
        assertEquals(RewardDisplayStatus.COMPLETED, history[1].effectiveStatus) // day18 < day26
    }

    // -------------------------------------------------------------------------
    // TEST L — OVERDUE DECAY & HISTORICAL DELETE NEGATIVE BALANCE PRESERVED
    // -------------------------------------------------------------------------

    @Test
    fun testL_overdueDecayAndHistoricalDeleteNegativeBalance_remainAccurate() {
        val config = EconomyConfig(challenge1StartDateIso = baseDay.isoString, overdueDecayPercentPerDay = 5.0)
        val preDeadlineSessions = (0 until 10).map { offset ->
            makeSession(baseDay.plusDays(offset), ActivityType.STUDY, 9, 0, 300)
        }
        val day22 = baseDay.plusDays(22)
        val rOverdue = DisciplineEconomyEngine.reconcile(
            sessions = preDeadlineSessions,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = day22,
            nowMillis = day22.startOfDayMillis(utc) + 12 * 3600_000L,
            timeZone = utc
        )
        assertEquals(10.00, rOverdue.snapshot.wallet.balance, 0.001)
        assertTrue(rOverdue.snapshot.milestone1.isOverdue)
        assertEquals(2, rOverdue.snapshot.milestone1.overdueDays)
        assertEquals(1.00, rOverdue.snapshot.milestone1.lostRewardMoney, 0.001)

        // Historical delete after spending all 20.00 M creates transparent -2.00 M balance
        val studyM1 = (0 until 10).map { offset ->
            makeSession(baseDay.plusDays(offset), ActivityType.STUDY, 8, 0, 600, id = "m1_$offset")
        }
        val day10 = baseDay.plusDays(9)
        val claimTime = day10.startOfDayMillis(utc) + 19 * 3600_000L
        val r1 = DisciplineEconomyEngine.reconcile(
            sessions = studyM1,
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = day10,
            nowMillis = claimTime,
            timeZone = utc
        )
        val ledger = r1.newTransactions.toMutableList()
        val claims = mutableListOf<RewardClaimEntity>()
        val reservations = mutableListOf<RewardReservationEntity>()
        val benefits = mutableListOf<RewardBenefitEntity>()
        val cycles = r1.updatedCycles.toMutableList()
        executeCycleRewardClaim(
            rewardId = RewardEntity.ID_CHEAT_DAY_LITE,
            selectedRewardDate = day10.plusDays(2),
            balanceBefore = r1.snapshot.wallet.balance,
            claimedAt = claimTime + 1000L,
            activeCycle = r1.snapshot.activeCycleEntity,
            existingTx = ledger,
            existingClaims = claims,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )

        val rAfterDelete = DisciplineEconomyEngine.reconcile(
            sessions = studyM1.dropLast(1),
            existingTransactions = ledger,
            existingChallenges = listOf(r1.snapshot.challenge1Entity),
            existingClaims = claims,
            config = config,
            today = day10,
            nowMillis = claimTime + 60_000L,
            timeZone = utc,
            existingReservations = reservations,
            existingBenefits = benefits,
            existingCycles = cycles
        )
        assertEquals(-2.00, rAfterDelete.snapshot.wallet.balance, 0.001)
        assertTrue(rAfterDelete.snapshot.walletBreakdown.isNegative)
        assertEquals(2.00, rAfterDelete.snapshot.walletBreakdown.amountToReturnToZero, 0.001)
        assertTrue(rAfterDelete.newTransactions.any {
            it.type == TransactionCategory.CORRECTION.storageKey && it.amount == -2.00
        })
    }

    // -------------------------------------------------------------------------
    // TEST M — PER-DAY SOCIAL PENALTY RECONCILIATION & SELF-HEALING (NOV 30 BUG)
    // -------------------------------------------------------------------------

    @Test
    fun testM_perDaySocialPenaltyReconciliation_exactNov30ScenarioAndSelfHealing() {
        val nov29 = LocalDay(2026, 11, 29)
        val nov30 = LocalDay(2026, 11, 30)
        val config = EconomyConfig(challenge1StartDateIso = nov29.isoString)

        // Part 1: Normal multi-day workflow (Nov 29: 60m IG = -0.30, Nov 30: 180m IG = -2.10)
        val nov29Session = makeSession(nov29, ActivityType.INSTAGRAM, 14, 0, 60, id = "ig_nov29")
        val nov30Initial = makeSession(nov30, ActivityType.INSTAGRAM, 10, 0, 180, id = "ig_nov30")

        val r1 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(nov29Session, nov30Initial),
            existingTransactions = emptyList(),
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = nov30,
            nowMillis = nov30.startOfDayMillis(utc) + 15 * 3600_000L,
            timeZone = utc
        )
        val ledger = r1.newTransactions.toMutableList()
        assertEquals(-2.40, r1.snapshot.wallet.balance, 0.0001)
        assertEquals(2, ledger.size)

        // Reduce Nov 30 usage from 180m -> 120m (expected penalty 0.60 normal, 0.00 excess -> +1.50 refund)
        val nov30Corrected = makeSession(nov30, ActivityType.INSTAGRAM, 10, 0, 120, id = "ig_nov30")
        val r2 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(nov29Session, nov30Corrected),
            existingTransactions = ledger,
            existingChallenges = listOf(r1.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = nov30,
            nowMillis = nov30.startOfDayMillis(utc) + 16 * 3600_000L,
            timeZone = utc,
            triggeredSession = nov30Corrected
        )
        ledger += r2.newTransactions
        assertEquals(1, r2.newTransactions.size)
        val nov30Correction = r2.newTransactions.single()
        assertEquals(1.50, nov30Correction.amount, 0.0001)
        assertEquals(120, nov30Correction.dailyUsageMinutes)
        assertEquals(0.60, nov30Correction.normalPenalty, 0.0001)
        assertEquals(0.00, nov30Correction.excessPenalty, 0.0001)
        assertTrue(nov30Correction.calculationReference.contains(nov30.isoString))

        // Now delete Nov 29 session -> refund +0.30 MUST be attributed to Nov 29, NEVER Nov 30!
        val r3 = DisciplineEconomyEngine.reconcile(
            sessions = listOf(nov30Corrected),
            existingTransactions = ledger,
            existingChallenges = listOf(r2.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = nov30,
            nowMillis = nov30.startOfDayMillis(utc) + 17 * 3600_000L,
            timeZone = utc,
            triggeredSession = null
        )
        ledger += r3.newTransactions
        assertEquals(1, r3.newTransactions.size)
        val nov29Refund = r3.newTransactions.single()
        assertEquals(0.30, nov29Refund.amount, 0.0001)
        assertEquals(0, nov29Refund.dailyUsageMinutes)
        assertEquals(0.00, nov29Refund.normalPenalty, 0.0001)
        assertTrue(nov29Refund.calculationReference.contains(nov29.isoString))

        val nov29Net = ledger.filter { it.calculationReference.contains(nov29.isoString) }.sumOf { it.amount }
        val nov30Net = ledger.filter { it.calculationReference.contains(nov30.isoString) }.sumOf { it.amount }
        assertEquals(0.00, nov29Net, 0.0001)
        assertEquals(-0.60, nov30Net, 0.0001)
        assertEquals(-0.60, r3.snapshot.wallet.balance, 0.0001)

        // Part 2: Automatic self-healing of a pre-existing broken ledger where Nov 30 netted -0.30 instead of -0.60
        val brokenLedger = listOf(
            TransactionEntity(
                id = "legacy_nov29_pen",
                type = TransactionCategory.SOCIAL_PENALTY.storageKey,
                amount = -0.30,
                description = "Social media penalty (1h 0m)",
                referenceSessionIds = "penalty:ig_nov29",
                previousBalance = 0.00,
                newBalance = -0.30,
                createdAt = nov29.startOfDayMillis(utc) + 18 * 3600_000L,
                calculationReference = "social_combined:${nov29.isoString}:ig60:yt0:n300:e0:net300",
                dailyUsageMinutes = 60,
                normalPenalty = 0.30,
                excessPenalty = 0.00
            ),
            TransactionEntity(
                id = "legacy_nov30_pen",
                type = TransactionCategory.SOCIAL_PENALTY.storageKey,
                amount = -2.10,
                description = "Social media penalty (3h 0m)",
                referenceSessionIds = "penalty:ig_nov30",
                previousBalance = -0.30,
                newBalance = -2.40,
                createdAt = nov30.startOfDayMillis(utc) + 15 * 3600_000L,
                calculationReference = "social_combined:${nov30.isoString}:ig180:yt0:n600:e1500:net2100",
                dailyUsageMinutes = 180,
                normalPenalty = 0.60,
                excessPenalty = 1.50
            ),
            TransactionEntity(
                id = "legacy_nov30_corrupted_corr",
                type = TransactionCategory.CORRECTION.storageKey,
                amount = 1.80, // Buggy combined refund of +1.50 (Nov 30) and +0.30 (Nov 29) stamped on Nov 30!
                description = "Social media penalty adjustment after edit/delete",
                referenceSessionIds = "penalty:ig_nov30",
                previousBalance = -2.40,
                newBalance = -0.60,
                createdAt = nov30.startOfDayMillis(utc) + 16 * 3600_000L,
                calculationReference = "social_combined:${nov30.isoString}:ig120:yt0:n600:e0:net600",
                dailyUsageMinutes = 120,
                normalPenalty = 0.60,
                excessPenalty = 0.00
            )
        )

        val healed = DisciplineEconomyEngine.reconcile(
            sessions = listOf(nov30Corrected),
            existingTransactions = brokenLedger,
            existingChallenges = emptyList(),
            existingClaims = emptyList(),
            config = config,
            today = nov30,
            nowMillis = nov30.startOfDayMillis(utc) + 18 * 3600_000L,
            timeZone = utc,
            emitAnimations = true
        )
        val fullHealedLedger = brokenLedger + healed.newTransactions
        val healedNov29Net = fullHealedLedger.filter { it.calculationReference.contains(nov29.isoString) }.sumOf { it.amount }
        val healedNov30Net = fullHealedLedger.filter { it.calculationReference.contains(nov30.isoString) }.sumOf { it.amount }

        assertEquals(0.00, healedNov29Net, 0.0001)
        assertEquals(-0.60, healedNov30Net, 0.0001)
        assertEquals(-0.60, healed.snapshot.wallet.balance, 0.0001)
        assertEquals(-0.60, fullHealedLedger.sumOf { it.amount }, 0.0001)
        assertTrue("Zero net delta self-heal must not trigger spurious money animations", healed.triggeredEvents.isEmpty())

        // Idempotency check after self-healing
        val recheck = DisciplineEconomyEngine.reconcile(
            sessions = listOf(nov30Corrected),
            existingTransactions = fullHealedLedger,
            existingChallenges = listOf(healed.snapshot.challenge1Entity),
            existingClaims = emptyList(),
            config = config,
            today = nov30,
            nowMillis = nov30.startOfDayMillis(utc) + 19 * 3600_000L,
            timeZone = utc
        )
        assertTrue(recheck.newTransactions.isEmpty())
        assertEquals(-0.60, recheck.snapshot.wallet.balance, 0.0001)
    }
}
