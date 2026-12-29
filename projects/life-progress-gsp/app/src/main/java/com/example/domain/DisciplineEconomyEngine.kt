package com.example.domain

import com.example.data.DailyDisciplineEntity
import com.example.data.RewardBenefitEntity
import com.example.data.RewardClaimEntity
import com.example.data.RewardCycleEntity
import com.example.data.RewardDefinitionEntity
import com.example.data.RewardEntity
import com.example.data.RewardReservationEntity
import com.example.data.SessionEntity
import com.example.data.StudyChallengeEntity
import com.example.data.TransactionEntity
import com.example.data.WalletEntity
import com.example.model.ActiveRewardDayInfo
import com.example.model.ActivityType
import com.example.model.ConcentrationAnalytics
import com.example.model.ConcentrationLevel
import com.example.model.DailyDisciplineScore
import com.example.model.DailyStudyTargetStatus
import com.example.model.DaySlice
import com.example.model.DeficitOriginEntry
import com.example.model.EconomyAnimationEvent
import com.example.model.EconomyConfig
import com.example.model.EconomyReconciliationResult
import com.example.model.EconomySnapshot
import com.example.model.GamingDayStatus
import com.example.model.IndependentRewardProgress
import com.example.model.LocalDay
import com.example.model.Milestone1Status
import com.example.model.Milestone2Status
import com.example.model.PenaltySource
import com.example.model.RewardClaimHistoryItem
import com.example.model.RewardCycleProgress
import com.example.model.RewardDisplayStatus
import com.example.model.SocialMediaDayStatus
import com.example.model.TransactionCategory
import com.example.model.WalletBreakdown
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Pure, deterministic Discipline Economy & Reward System 3.0 engine.
 *
 * Key guarantees:
 * - Integer thousandths (`milliMoney: Long`, `1000L == 1.000 Money`) arithmetic with zero floating-point drift.
 * - Combined Social Media & Video Content (Instagram + YouTube): 0.05/10m up to 2h (max 0.60), then 0.25/10m excess.
 *   On a scheduled Reward 01 active day, the first 2h of combined Instagram + YouTube are exempt; usage > 2h is charged at excess rate.
 * - Independent Video Games penalty: 0.025/10m up to 1h (max 0.15), then 0.25/10m excess.
 * - Study earnings: 1h = 0.200 Money * Concentration multiplier (NORMAL 1.00x, MEDIUM 1.05x, HIGH 1.10x).
 *   Concentration bonuses NEVER inflate actual study hours or the 100-hour milestone.
 * - FIFO multi-day origin study deficit tracking: normal 5h minimum (3h on scheduled Reward 01/02 date) without erasing prior deficits.
 * - Scheduled Reward Reservations: dormant until selected date, auto-active on selected date, auto-expired after selected date.
 * - Full negative balance support & immutable append-only audit ledger with exact per-day penalty reconciliation.
 */
object DisciplineEconomyEngine {

    private val ISO_DATE_REGEX = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")

    private fun extractTransactionDay(tx: TransactionEntity, timeZone: TimeZone): LocalDay {
        val fromCalcRef = ISO_DATE_REGEX.find(tx.calculationReference)
            ?.groupValues?.getOrNull(1)
            ?.let { LocalDay.parseIso(it) }
        if (fromCalcRef != null) return fromCalcRef
        return LocalDay.fromEpochMillis(tx.createdAt, timeZone)
    }

    const val STUDY_MINUTES_PER_MONEY = 300.0 // 5 hours = 1.000 Money; 100 hours = 20.000 Money
    const val REWARD_1_COST = 20.0
    const val REWARD_2_COST = 30.0
    const val REWARD_1_TARGET_MINUTES = 6000 // 100 hours
    const val REWARD_2_TARGET_MINUTES = 9000 // 150 hours
    const val EXEMPTION_DURATION_MILLIS = 2L * 60L * 60L * 1000L // Legacy 2-hour window
    const val REWARD_SOCIAL_EXEMPTION_MINUTES = 120
    const val REWARD_MOVIE_MINUTES = 180
    const val REWARD_DAY_STUDY_MINUTES = 180 // 3 hours

    fun canonicalRewardDefinitions(config: EconomyConfig = EconomyConfig()): List<RewardDefinitionEntity> = listOf(
        RewardDefinitionEntity(
            id = RewardEntity.ID_CHEAT_DAY_LITE,
            name = "Cheat Day Lite",
            cost = REWARD_1_COST,
            targetStudyMinutes = config.milestone1TargetMinutes,
            targetEarnedMoney = config.milestone1TargetMoney,
            benefits = "2 packets of Lays; 2 hours combined Instagram + YouTube without extra penalty; 3 hours minimum study on selected date"
        ),
        RewardDefinitionEntity(
            id = RewardEntity.ID_PREMIUM_CELEBRATION,
            name = "Premium Celebration",
            cost = REWARD_2_COST,
            targetStudyMinutes = config.reward2TargetMinutes,
            targetEarnedMoney = config.milestone2TargetMoney,
            benefits = "2 packets of Lays; 1 movie (3 hours); 3 hours minimum study on selected date"
        )
    )

    fun toMilli(money: Double): Long = (money * 1000.0).roundToLong()

    fun fromMilli(milli: Long): Double = milli / 1000.0

    fun round3(value: Double): Double = fromMilli(toMilli(value))

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun studySessionEarningsMilli(minutes: Int, concentration: ConcentrationLevel): Long {
        if (minutes <= 0) return 0L
        return (minutes.toDouble() * 200.0 * concentration.multiplier / 60.0).roundToLong()
    }

    fun studySessionEarnings(minutes: Int, concentration: ConcentrationLevel): Double =
        fromMilli(studySessionEarningsMilli(minutes, concentration))

    fun studyMinutesToMoney(minutes: Int): Double {
        if (minutes <= 0) return 0.0
        return fromMilli(studySessionEarningsMilli(minutes, ConcentrationLevel.NORMAL))
    }

    fun formatMoney(amount: Double): String {
        val milli = toMilli(amount)
        if (milli == 0L) return "0.00"
        val exact = fromMilli(milli)
        return if (abs(milli) % 10L != 0L) {
            String.format(Locale.US, "%.3f", exact)
        } else {
            String.format(Locale.US, "%.2f", exact)
        }
    }

    fun formatSignedMoney(amount: Double): String {
        val milli = toMilli(amount)
        return when {
            milli > 0L -> "+${formatMoney(fromMilli(milli))}"
            milli < 0L -> "-${formatMoney(fromMilli(-milli))}"
            else -> "0.00"
        }
    }

    /**
     * Builds the canonical list of [RewardBenefitEntity] rows for a newly created [RewardReservationEntity].
     */
    fun createBenefitsForReservation(
        reservation: RewardReservationEntity,
        rewardDayStudyMinutes: Int = REWARD_DAY_STUDY_MINUTES
    ): List<RewardBenefitEntity> {
        val dateIso = reservation.selectedDate
        val list = mutableListOf(
            RewardBenefitEntity(
                id = "${reservation.id}_lays",
                reservationId = reservation.id,
                benefitType = RewardBenefitEntity.TYPE_LAYS_2_PACKETS,
                allowedDurationMinutes = 0,
                dailyStudyRequirementMinutes = rewardDayStudyMinutes,
                activationDate = dateIso,
                expirationDate = dateIso,
                usedDurationMinutes = 0,
                status = RewardBenefitEntity.STATUS_SCHEDULED
            ),
            RewardBenefitEntity(
                id = "${reservation.id}_study3h",
                reservationId = reservation.id,
                benefitType = RewardBenefitEntity.TYPE_REDUCED_STUDY_3H,
                allowedDurationMinutes = 0,
                dailyStudyRequirementMinutes = rewardDayStudyMinutes,
                activationDate = dateIso,
                expirationDate = dateIso,
                usedDurationMinutes = 0,
                status = RewardBenefitEntity.STATUS_SCHEDULED
            )
        )
        if (reservation.rewardId == RewardEntity.ID_CHEAT_DAY_LITE) {
            list += RewardBenefitEntity(
                id = "${reservation.id}_social2h",
                reservationId = reservation.id,
                benefitType = RewardBenefitEntity.TYPE_SOCIAL_EXEMPTION_2H,
                allowedDurationMinutes = REWARD_SOCIAL_EXEMPTION_MINUTES,
                dailyStudyRequirementMinutes = rewardDayStudyMinutes,
                activationDate = dateIso,
                expirationDate = dateIso,
                usedDurationMinutes = 0,
                status = RewardBenefitEntity.STATUS_SCHEDULED
            )
        } else if (reservation.rewardId == RewardEntity.ID_PREMIUM_CELEBRATION) {
            list += RewardBenefitEntity(
                id = "${reservation.id}_movie3h",
                reservationId = reservation.id,
                benefitType = RewardBenefitEntity.TYPE_MOVIE_3H,
                allowedDurationMinutes = REWARD_MOVIE_MINUTES,
                dailyStudyRequirementMinutes = rewardDayStudyMinutes,
                activationDate = dateIso,
                expirationDate = dateIso,
                usedDurationMinutes = 0,
                status = RewardBenefitEntity.STATUS_SCHEDULED
            )
        }
        return list
    }

    private data class MutableDeficit(
        val originDate: LocalDay,
        val originalDeficitMinutes: Int,
        var remainingMinutes: Int
    ) {
        fun toEntry(): DeficitOriginEntry = DeficitOriginEntry(
            originDate = originDate,
            originalDeficitMinutes = originalDeficitMinutes,
            remainingMinutes = remainingMinutes
        )
    }

    /**
     * Deterministically reconciles all sessions, scheduled reward reservations, exemptions, and
     * existing immutable ledger transactions into the current [EconomySnapshot], new ledger
     * entries, updated reservations/benefits, and UI animation events.
     */
    fun reconcile(
        sessions: List<SessionEntity>,
        existingTransactions: List<TransactionEntity>,
        existingChallenges: List<StudyChallengeEntity>,
        existingClaims: List<RewardClaimEntity>,
        config: EconomyConfig,
        today: LocalDay = LocalDay.today(),
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        emitAnimations: Boolean = true,
        triggeredSession: SessionEntity? = null,
        existingReservations: List<RewardReservationEntity> = emptyList(),
        existingBenefits: List<RewardBenefitEntity> = emptyList(),
        existingCycles: List<RewardCycleEntity> = emptyList()
    ): EconomyReconciliationResult {
        val sessionsById = sessions.associateBy { it.id }
        val slicesByDay = TimeCalculationEngine.sliceSessionsByDay(sessions, timeZone)

        // 0. Index scheduled reward reservations by ISO date
        val reservationByDate = existingReservations.associateBy { it.selectedDate }

        // 1. Determine Challenge 1 start date
        val existingC1 = existingChallenges.firstOrNull { it.id == StudyChallengeEntity.ID_MILESTONE_1 }
        val configuredStart = config.challenge1StartDateIso?.let { LocalDay.parseIso(it) }
        val earliestSessionDay = slicesByDay.keys.minOrNull()
        val challenge1Start: LocalDay = configuredStart
            ?: existingC1?.let { LocalDay.parseIso(it.startDate) }
            ?: earliestSessionDay?.let { if (it < today) it else today }
            ?: today

        val challenge1Deadline = challenge1Start.plusDays(config.milestone1Days)

        // 2. Calendar day walk bounds
        val rangeStart = minOf(challenge1Start, earliestSessionDay ?: challenge1Start)
        val latestDay = maxOf(today, slicesByDay.keys.maxOrNull() ?: today)

        val legacyActivatedExemptions = existingClaims.filter {
            it.rewardId == RewardEntity.ID_CHEAT_DAY_LITE &&
                it.benefitStart != null &&
                it.benefitEnd != null
        }

        // 3. Walk days chronologically: study (with per-session concentration), combined social+YouTube, gaming, FIFO deficits
        val dailyEntities = mutableListOf<DailyDisciplineEntity>()
        val dailyStudyMap = LinkedHashMap<LocalDay, Int>()
        val dailySocialStatusMap = LinkedHashMap<LocalDay, SocialMediaDayStatus>()
        val dailyGamingStatusMap = LinkedHashMap<LocalDay, GamingDayStatus>()

        var normalStudyMinutesAll = 0
        var mediumStudyMinutesAll = 0
        var highStudyMinutesAll = 0
        var totalBaseStudyMilli = 0L
        var totalStudyEarningsMilli = 0L

        // FIFO queue of uncompensated prior-day deficits (oldest originDate first)
        val openDeficits = mutableListOf<MutableDeficit>()
        var todayTargetStatus: DailyStudyTargetStatus? = null

        var cursor = rangeStart
        var safety = 0
        while (cursor <= latestDay && safety < 2000) {
            val daySlices = slicesByDay[cursor].orEmpty()
            val dayReservation = reservationByDate[cursor.isoString]
            val isRewardDay = dayReservation != null
            val isReward01Day = dayReservation?.rewardId == RewardEntity.ID_CHEAT_DAY_LITE

            // Non-overlapping per-session Study breakdown preserving individual concentration levels
            val dayStudyResult = computeNonOverlappingStudyForDay(daySlices, sessionsById)
            val actualStudy = dayStudyResult.totalEffectiveMinutes
            dailyStudyMap[cursor] = actualStudy
            normalStudyMinutesAll += dayStudyResult.normalMinutes
            mediumStudyMinutesAll += dayStudyResult.mediumMinutes
            highStudyMinutesAll += dayStudyResult.highMinutes
            totalBaseStudyMilli += dayStudyResult.baseMilli
            totalStudyEarningsMilli += dayStudyResult.totalMilli

            // Combined Social Media & Video Content (Instagram + YouTube) daily penalty calculation
            val socialStatus = computeSocialMediaDayStatus(
                day = cursor,
                daySlices = daySlices,
                isReward01ExemptDay = isReward01Day,
                legacyExemptions = if (isReward01Day) emptyList() else legacyActivatedExemptions,
                config = config,
                nowMillis = nowMillis,
                timeZone = timeZone
            )
            dailySocialStatusMap[cursor] = socialStatus

            // Independent Video Games daily penalty calculation
            val gamingStatus = computeGamingDayStatus(
                day = cursor,
                daySlices = daySlices,
                config = config
            )
            dailyGamingStatusMap[cursor] = gamingStatus

            // FIFO Study Minimum & Compensation tracking (actual study minutes ONLY — never concentration bonuses)
            val isWithinTracking = cursor >= challenge1Start
            val baseReqToday = when {
                !isWithinTracking -> 0
                isRewardDay -> config.rewardDayStudyMinutes // 3h on scheduled reward date
                else -> config.dailyMinStudyMinutes         // 5h normal minimum
            }
            val initialDayDeficitsSnapshot = if (isWithinTracking) {
                openDeficits.map { it.toEntry() }
            } else {
                emptyList()
            }
            val carriedIn = initialDayDeficitsSnapshot.sumOf { it.remainingMinutes }
            val totalReq = baseReqToday + carriedIn
            val remainingForTotal = (totalReq - actualStudy).coerceAtLeast(0)
            val targetMet = !isWithinTracking || actualStudy >= totalReq

            // Calculate how today's surplus above today's base requirement clears oldest deficits first
            val surplusBeyondBase = (actualStudy - baseReqToday).coerceAtLeast(0)
            var deficitClearedToday = 0
            if (isWithinTracking && surplusBeyondBase > 0 && openDeficits.isNotEmpty()) {
                var toClear = surplusBeyondBase
                val iter = openDeficits.iterator()
                while (iter.hasNext() && toClear > 0) {
                    val entry = iter.next()
                    val cleared = minOf(entry.remainingMinutes, toClear)
                    entry.remainingMinutes -= cleared
                    toClear -= cleared
                    deficitClearedToday += cleared
                    if (entry.remainingMinutes <= 0) {
                        iter.remove()
                    }
                }
            }

            val remainingDeficitsAfterSurplus = openDeficits.map { it.toEntry() }

            if (cursor == today) {
                val activeRewardName = when (dayReservation?.rewardId) {
                    RewardEntity.ID_CHEAT_DAY_LITE -> "Cheat Day Lite"
                    RewardEntity.ID_PREMIUM_CELEBRATION -> "Premium Celebration"
                    else -> null
                }
                val effectiveBase = if (isRewardDay) config.rewardDayStudyMinutes else config.dailyMinStudyMinutes
                val effectiveTotalReq = effectiveBase + carriedIn
                todayTargetStatus = DailyStudyTargetStatus(
                    day = today,
                    normalTargetMinutes = effectiveBase,
                    standardDailyTargetMinutes = config.dailyMinStudyMinutes,
                    isRewardDayReducedTarget = isRewardDay,
                    activeRewardName = activeRewardName,
                    previousDeficitMinutes = carriedIn,
                    outstandingDeficits = remainingDeficitsAfterSurplus,
                    initialDayDeficits = initialDayDeficitsSnapshot,
                    totalRequiredMinutes = effectiveTotalReq,
                    completedMinutes = actualStudy,
                    deficitClearedTodayMinutes = deficitClearedToday,
                    remainingMinutes = (effectiveTotalReq - actualStudy).coerceAtLeast(0),
                    isTargetCompleted = actualStudy >= effectiveTotalReq,
                    extraStudyBeyondTargetMinutes = (actualStudy - effectiveTotalReq).coerceAtLeast(0)
                )
            }

            if (isWithinTracking) {
                // If this day is strictly in the past (cursor < today) and actualStudy < baseReqToday,
                // append today's own shortfall as a new deficit origin for subsequent days.
                if (cursor < today && actualStudy < baseReqToday) {
                    val dayShortfall = baseReqToday - actualStudy
                    openDeficits += MutableDeficit(
                        originDate = cursor,
                        originalDeficitMinutes = dayShortfall,
                        remainingMinutes = dayShortfall
                    )
                }

                val compMinutes = remainingDeficitsAfterSurplus.sumOf { it.remainingMinutes }
                val compStatus = when {
                    carriedIn == 0 && compMinutes == 0 -> "NONE"
                    compMinutes == 0 -> "CLEARED"
                    compMinutes > 240 -> "SEVERE"
                    else -> "PENDING"
                }

                dailyEntities += DailyDisciplineEntity(
                    date = cursor.isoString,
                    actualStudyMinutes = actualStudy,
                    requiredStudyMinutes = totalReq,
                    carriedDeficitMinutes = carriedIn,
                    socialMediaMinutes = socialStatus.totalUsageMinutes,
                    socialMediaPenalty = socialStatus.penaltyAmount,
                    dailyTargetCompleted = targetMet,
                    socialNormalPenalty = socialStatus.normalPenaltyAmount,
                    socialExcessPenalty = socialStatus.excessPenaltyAmount,
                    gamingMinutes = gamingStatus.totalUsageMinutes,
                    gamingNormalPenalty = gamingStatus.normalPenaltyAmount,
                    gamingExcessPenalty = gamingStatus.excessPenaltyAmount,
                    gamingPenalty = gamingStatus.penaltyAmount,
                    instagramMinutes = socialStatus.instagramMinutes,
                    youtubeMinutes = socialStatus.youtubeMinutes,
                    combinedSocialMediaMinutes = socialStatus.totalUsageMinutes,
                    normalStudyRequirementMinutes = config.dailyMinStudyMinutes,
                    rewardStudyRequirementMinutes = if (isRewardDay) config.rewardDayStudyMinutes else null,
                    compensationMinutes = carriedIn,
                    compensationStatus = compStatus
                )
            }

            cursor = cursor.plusDays(1)
            safety++
        }

        val resolvedTodayTarget = todayTargetStatus ?: DailyStudyTargetStatus(
            day = today,
            normalTargetMinutes = config.dailyMinStudyMinutes,
            standardDailyTargetMinutes = config.dailyMinStudyMinutes,
            isRewardDayReducedTarget = false,
            activeRewardName = null,
            previousDeficitMinutes = 0,
            outstandingDeficits = emptyList(),
            initialDayDeficits = emptyList(),
            totalRequiredMinutes = config.dailyMinStudyMinutes,
            completedMinutes = 0,
            deficitClearedTodayMinutes = 0,
            remainingMinutes = config.dailyMinStudyMinutes,
            isTargetCompleted = false,
            extraStudyBeyondTargetMinutes = 0
        )

        val todaySocial = dailySocialStatusMap[today] ?: computeSocialMediaDayStatus(
            day = today,
            daySlices = emptyList(),
            isReward01ExemptDay = reservationByDate[today.isoString]?.rewardId == RewardEntity.ID_CHEAT_DAY_LITE,
            legacyExemptions = legacyActivatedExemptions,
            config = config,
            nowMillis = nowMillis,
            timeZone = timeZone
        )

        val todayGaming = dailyGamingStatusMap[today] ?: computeGamingDayStatus(
            day = today,
            daySlices = emptyList(),
            config = config
        )

        // Study Concentration Analytics across all Study sessions
        val studySessions = sessions.filter { it.activityEnum() == ActivityType.STUDY }
        val normalSessionCount = studySessions.count { it.concentrationEnum() == ConcentrationLevel.NORMAL }
        val mediumSessionCount = studySessions.count { it.concentrationEnum() == ConcentrationLevel.MEDIUM }
        val highSessionCount = studySessions.count { it.concentrationEnum() == ConcentrationLevel.HIGH }
        val totalBonusMilli = (totalStudyEarningsMilli - totalBaseStudyMilli).coerceAtLeast(0L)

        val mostFrequentLevel: ConcentrationLevel? = if (studySessions.isEmpty()) {
            null
        } else {
            listOf(
                Triple(ConcentrationLevel.NORMAL, normalSessionCount, normalStudyMinutesAll),
                Triple(ConcentrationLevel.MEDIUM, mediumSessionCount, mediumStudyMinutesAll),
                Triple(ConcentrationLevel.HIGH, highSessionCount, highStudyMinutesAll)
            ).maxWith(compareBy<Triple<ConcentrationLevel, Int, Int>> { it.second }.thenBy { it.third }).first
        }

        val concentrationAnalytics = ConcentrationAnalytics(
            normalMinutes = normalStudyMinutesAll,
            mediumMinutes = mediumStudyMinutesAll,
            highMinutes = highStudyMinutesAll,
            normalSessionCount = normalSessionCount,
            mediumSessionCount = mediumSessionCount,
            highSessionCount = highSessionCount,
            totalBaseStudyMoney = fromMilli(totalBaseStudyMilli),
            totalConcentrationBonusMoney = fromMilli(totalBonusMilli),
            mostFrequentLevel = mostFrequentLevel
        )

        // 4. Determine Active Reward Cycle (Reward Economy 4.0) & Separate Lifetime vs Cycle Progress
        val sortedExistingCycles = existingCycles.sortedBy { it.cycleNumber }
        val activeCycleRaw: RewardCycleEntity = sortedExistingCycles
            .lastOrNull { it.status == RewardCycleEntity.STATUS_ACTIVE }
            ?: run {
                val nextNum = (sortedExistingCycles.maxOfOrNull { it.cycleNumber } ?: 0) + 1
                val isFirst = nextNum == 1
                RewardCycleEntity(
                    id = if (isFirst) "cycle_1" else "cycle_$nextNum",
                    cycleNumber = nextNum,
                    startTimestampMillis = if (isFirst) 0L else nowMillis,
                    startDate = if (isFirst) challenge1Start.isoString else today.isoString,
                    endDate = null,
                    studyMinutes = 0,
                    eligibleEarnedMoney = 0.0,
                    status = RewardCycleEntity.STATUS_ACTIVE,
                    claimedRewardId = null
                )
            }

        val activeCycleStartDay = LocalDay.parseIso(activeCycleRaw.startDate) ?: challenge1Start
        val cycleSessions = if (activeCycleRaw.startTimestampMillis <= 0L) {
            sessions
        } else {
            sessions.filter { it.createdAt > activeCycleRaw.startTimestampMillis }
        }
        val preCycleSessions = if (activeCycleRaw.startTimestampMillis <= 0L) {
            emptyList()
        } else {
            sessions.filter { it.createdAt <= activeCycleRaw.startTimestampMillis }
        }
        val cycleSlicesByDay = TimeCalculationEngine.sliceSessionsByDay(cycleSessions, timeZone)
        val preCycleSlicesByDay = if (preCycleSessions.isEmpty()) {
            emptyMap()
        } else {
            TimeCalculationEngine.sliceSessionsByDay(preCycleSessions, timeZone)
        }

        val cycleDailyStudyMap = LinkedHashMap<LocalDay, Int>()
        var cycleStudyMinutes = 0
        var cycleStudyEarningsMilli = 0L
        for ((day, cSlices) in cycleSlicesByDay) {
            val dayStudy = computeNonOverlappingStudyForDay(cSlices, sessionsById)
            cycleDailyStudyMap[day] = dayStudy.totalEffectiveMinutes
            cycleStudyMinutes += dayStudy.totalEffectiveMinutes
            cycleStudyEarningsMilli += dayStudy.totalMilli
        }

        // Compute penalties attributable strictly to the active cycle (handles mid-day claim boundaries cleanly)
        val expectedSocialPenaltyMilli = dailySocialStatusMap.values.sumOf { toMilli(it.penaltyAmount) }
        val expectedGamingPenaltyMilli = dailyGamingStatusMap.values.sumOf { toMilli(it.penaltyAmount) }
        val cyclePenaltiesMilli: Long = if (activeCycleRaw.startTimestampMillis <= 0L) {
            expectedSocialPenaltyMilli + expectedGamingPenaltyMilli
        } else {
            var deltaPenaltyMilli = 0L
            for (day in cycleSlicesByDay.keys) {
                val fullSocialMilli = toMilli(dailySocialStatusMap[day]?.penaltyAmount ?: 0.0)
                val fullGamingMilli = toMilli(dailyGamingStatusMap[day]?.penaltyAmount ?: 0.0)
                val preSlices = preCycleSlicesByDay[day].orEmpty()
                val preSocialMilli = if (preSlices.isEmpty()) {
                    0L
                } else {
                    val isR1Day = reservationByDate[day.isoString]?.rewardId == RewardEntity.ID_CHEAT_DAY_LITE
                    toMilli(
                        computeSocialMediaDayStatus(
                            day = day,
                            daySlices = preSlices,
                            isReward01ExemptDay = isR1Day,
                            legacyExemptions = if (isR1Day) emptyList() else legacyActivatedExemptions,
                            config = config,
                            nowMillis = nowMillis,
                            timeZone = timeZone
                        ).penaltyAmount
                    )
                }
                val preGamingMilli = if (preSlices.isEmpty()) {
                    0L
                } else {
                    toMilli(computeGamingDayStatus(day, preSlices, config).penaltyAmount)
                }
                deltaPenaltyMilli += (fullSocialMilli - preSocialMilli).coerceAtLeast(0L)
                deltaPenaltyMilli += (fullGamingMilli - preGamingMilli).coerceAtLeast(0L)
            }
            deltaPenaltyMilli
        }

        val cycleEligibleEarnedMilli = (cycleStudyEarningsMilli - cyclePenaltiesMilli).coerceAtLeast(0L)
        val updatedActiveCycle = activeCycleRaw.copy(
            studyMinutes = cycleStudyMinutes,
            eligibleEarnedMoney = fromMilli(cycleEligibleEarnedMilli)
        )
        val syncedAllCycles: List<RewardCycleEntity> = buildList {
            val replaced = sortedExistingCycles.any { it.id == updatedActiveCycle.id }
            sortedExistingCycles.forEach { c ->
                add(if (c.id == updatedActiveCycle.id) updatedActiveCycle else c)
            }
            if (!replaced) add(updatedActiveCycle)
        }.sortedBy { it.cycleNumber }

        // Milestone 1 tracks current cycle's 100h study milestone (identical to Cycle #1 when no resets have occurred)
        val milestone1Start = if (activeCycleRaw.cycleNumber == 1) challenge1Start else activeCycleStartDay
        val milestone1Deadline = milestone1Start.plusDays(config.milestone1Days)
        val milestone1 = computeMilestone1(
            startDate = milestone1Start,
            deadlineDate = milestone1Deadline,
            dailyStudyMap = if (activeCycleRaw.startTimestampMillis <= 0L) dailyStudyMap else cycleDailyStudyMap,
            config = config,
            today = today
        )

        // 5. Expected cumulative lifetime milli-money totals
        val expectedStudyMilli = totalStudyEarningsMilli

        // 6. Reconcile against immutable append-only ledger (full negative balance support)
        val sortedExistingTx = existingTransactions.sortedBy { it.createdAt }
        val newTransactions = mutableListOf<TransactionEntity>()
        val events = mutableListOf<EconomyAnimationEvent>()

        // Authoritative running balance derived directly from the sum of immutable ledger entries
        var runningBalanceMilli = sortedExistingTx.sumOf { toMilli(it.amount) }

        val recordedStudyNetMilli = sortedExistingTx
            .filter {
                it.type == TransactionCategory.STUDY_EARNING.storageKey ||
                    (it.type == TransactionCategory.CORRECTION.storageKey &&
                        it.referenceSessionIds.startsWith("study:"))
            }
            .sumOf { toMilli(it.amount) }

        var txTimeCursor = maxOf(nowMillis, (sortedExistingTx.lastOrNull()?.createdAt ?: 0L) + 1L)

        // --- 6A. Study Earnings & Historical Study Corrections ---
        val studyRefIds = studySessions.takeLast(5).joinToString(",") { it.id }
        val studyDeltaMilli = expectedStudyMilli - recordedStudyNetMilli
        if (abs(studyDeltaMilli) >= 1L) {
            val prevMilli = runningBalanceMilli
            val nextMilli = prevMilli + studyDeltaMilli
            val isCredit = studyDeltaMilli > 0L

            val refSession = triggeredSession?.takeIf { it.activityEnum() == ActivityType.STUDY }
                ?: studySessions.maxByOrNull { it.updatedAt }
            val refConc = refSession?.concentrationEnum()

            val txType = if (isCredit) {
                TransactionCategory.STUDY_EARNING.storageKey
            } else {
                TransactionCategory.CORRECTION.storageKey
            }
            val desc = if (isCredit) {
                val concSuffix = if (refConc != null && refConc != ConcentrationLevel.NORMAL) {
                    " • ${refConc.label} (${String.format(Locale.US, "%.2fx", refConc.multiplier)})"
                } else {
                    ""
                }
                val minsLabel = if (refSession != null && abs(studyDeltaMilli - studySessionEarningsMilli(refSession.durationMinutes, refSession.concentrationEnum())) <= 2L) {
                    TimeCalculationEngine.formatDuration(refSession.durationMinutes)
                } else {
                    val approxMin = (fromMilli(studyDeltaMilli) * STUDY_MINUTES_PER_MONEY).roundToInt()
                    TimeCalculationEngine.formatDuration(approxMin)
                }
                "Study earnings ($minsLabel$concSuffix)"
            } else {
                "Study session correction (historical edit/delete)"
            }

            val calcRef = "study:${today.isoString}:exp$expectedStudyMilli:prev$recordedStudyNetMilli"
            val tx = TransactionEntity(
                id = UUID.randomUUID().toString(),
                type = txType,
                amount = fromMilli(studyDeltaMilli),
                description = desc,
                referenceSessionIds = "study:$studyRefIds",
                previousBalance = fromMilli(prevMilli),
                newBalance = fromMilli(nextMilli),
                createdAt = txTimeCursor++,
                activityType = ActivityType.STUDY.storageKey,
                dailyUsageMinutes = refSession?.durationMinutes ?: 0,
                calculationReference = calcRef
            )
            newTransactions += tx
            runningBalanceMilli = nextMilli

            if (emitAnimations) {
                if (isCredit) {
                    val durationForAnim = refSession?.durationMinutes
                        ?: (fromMilli(studyDeltaMilli) * STUDY_MINUTES_PER_MONEY).roundToInt()
                    val concForAnim = refConc ?: ConcentrationLevel.NORMAL
                    events += EconomyAnimationEvent.MoneyEarned(
                        eventId = txTimeCursor,
                        previousBalance = fromMilli(prevMilli),
                        amountEarned = fromMilli(studyDeltaMilli),
                        newBalance = fromMilli(nextMilli),
                        reason = if (concForAnim == ConcentrationLevel.NORMAL) {
                            "Your hard work is paying off."
                        } else {
                            "Concentration bonus applied (+${concForAnim.bonusPercent}%)."
                        },
                        concentrationLevel = concForAnim,
                        studyDurationMinutes = durationForAnim,
                        bonusPercent = concForAnim.bonusPercent
                    )
                } else {
                    events += EconomyAnimationEvent.MoneyLost(
                        eventId = txTimeCursor,
                        previousBalance = fromMilli(prevMilli),
                        amountLost = fromMilli(-studyDeltaMilli),
                        newBalance = fromMilli(nextMilli),
                        reason = "A historical study session was edited or removed, adjusting your wallet balance.",
                        source = PenaltySource.HISTORICAL_ADJUSTMENT
                    )
                }
            }
        }

        // --- 6B. Combined Social Media & Video Content Penalties (Instagram + YouTube) — Exact Per-Day Reconciliation ---
        val recordedSocialByDay = LinkedHashMap<LocalDay, Long>()
        for (tx in sortedExistingTx) {
            val isSocialTx = tx.type == TransactionCategory.SOCIAL_PENALTY.storageKey ||
                (tx.type == TransactionCategory.CORRECTION.storageKey &&
                    tx.referenceSessionIds.startsWith("penalty:"))
            if (isSocialTx) {
                val txDay = extractTransactionDay(tx, timeZone)
                recordedSocialByDay[txDay] = (recordedSocialByDay[txDay] ?: 0L) + toMilli(tx.amount)
            }
        }

        val allSocialDays = (dailySocialStatusMap.keys + recordedSocialByDay.keys).sorted()
        val socialBalanceBeforeMilli = runningBalanceMilli
        var totalSocialDeltaAcrossDaysMilli = 0L
        var primarySocialStatusForAnim: SocialMediaDayStatus? = null
        var largestSocialDeltaAbs = 0L

        for (day in allSocialDays) {
            val isR1Day = reservationByDate[day.isoString]?.rewardId == RewardEntity.ID_CHEAT_DAY_LITE
            val daySocial = dailySocialStatusMap[day] ?: computeSocialMediaDayStatus(
                day = day,
                daySlices = slicesByDay[day].orEmpty(),
                isReward01ExemptDay = isR1Day,
                legacyExemptions = if (isR1Day) emptyList() else legacyActivatedExemptions,
                config = config,
                nowMillis = nowMillis,
                timeZone = timeZone
            )
            val expectedDaySignedMilli = -toMilli(daySocial.penaltyAmount)
            val recordedDayNetMilli = recordedSocialByDay[day] ?: 0L
            val dayDeltaMilli = expectedDaySignedMilli - recordedDayNetMilli

            if (abs(dayDeltaMilli) >= 1L) {
                val prevMilli = runningBalanceMilli
                val nextMilli = prevMilli + dayDeltaMilli
                val isNewPenalty = dayDeltaMilli < 0L

                val daySocialRefIds = slicesByDay[day].orEmpty()
                    .filter { it.activityType == ActivityType.INSTAGRAM || it.activityType == ActivityType.YOUTUBE }
                    .map { it.sessionId }
                    .distinct()
                    .takeLast(5)
                    .joinToString(",")

                val txType = if (isNewPenalty) {
                    TransactionCategory.SOCIAL_PENALTY.storageKey
                } else {
                    TransactionCategory.CORRECTION.storageKey
                }
                val breakdown = "IG ${TimeCalculationEngine.formatDuration(daySocial.instagramMinutes)} + YT ${TimeCalculationEngine.formatDuration(daySocial.youtubeMinutes)}"
                val desc = if (isNewPenalty) {
                    if (daySocial.excessPenaltyAmount > 0.0) {
                        "Social & Video penalty (${day.formatShort()}: $breakdown = ${TimeCalculationEngine.formatDuration(daySocial.totalUsageMinutes)}; day total -${formatMoney(daySocial.penaltyAmount)}: normal -${formatMoney(daySocial.normalPenaltyAmount)}, excess -${formatMoney(daySocial.excessPenaltyAmount)})"
                    } else {
                        "Social & Video penalty (${day.formatShort()}: $breakdown = ${TimeCalculationEngine.formatDuration(daySocial.totalUsageMinutes)}; day total -${formatMoney(daySocial.penaltyAmount)})"
                    }
                } else {
                    "Social & Video correction (${day.formatShort()}: ${TimeCalculationEngine.formatDuration(daySocial.totalUsageMinutes)}; day total -${formatMoney(daySocial.penaltyAmount)}: normal -${formatMoney(daySocial.normalPenaltyAmount)}, excess -${formatMoney(daySocial.excessPenaltyAmount)})"
                }

                val calcRef = "social_combined:${day.isoString}:ig${daySocial.instagramMinutes}:yt${daySocial.youtubeMinutes}:n${toMilli(daySocial.normalPenaltyAmount)}:e${toMilli(daySocial.excessPenaltyAmount)}:net${toMilli(daySocial.penaltyAmount)}"
                val tx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    type = txType,
                    amount = fromMilli(dayDeltaMilli),
                    description = desc,
                    referenceSessionIds = "penalty:$daySocialRefIds",
                    previousBalance = fromMilli(prevMilli),
                    newBalance = fromMilli(nextMilli),
                    createdAt = txTimeCursor++,
                    activityType = "SOCIAL_MEDIA_AND_VIDEO",
                    dailyUsageMinutes = daySocial.totalUsageMinutes,
                    normalPenalty = daySocial.normalPenaltyAmount,
                    excessPenalty = daySocial.excessPenaltyAmount,
                    calculationReference = calcRef
                )
                newTransactions += tx
                runningBalanceMilli = nextMilli
                totalSocialDeltaAcrossDaysMilli += dayDeltaMilli
                if (abs(dayDeltaMilli) >= largestSocialDeltaAbs) {
                    largestSocialDeltaAbs = abs(dayDeltaMilli)
                    primarySocialStatusForAnim = daySocial
                }
            }
        }

        if (emitAnimations && abs(totalSocialDeltaAcrossDaysMilli) >= 1L) {
            val animSocial = primarySocialStatusForAnim ?: todaySocial
            if (totalSocialDeltaAcrossDaysMilli < 0L) {
                events += EconomyAnimationEvent.MoneyLost(
                    eventId = txTimeCursor,
                    previousBalance = fromMilli(socialBalanceBeforeMilli),
                    amountLost = fromMilli(-totalSocialDeltaAcrossDaysMilli),
                    newBalance = fromMilli(runningBalanceMilli),
                    reason = if (animSocial.isLimitExceeded) {
                        "Combined Instagram + YouTube usage exceeded the 2-hour daily allowance."
                    } else {
                        "Combined Social Media & Video Content usage deducted at 0.05 per 10m."
                    },
                    source = PenaltySource.SOCIAL_MEDIA,
                    normalPenalty = animSocial.normalPenaltyAmount,
                    excessPenalty = animSocial.excessPenaltyAmount,
                    isExcessTriggered = animSocial.isLimitExceeded,
                    instagramMinutes = animSocial.instagramMinutes,
                    youtubeMinutes = animSocial.youtubeMinutes,
                    combinedSocialMinutes = animSocial.totalUsageMinutes,
                    excessMinutes = animSocial.excessMinutes
                )
            } else {
                events += EconomyAnimationEvent.MoneyEarned(
                    eventId = txTimeCursor,
                    previousBalance = fromMilli(socialBalanceBeforeMilli),
                    amountEarned = fromMilli(totalSocialDeltaAcrossDaysMilli),
                    newBalance = fromMilli(runningBalanceMilli),
                    reason = "Social Media & Video Content penalty reversed after edit."
                )
            }
        }

        // --- 6C. Video Game Penalties (Independent of Social Media & Video Content) — Exact Per-Day Reconciliation ---
        val recordedGamingByDay = LinkedHashMap<LocalDay, Long>()
        for (tx in sortedExistingTx) {
            val isGamingTx = tx.type == TransactionCategory.GAMING_PENALTY.storageKey ||
                (tx.type == TransactionCategory.CORRECTION.storageKey &&
                    tx.referenceSessionIds.startsWith("gaming:"))
            if (isGamingTx) {
                val txDay = extractTransactionDay(tx, timeZone)
                recordedGamingByDay[txDay] = (recordedGamingByDay[txDay] ?: 0L) + toMilli(tx.amount)
            }
        }

        val allGamingDays = (dailyGamingStatusMap.keys + recordedGamingByDay.keys).sorted()
        val gamingBalanceBeforeMilli = runningBalanceMilli
        var totalGamingDeltaAcrossDaysMilli = 0L
        var primaryGamingStatusForAnim: GamingDayStatus? = null
        var largestGamingDeltaAbs = 0L

        for (day in allGamingDays) {
            val dayGaming = dailyGamingStatusMap[day] ?: computeGamingDayStatus(
                day = day,
                daySlices = slicesByDay[day].orEmpty(),
                config = config
            )
            val expectedDaySignedMilli = -toMilli(dayGaming.penaltyAmount)
            val recordedDayNetMilli = recordedGamingByDay[day] ?: 0L
            val dayDeltaMilli = expectedDaySignedMilli - recordedDayNetMilli

            if (abs(dayDeltaMilli) >= 1L) {
                val prevMilli = runningBalanceMilli
                val nextMilli = prevMilli + dayDeltaMilli
                val isNewPenalty = dayDeltaMilli < 0L

                val dayGamingRefIds = slicesByDay[day].orEmpty()
                    .filter { it.activityType == ActivityType.VIDEO_GAMES }
                    .map { it.sessionId }
                    .distinct()
                    .takeLast(5)
                    .joinToString(",")

                val txType = if (isNewPenalty) {
                    TransactionCategory.GAMING_PENALTY.storageKey
                } else {
                    TransactionCategory.CORRECTION.storageKey
                }
                val desc = if (isNewPenalty) {
                    if (dayGaming.excessPenaltyAmount > 0.0) {
                        "Gaming time penalty (${day.formatShort()}: ${TimeCalculationEngine.formatDuration(dayGaming.totalUsageMinutes)}; day total -${formatMoney(dayGaming.penaltyAmount)}: normal -${formatMoney(dayGaming.normalPenaltyAmount)}, excess -${formatMoney(dayGaming.excessPenaltyAmount)})"
                    } else {
                        "Gaming time penalty (${day.formatShort()}: ${TimeCalculationEngine.formatDuration(dayGaming.totalUsageMinutes)}; day total -${formatMoney(dayGaming.penaltyAmount)})"
                    }
                } else {
                    "Gaming penalty correction (${day.formatShort()}: ${TimeCalculationEngine.formatDuration(dayGaming.totalUsageMinutes)}; day total -${formatMoney(dayGaming.penaltyAmount)}: normal -${formatMoney(dayGaming.normalPenaltyAmount)}, excess -${formatMoney(dayGaming.excessPenaltyAmount)})"
                }

                val calcRef = "gaming:${day.isoString}:u${dayGaming.totalUsageMinutes}:n${toMilli(dayGaming.normalPenaltyAmount)}:e${toMilli(dayGaming.excessPenaltyAmount)}:net${toMilli(dayGaming.penaltyAmount)}"
                val tx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    type = txType,
                    amount = fromMilli(dayDeltaMilli),
                    description = desc,
                    referenceSessionIds = "gaming:$dayGamingRefIds",
                    previousBalance = fromMilli(prevMilli),
                    newBalance = fromMilli(nextMilli),
                    createdAt = txTimeCursor++,
                    activityType = ActivityType.VIDEO_GAMES.storageKey,
                    dailyUsageMinutes = dayGaming.totalUsageMinutes,
                    normalPenalty = dayGaming.normalPenaltyAmount,
                    excessPenalty = dayGaming.excessPenaltyAmount,
                    calculationReference = calcRef
                )
                newTransactions += tx
                runningBalanceMilli = nextMilli
                totalGamingDeltaAcrossDaysMilli += dayDeltaMilli
                if (abs(dayDeltaMilli) >= largestGamingDeltaAbs) {
                    largestGamingDeltaAbs = abs(dayDeltaMilli)
                    primaryGamingStatusForAnim = dayGaming
                }
            }
        }

        if (emitAnimations && abs(totalGamingDeltaAcrossDaysMilli) >= 1L) {
            val animGaming = primaryGamingStatusForAnim ?: todayGaming
            if (totalGamingDeltaAcrossDaysMilli < 0L) {
                events += EconomyAnimationEvent.MoneyLost(
                    eventId = txTimeCursor,
                    previousBalance = fromMilli(gamingBalanceBeforeMilli),
                    amountLost = fromMilli(-totalGamingDeltaAcrossDaysMilli),
                    newBalance = fromMilli(runningBalanceMilli),
                    reason = if (animGaming.isLimitExceeded) {
                        "Gaming usage exceeded the daily 1-hour allowance."
                    } else {
                        "Gaming usage deducted at 0.025 per 10 minutes."
                    },
                    source = PenaltySource.GAMING,
                    normalPenalty = animGaming.normalPenaltyAmount,
                    excessPenalty = animGaming.excessPenaltyAmount,
                    isExcessTriggered = animGaming.isLimitExceeded
                )
            } else {
                events += EconomyAnimationEvent.MoneyEarned(
                    eventId = txTimeCursor,
                    previousBalance = fromMilli(gamingBalanceBeforeMilli),
                    amountEarned = fromMilli(totalGamingDeltaAcrossDaysMilli),
                    newBalance = fromMilli(runningBalanceMilli),
                    reason = "Gaming penalty reversed after historical session edit."
                )
            }
        }

        // 7. Record idempotent Deadline Decay notice once per overdue day (0 wallet change)
        if (milestone1.isOverdue && milestone1.lostRewardMoney > 0.0) {
            val decayRefKey = "decay:${today.isoString}:d${milestone1.overdueDays}"
            val alreadyLogged = sortedExistingTx.any {
                it.type == TransactionCategory.DEADLINE_DECAY.storageKey &&
                    it.referenceSessionIds == decayRefKey
            }
            if (!alreadyLogged) {
                newTransactions += TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    type = TransactionCategory.DEADLINE_DECAY.storageKey,
                    amount = 0.0,
                    description = "Milestone overdue day ${milestone1.overdueDays}: -${formatMoney(milestone1.lostRewardMoney)} pending reward decayed (${milestone1.totalDecayPercentage.roundToInt()}%)",
                    referenceSessionIds = decayRefKey,
                    previousBalance = fromMilli(runningBalanceMilli),
                    newBalance = fromMilli(runningBalanceMilli),
                    createdAt = txTimeCursor++,
                    calculationReference = decayRefKey
                )
            }
        }

        // 8. Check Milestone 1 newly achieved celebration (idempotent per cycle)
        val m1RefKey = if (updatedActiveCycle.cycleNumber == 1) {
            StudyChallengeEntity.ID_MILESTONE_1
        } else {
            "${StudyChallengeEntity.ID_MILESTONE_1}:c${updatedActiveCycle.cycleNumber}"
        }
        val m1AlreadyCelebrated = sortedExistingTx.any {
            it.type == TransactionCategory.MILESTONE_BONUS.storageKey &&
                it.referenceSessionIds == m1RefKey
        }
        if (cycleStudyMinutes >= config.milestone1TargetMinutes &&
            cycleEligibleEarnedMilli >= toMilli(config.milestone1TargetMoney) &&
            !m1AlreadyCelebrated
        ) {
            newTransactions += TransactionEntity(
                id = UUID.randomUUID().toString(),
                type = TransactionCategory.MILESTONE_BONUS.storageKey,
                amount = 0.0,
                description = "Cycle #${updatedActiveCycle.cycleNumber} Milestone 01 achieved (100h study & 20.00 Money — Cheat Day Lite unlocked)",
                referenceSessionIds = m1RefKey,
                previousBalance = fromMilli(runningBalanceMilli),
                newBalance = fromMilli(runningBalanceMilli),
                createdAt = txTimeCursor++,
                calculationReference = m1RefKey
            )
            if (emitAnimations) {
                events += EconomyAnimationEvent.FirstMilestoneCompleted(
                    eventId = txTimeCursor,
                    totalHours = cycleStudyMinutes / 60.0,
                    unlockedMoney = config.milestone1TargetMoney
                )
            }
        }

        // 9. Synchronize Scheduled Reward Reservations & Reward Benefits lifecycle (Sections 4, 5, 6, 9, 10)
        val existingBenefitsByRes = existingBenefits.groupBy { it.reservationId }
        val updatedReservations = mutableListOf<RewardReservationEntity>()
        val updatedBenefits = mutableListOf<RewardBenefitEntity>()

        for (res in existingReservations) {
            val selDay = LocalDay.parseIso(res.selectedDate) ?: continue
            val newStatus = when {
                today > selDay -> RewardReservationEntity.STATUS_COMPLETED
                today == selDay -> RewardReservationEntity.STATUS_ACTIVE
                today.daysUntil(selDay) <= 3 -> RewardReservationEntity.STATUS_UPCOMING
                else -> RewardReservationEntity.STATUS_RESERVED
            }
            val syncedRes = res.copy(
                status = newStatus,
                activatedAt = if (newStatus == RewardReservationEntity.STATUS_ACTIVE || newStatus == RewardReservationEntity.STATUS_COMPLETED) {
                    res.activatedAt ?: if (today == selDay) nowMillis else selDay.startOfDayMillis(timeZone)
                } else null,
                completedAt = if (newStatus == RewardReservationEntity.STATUS_COMPLETED) {
                    res.completedAt ?: selDay.endOfDayExclusiveMillis(timeZone)
                } else null
            )
            updatedReservations += syncedRes

            val baseBenefits = existingBenefitsByRes[res.id].orEmpty().ifEmpty {
                createBenefitsForReservation(syncedRes, config.rewardDayStudyMinutes)
            }
            val daySocialForRes = dailySocialStatusMap[selDay]
            val benefitStatus = when (newStatus) {
                RewardReservationEntity.STATUS_ACTIVE -> RewardBenefitEntity.STATUS_ACTIVE
                RewardReservationEntity.STATUS_COMPLETED -> RewardBenefitEntity.STATUS_EXPIRED
                else -> RewardBenefitEntity.STATUS_SCHEDULED
            }
            for (b in baseBenefits) {
                val usedMin = if (b.benefitType == RewardBenefitEntity.TYPE_SOCIAL_EXEMPTION_2H) {
                    minOf(daySocialForRes?.exemptUsageMinutes ?: 0, b.allowedDurationMinutes)
                } else {
                    b.usedDurationMinutes
                }
                updatedBenefits += b.copy(
                    usedDurationMinutes = usedMin,
                    status = benefitStatus
                )
            }

            // Trigger one-time "TODAY IS YOUR REWARD DAY!" activation screen when selected date arrives
            if (emitAnimations &&
                newStatus == RewardReservationEntity.STATUS_ACTIVE &&
                !syncedRes.activationAcknowledged
            ) {
                val rName = if (syncedRes.rewardId == RewardEntity.ID_CHEAT_DAY_LITE) {
                    "Cheat Day Lite"
                } else {
                    "Premium Celebration"
                }
                events += EconomyAnimationEvent.RewardDayActivated(
                    eventId = txTimeCursor++,
                    reservationId = syncedRes.id,
                    rewardId = syncedRes.rewardId,
                    rewardName = rName,
                    selectedDate = selDay,
                    isCheatDayLite = syncedRes.rewardId == RewardEntity.ID_CHEAT_DAY_LITE
                )
            }
        }

        // Pick the most relevant active/upcoming reservation for each reward (supports multiple claims across cycles)
        fun pickActiveOrUpcoming(rewardId: String): RewardReservationEntity? = updatedReservations
            .filter {
                it.rewardId == rewardId && it.status != RewardReservationEntity.STATUS_COMPLETED
            }
            .sortedWith(
                compareBy<RewardReservationEntity> {
                    when (it.status) {
                        RewardReservationEntity.STATUS_ACTIVE -> 0
                        RewardReservationEntity.STATUS_UPCOMING -> 1
                        else -> 2
                    }
                }.thenBy { it.selectedDate }
            )
            .firstOrNull()

        val reward1ActiveOrUpcomingRes = pickActiveOrUpcoming(RewardEntity.ID_CHEAT_DAY_LITE)
        val reward2ActiveOrUpcomingRes = pickActiveOrUpcoming(RewardEntity.ID_PREMIUM_CELEBRATION)
        val reward1LatestRes = reward1ActiveOrUpcomingRes
            ?: updatedReservations.filter { it.rewardId == RewardEntity.ID_CHEAT_DAY_LITE }.maxByOrNull { it.claimedAt }
        val reward2LatestRes = reward2ActiveOrUpcomingRes
            ?: updatedReservations.filter { it.rewardId == RewardEntity.ID_PREMIUM_CELEBRATION }.maxByOrNull { it.claimedAt }

        val activeResToday = updatedReservations.firstOrNull { it.status == RewardReservationEntity.STATUS_ACTIVE }
        val activeRewardToday: ActiveRewardDayInfo? = activeResToday?.let { res ->
            val isR1 = res.rewardId == RewardEntity.ID_CHEAT_DAY_LITE
            val resBenefits = updatedBenefits.filter { it.reservationId == res.id }
            val usedSocial = if (isR1) todaySocial.exemptUsageMinutes else 0
            val remSocial = if (isR1) (REWARD_SOCIAL_EXEMPTION_MINUTES - todaySocial.totalUsageMinutes).coerceAtLeast(0) else 0
            ActiveRewardDayInfo(
                reservation = res,
                rewardName = if (isR1) "Cheat Day Lite" else "Premium Celebration",
                isCheatDayLite = isR1,
                isPremiumCelebration = !isR1,
                benefits = resBenefits,
                socialExemptionUsedMinutes = usedSocial,
                socialExemptionRemainingMinutes = remSocial,
                reducedStudyTargetMinutes = config.rewardDayStudyMinutes
            )
        }
        val occupiedRewardDates: Set<LocalDay> = updatedReservations
            .mapNotNull { LocalDay.parseIso(it.selectedDate) }
            .toSet()

        // 10. Independent Reward 02 Milestone Status (Reward Economy 4.0: 150h Study + 30.00 Money, NO dependency on Reward 01, NO 10-day expiry)
        val r1TargetMinutes = config.milestone1TargetMinutes
        val r1TargetMoneyMilli = toMilli(config.milestone1TargetMoney)
        val r2TargetMinutes = config.reward2TargetMinutes
        val r2TargetMoneyMilli = toMilli(config.milestone2TargetMoney)

        val r2Completed = cycleStudyMinutes >= r2TargetMinutes && cycleEligibleEarnedMilli >= r2TargetMoneyMilli
        val r2RemainingMoneyMilli = (r2TargetMoneyMilli - cycleEligibleEarnedMilli).coerceAtLeast(0L)
        val r2RemainingStudyMin = (r2TargetMinutes - cycleStudyMinutes).coerceAtLeast(0)

        val milestone2 = Milestone2Status(
            isUnlocked = true, // Completely independent in Reward Economy 4.0
            startDate = activeCycleStartDay,
            deadlineDate = null,
            targetMoney = config.milestone2TargetMoney,
            earnedMoney = fromMilli(cycleEligibleEarnedMilli.coerceAtMost(r2TargetMoneyMilli)),
            remainingMoney = fromMilli(r2RemainingMoneyMilli),
            requiredStudyMinutesRemaining = r2RemainingStudyMin,
            daysRemaining = 0,
            isCompleted = r2Completed,
            isExpired = false
        )

        val m2RefKey = if (updatedActiveCycle.cycleNumber == 1) {
            StudyChallengeEntity.ID_MILESTONE_2
        } else {
            "${StudyChallengeEntity.ID_MILESTONE_2}:c${updatedActiveCycle.cycleNumber}"
        }
        val m2AlreadyCelebrated = sortedExistingTx.any {
            it.type == TransactionCategory.MILESTONE_BONUS.storageKey &&
                it.referenceSessionIds == m2RefKey
        }
        if (r2Completed && !m2AlreadyCelebrated) {
            newTransactions += TransactionEntity(
                id = UUID.randomUUID().toString(),
                type = TransactionCategory.MILESTONE_BONUS.storageKey,
                amount = 0.0,
                description = "Cycle #${updatedActiveCycle.cycleNumber} Milestone 02 achieved (150h study & 30.00 Money — Premium Celebration unlocked)",
                referenceSessionIds = m2RefKey,
                previousBalance = fromMilli(runningBalanceMilli),
                newBalance = fromMilli(runningBalanceMilli),
                createdAt = txTimeCursor++,
                calculationReference = m2RefKey
            )
            if (emitAnimations) {
                events += EconomyAnimationEvent.SecondMilestoneCompleted(
                    eventId = txTimeCursor,
                    unlockedMoney = config.milestone2TargetMoney
                )
            }
        }

        // 11. Compute authoritative WalletEntity & WalletBreakdown from complete immutable ledger
        val fullLedger = sortedExistingTx + newTransactions
        val totalEarnedMilli = fullLedger
            .filter {
                it.type == TransactionCategory.STUDY_EARNING.storageKey ||
                    (it.type == TransactionCategory.CORRECTION.storageKey &&
                        it.referenceSessionIds.startsWith("study:"))
            }
            .sumOf { toMilli(it.amount) }
            .coerceAtLeast(0L)

        val totalSocialDeductedMilli = fullLedger
            .filter {
                it.type == TransactionCategory.SOCIAL_PENALTY.storageKey ||
                    (it.type == TransactionCategory.CORRECTION.storageKey &&
                        it.referenceSessionIds.startsWith("penalty:"))
            }
            .sumOf { -toMilli(it.amount) }
            .coerceAtLeast(0L)

        val totalGamingDeductedMilli = fullLedger
            .filter {
                it.type == TransactionCategory.GAMING_PENALTY.storageKey ||
                    (it.type == TransactionCategory.CORRECTION.storageKey &&
                        it.referenceSessionIds.startsWith("gaming:"))
            }
            .sumOf { -toMilli(it.amount) }
            .coerceAtLeast(0L)

        val totalOtherDeductedMilli = fullLedger
            .filter {
                it.type == TransactionCategory.CORRECTION.storageKey &&
                    !it.referenceSessionIds.startsWith("study:") &&
                    !it.referenceSessionIds.startsWith("penalty:") &&
                    !it.referenceSessionIds.startsWith("gaming:") &&
                    toMilli(it.amount) < 0L
            }
            .sumOf { -toMilli(it.amount) }
            .coerceAtLeast(0L)

        val totalLostMilli = totalSocialDeductedMilli + totalGamingDeductedMilli + totalOtherDeductedMilli

        val totalSpentMilli = fullLedger
            .filter { it.type == TransactionCategory.REWARD_CLAIM.storageKey }
            .sumOf { abs(toMilli(it.amount)) }

        val walletBalance = fromMilli(runningBalanceMilli)
        val wallet = WalletEntity(
            id = WalletEntity.SINGLETON_ID,
            balance = walletBalance,
            totalEarned = fromMilli(totalEarnedMilli),
            totalLost = fromMilli(totalLostMilli),
            totalSpent = fromMilli(totalSpentMilli),
            updatedAt = nowMillis
        )

        val walletBreakdown = WalletBreakdown(
            currentBalance = walletBalance,
            totalStudyEarnings = fromMilli(totalEarnedMilli),
            totalBaseStudyEarnings = fromMilli(totalBaseStudyMilli),
            totalConcentrationBonuses = fromMilli(totalBonusMilli),
            totalSocialDeductions = fromMilli(totalSocialDeductedMilli),
            totalGamingDeductions = fromMilli(totalGamingDeductedMilli),
            totalOtherDeductions = fromMilli(totalOtherDeductedMilli),
            totalRewardsSpent = fromMilli(totalSpentMilli)
        )

        // 12. Build Challenge entities
        val c1Status = when {
            milestone1.isCompleted && milestone1.completedOnTime -> StudyChallengeEntity.STATUS_COMPLETED_ON_TIME
            milestone1.isCompleted -> StudyChallengeEntity.STATUS_COMPLETED_LATE
            milestone1.isOverdue -> StudyChallengeEntity.STATUS_OVERDUE
            else -> StudyChallengeEntity.STATUS_ACTIVE
        }
        val challenge1Entity = StudyChallengeEntity(
            id = StudyChallengeEntity.ID_MILESTONE_1,
            challengeType = StudyChallengeEntity.TYPE_MILESTONE_1,
            targetStudyMinutes = milestone1.effectiveTargetStudyMinutes,
            targetMoney = milestone1.targetMoney,
            startDate = milestone1.startDate.isoString,
            deadline = milestone1.deadlineDate.isoString,
            completedMinutes = milestone1.completedStudyMinutes,
            status = c1Status,
            rewardDecayPercentage = config.overdueDecayPercentPerDay,
            createdAt = existingC1?.createdAt ?: nowMillis
        )

        val existingC2 = existingChallenges.firstOrNull { it.id == StudyChallengeEntity.ID_MILESTONE_2 }
        val challenge2Entity = StudyChallengeEntity(
            id = StudyChallengeEntity.ID_MILESTONE_2,
            challengeType = StudyChallengeEntity.TYPE_MILESTONE_2,
            targetStudyMinutes = r2TargetMinutes,
            targetMoney = config.milestone2TargetMoney,
            startDate = activeCycleStartDay.isoString,
            deadline = activeCycleStartDay.plusDays(30).isoString,
            completedMinutes = cycleStudyMinutes,
            status = if (r2Completed) StudyChallengeEntity.STATUS_COMPLETED_ON_TIME else StudyChallengeEntity.STATUS_ACTIVE,
            rewardDecayPercentage = 0.0,
            createdAt = existingC2?.createdAt ?: nowMillis
        )

        // 13. Independent Reward 01 & Reward 02 Eligibility (Reward Economy 4.0)
        val isNegativeBalance = runningBalanceMilli < 0L
        val r1CostMilli = toMilli(REWARD_1_COST)
        val r2CostMilli = toMilli(REWARD_2_COST)
        val r1RemStudyMin = (r1TargetMinutes - cycleStudyMinutes).coerceAtLeast(0)
        val r1RemMoneyMilli = (r1TargetMoneyMilli - cycleEligibleEarnedMilli).coerceAtLeast(0L)
        val r2RemStudyMin = (r2TargetMinutes - cycleStudyMinutes).coerceAtLeast(0)
        val r2RemMoneyMilli = (r2TargetMoneyMilli - cycleEligibleEarnedMilli).coerceAtLeast(0L)

        val canClaimR1 = !isNegativeBalance &&
            cycleStudyMinutes >= r1TargetMinutes &&
            cycleEligibleEarnedMilli >= r1TargetMoneyMilli &&
            runningBalanceMilli >= r1CostMilli

        val r1BlockReason = when {
            isNegativeBalance -> "Negative balance (${formatMoney(walletBalance)} M). Earn ${formatMoney(fromMilli(r1CostMilli - runningBalanceMilli))} Money to clear debt and claim."
            r1RemStudyMin > 0 && r1RemMoneyMilli > 0L -> "Complete ${TimeCalculationEngine.formatDuration(r1RemStudyMin)} more study and earn ${formatMoney(fromMilli(r1RemMoneyMilli))} more Money in Cycle #${updatedActiveCycle.cycleNumber}."
            r1RemStudyMin > 0 -> "Complete ${TimeCalculationEngine.formatDuration(r1RemStudyMin)} more study in Cycle #${updatedActiveCycle.cycleNumber} to unlock."
            r1RemMoneyMilli > 0L -> "Earn ${formatMoney(fromMilli(r1RemMoneyMilli))} more net Money in Cycle #${updatedActiveCycle.cycleNumber} to unlock."
            runningBalanceMilli < r1CostMilli -> "Need ${formatMoney(fromMilli(r1CostMilli - runningBalanceMilli))} more Money in wallet to claim."
            else -> null
        }

        val reward1DisplayStatus = when {
            reward1ActiveOrUpcomingRes?.status == RewardReservationEntity.STATUS_ACTIVE -> RewardDisplayStatus.ACTIVE_TODAY
            canClaimR1 -> RewardDisplayStatus.CLAIMABLE
            cycleStudyMinutes > 0 || cycleEligibleEarnedMilli > 0L -> RewardDisplayStatus.IN_PROGRESS
            else -> RewardDisplayStatus.LOCKED
        }

        val reward1Progress = IndependentRewardProgress(
            rewardId = RewardEntity.ID_CHEAT_DAY_LITE,
            name = "Cheat Day Lite",
            cost = REWARD_1_COST,
            targetStudyMinutes = r1TargetMinutes,
            targetMoney = config.milestone1TargetMoney,
            completedStudyMinutes = cycleStudyMinutes,
            earnedMoney = fromMilli(cycleEligibleEarnedMilli),
            remainingStudyMinutes = r1RemStudyMin,
            remainingMoney = fromMilli(r1RemMoneyMilli),
            displayStatus = reward1DisplayStatus,
            canClaim = canClaimR1,
            blockReason = r1BlockReason,
            activeOrUpcomingReservation = reward1ActiveOrUpcomingRes
        )

        val reward1Entity = RewardEntity(
            id = RewardEntity.ID_CHEAT_DAY_LITE,
            name = "Cheat Day Lite",
            cost = REWARD_1_COST,
            unlockCondition = "Complete 100 study hours and earn 20.00 net Money in the current reward cycle.",
            status = when {
                canClaimR1 -> RewardEntity.STATUS_UNLOCKED
                reward1ActiveOrUpcomingRes?.status == RewardReservationEntity.STATUS_ACTIVE -> RewardEntity.STATUS_ACTIVE_TODAY
                cycleStudyMinutes > 0 || cycleEligibleEarnedMilli > 0L -> RewardEntity.STATUS_IN_PROGRESS
                else -> RewardEntity.STATUS_LOCKED
            },
            claimedAt = reward1LatestRes?.claimedAt
        )

        val canClaimR2 = !isNegativeBalance &&
            cycleStudyMinutes >= r2TargetMinutes &&
            cycleEligibleEarnedMilli >= r2TargetMoneyMilli &&
            runningBalanceMilli >= r2CostMilli

        val r2BlockReason = when {
            isNegativeBalance -> "Negative balance (${formatMoney(walletBalance)} M). Earn ${formatMoney(fromMilli(r2CostMilli - runningBalanceMilli))} Money to clear debt and claim."
            r2RemStudyMin > 0 && r2RemMoneyMilli > 0L -> "Complete ${TimeCalculationEngine.formatDuration(r2RemStudyMin)} more study and earn ${formatMoney(fromMilli(r2RemMoneyMilli))} more Money in Cycle #${updatedActiveCycle.cycleNumber}."
            r2RemStudyMin > 0 -> "Complete ${TimeCalculationEngine.formatDuration(r2RemStudyMin)} more study in Cycle #${updatedActiveCycle.cycleNumber} to unlock."
            r2RemMoneyMilli > 0L -> "Earn ${formatMoney(fromMilli(r2RemMoneyMilli))} more net Money in Cycle #${updatedActiveCycle.cycleNumber} to unlock."
            runningBalanceMilli < r2CostMilli -> "Need ${formatMoney(fromMilli(r2CostMilli - runningBalanceMilli))} more Money in wallet to claim."
            else -> null
        }

        val reward2DisplayStatus = when {
            reward2ActiveOrUpcomingRes?.status == RewardReservationEntity.STATUS_ACTIVE -> RewardDisplayStatus.ACTIVE_TODAY
            canClaimR2 -> RewardDisplayStatus.CLAIMABLE
            cycleStudyMinutes > 0 || cycleEligibleEarnedMilli > 0L -> RewardDisplayStatus.IN_PROGRESS
            else -> RewardDisplayStatus.LOCKED
        }

        val reward2Progress = IndependentRewardProgress(
            rewardId = RewardEntity.ID_PREMIUM_CELEBRATION,
            name = "Premium Celebration",
            cost = REWARD_2_COST,
            targetStudyMinutes = r2TargetMinutes,
            targetMoney = config.milestone2TargetMoney,
            completedStudyMinutes = cycleStudyMinutes,
            earnedMoney = fromMilli(cycleEligibleEarnedMilli),
            remainingStudyMinutes = r2RemStudyMin,
            remainingMoney = fromMilli(r2RemMoneyMilli),
            displayStatus = reward2DisplayStatus,
            canClaim = canClaimR2,
            blockReason = r2BlockReason,
            activeOrUpcomingReservation = reward2ActiveOrUpcomingRes
        )

        val reward2Entity = RewardEntity(
            id = RewardEntity.ID_PREMIUM_CELEBRATION,
            name = "Premium Celebration",
            cost = REWARD_2_COST,
            unlockCondition = "Complete 150 study hours and earn 30.00 net Money in the current reward cycle (independent of Reward 01).",
            status = when {
                canClaimR2 -> RewardEntity.STATUS_UNLOCKED
                reward2ActiveOrUpcomingRes?.status == RewardReservationEntity.STATUS_ACTIVE -> RewardEntity.STATUS_ACTIVE_TODAY
                cycleStudyMinutes > 0 || cycleEligibleEarnedMilli > 0L -> RewardEntity.STATUS_IN_PROGRESS
                else -> RewardEntity.STATUS_LOCKED
            },
            claimedAt = reward2LatestRes?.claimedAt
        )

        // 13B. Synchronize permanent Reward Claim History (survives all cycle resets)
        val reservationsById = updatedReservations.associateBy { it.id }
        val cyclesById = syncedAllCycles.associateBy { it.id }
        val cyclesByNumber = syncedAllCycles.associateBy { it.cycleNumber }
        val updatedClaims = existingClaims.map { cl ->
            val linkedRes = reservationsById[cl.id]
            if (linkedRes != null) {
                cl.copy(
                    status = linkedRes.status,
                    selectedRewardDate = cl.selectedRewardDate.ifBlank { linkedRes.selectedDate },
                    activatedAt = linkedRes.activatedAt ?: cl.activatedAt,
                    completedAt = linkedRes.completedAt ?: cl.completedAt
                )
            } else {
                cl
            }
        }
        val claimIdsPresent = updatedClaims.map { it.id }.toSet()
        val syntheticClaimsFromReservations = updatedReservations
            .filter { it.id !in claimIdsPresent }
            .map { res ->
                val isR1 = res.rewardId == RewardEntity.ID_CHEAT_DAY_LITE
                RewardClaimEntity(
                    id = res.id,
                    rewardId = res.rewardId,
                    amountSpent = res.amountPaid,
                    claimedAt = res.claimedAt,
                    status = res.status,
                    cycleId = "",
                    cycleNumber = 1,
                    selectedRewardDate = res.selectedDate,
                    activatedAt = res.activatedAt,
                    completedAt = res.completedAt,
                    rewardName = if (isR1) "Cheat Day Lite" else "Premium Celebration",
                    unlockRequirementSummary = if (isR1) "100h Study + 20.00 Money" else "150h Study + 30.00 Money"
                )
            }

        val allHistoryClaimsChrono = (updatedClaims + syntheticClaimsFromReservations)
            .sortedBy { it.claimedAt }

        val rewardClaimHistory: List<RewardClaimHistoryItem> = allHistoryClaimsChrono
            .mapIndexed { idx, cl ->
                val linkedRes = reservationsById[cl.id]
                val linkedCycle = cyclesById[cl.cycleId] ?: cyclesByNumber[cl.cycleNumber]
                val isR1 = cl.rewardId == RewardEntity.ID_CHEAT_DAY_LITE
                val rName = cl.rewardName.ifBlank {
                    if (isR1) "Cheat Day Lite" else "Premium Celebration"
                }
                val rType = if (isR1) "Reward 01 • Cheat Day Lite" else "Reward 02 • Premium Celebration"
                val selDate = (linkedRes?.selectedDate ?: cl.selectedRewardDate)
                    .takeIf { it.isNotBlank() }
                    ?.let { LocalDay.parseIso(it) }
                val effectiveStatus = when {
                    linkedRes != null -> reservationToDisplayStatus(linkedRes.status)
                    cl.status == RewardClaimEntity.STATUS_ACTIVE -> RewardDisplayStatus.ACTIVE_TODAY
                    cl.status == RewardClaimEntity.STATUS_UPCOMING -> RewardDisplayStatus.UPCOMING
                    cl.status == RewardClaimEntity.STATUS_RESERVED -> RewardDisplayStatus.RESERVED
                    else -> RewardDisplayStatus.COMPLETED
                }
                val reqSummary = cl.unlockRequirementSummary.ifBlank {
                    if (isR1) "100h Study + 20.00 Money" else "150h Study + 30.00 Money"
                }
                val studyMin = if (cl.cycleStudyMinutes > 0) cl.cycleStudyMinutes else (linkedCycle?.studyMinutes ?: if (isR1) r1TargetMinutes else r2TargetMinutes)
                val earnedM = if (cl.cycleEarnedMoney > 0.0) cl.cycleEarnedMoney else (linkedCycle?.eligibleEarnedMoney ?: cl.amountSpent)
                val txRef = cl.transactionId.ifBlank {
                    fullLedger.firstOrNull {
                        it.type == TransactionCategory.REWARD_CLAIM.storageKey &&
                            (it.referenceSessionIds.contains(cl.id) || abs(it.createdAt - cl.claimedAt) <= 1000L)
                    }?.id ?: "TX-${cl.id.take(8).uppercase(Locale.US)}"
                }

                RewardClaimHistoryItem(
                    claimNumber = idx + 1,
                    claim = cl,
                    rewardName = rName,
                    rewardTypeLabel = rType,
                    amountSpent = cl.amountSpent,
                    claimedAt = cl.claimedAt,
                    selectedRewardDate = selDate,
                    effectiveStatus = effectiveStatus,
                    cycleNumber = cl.cycleNumber.coerceAtLeast(1),
                    cycleStudyMinutes = studyMin,
                    cycleEarnedMoney = earnedM,
                    unlockRequirements = reqSummary,
                    transactionReference = txRef,
                    activatedAt = linkedRes?.activatedAt ?: cl.activatedAt,
                    completedAt = linkedRes?.completedAt ?: cl.completedAt,
                    reservation = linkedRes
                )
            }
            .reversed() // Reverse chronological order (newest first)

        val lifetimeStudyMinutes = normalStudyMinutesAll + mediumStudyMinutesAll + highStudyMinutesAll
        val cycleProgress = RewardCycleProgress(
            cycleId = updatedActiveCycle.id,
            cycleNumber = updatedActiveCycle.cycleNumber,
            cycleStartDate = activeCycleStartDay,
            cycleStartTimestampMillis = updatedActiveCycle.startTimestampMillis,
            lifetimeStudyMinutes = lifetimeStudyMinutes,
            lifetimeEarnedMoney = fromMilli(totalEarnedMilli),
            cycleStudyMinutes = cycleStudyMinutes,
            cycleEligibleEarnedMoney = fromMilli(cycleEligibleEarnedMilli),
            walletBalance = walletBalance
        )

        val pendingExemption = if (reward1LatestRes == null) {
            existingClaims.firstOrNull {
                it.rewardId == RewardEntity.ID_CHEAT_DAY_LITE &&
                    it.status == RewardClaimEntity.STATUS_READY &&
                    it.benefitStart == null
            }
        } else null

        // 14. Daily Discipline Score (0..100, decoupled from virtual money)
        val todaySleepMinutes = TimeCalculationEngine.mergedIntervalMinutes(
            slicesByDay[today].orEmpty()
                .filter { it.activityType == ActivityType.SLEEP }
                .map { it.startMinuteOfDay to it.endMinuteOfDay }
        )
        val disciplineScore = computeDailyDisciplineScore(
            todayTarget = resolvedTodayTarget,
            todaySocial = todaySocial,
            todaySleepMinutes = todaySleepMinutes
        )

        val snapshot = EconomySnapshot(
            wallet = wallet,
            walletBreakdown = walletBreakdown,
            milestone1 = milestone1,
            milestone2 = milestone2,
            cycleProgress = cycleProgress,
            reward1Progress = reward1Progress,
            reward2Progress = reward2Progress,
            activeCycleEntity = updatedActiveCycle,
            allCycles = syncedAllCycles,
            rewardDefinitions = canonicalRewardDefinitions(config),
            rewardClaimHistory = rewardClaimHistory,
            todayStudyTarget = resolvedTodayTarget,
            todaySocialMedia = todaySocial,
            todayGaming = todayGaming,
            concentrationAnalytics = concentrationAnalytics,
            todayDisciplineScore = disciplineScore,
            dailyRecords = dailyEntities,
            reward1 = reward1Entity,
            reward2 = reward2Entity,
            reward1DisplayStatus = reward1DisplayStatus,
            reward2DisplayStatus = reward2DisplayStatus,
            reward1Reservation = reward1ActiveOrUpcomingRes,
            reward2Reservation = reward2ActiveOrUpcomingRes,
            rewardReservations = updatedReservations,
            rewardBenefits = updatedBenefits,
            activeRewardToday = activeRewardToday,
            occupiedRewardDates = occupiedRewardDates,
            rewardClaims = updatedClaims,
            challenge1Entity = challenge1Entity,
            challenge2Entity = challenge2Entity,
            canClaimReward1 = canClaimR1,
            canClaimReward2 = canClaimR2,
            reward1BlockReason = r1BlockReason,
            reward2BlockReason = r2BlockReason,
            pendingExemptionToActivate = pendingExemption
        )

        return EconomyReconciliationResult(
            snapshot = snapshot,
            newTransactions = newTransactions,
            updatedReservations = updatedReservations,
            updatedBenefits = updatedBenefits,
            updatedCycles = syncedAllCycles,
            updatedClaims = updatedClaims,
            triggeredEvents = events
        )
    }

    private fun reservationToDisplayStatus(status: String): RewardDisplayStatus = when (status) {
        RewardReservationEntity.STATUS_ACTIVE -> RewardDisplayStatus.ACTIVE_TODAY
        RewardReservationEntity.STATUS_UPCOMING -> RewardDisplayStatus.UPCOMING
        RewardReservationEntity.STATUS_COMPLETED -> RewardDisplayStatus.COMPLETED
        else -> RewardDisplayStatus.RESERVED
    }

    private data class DayStudyComputation(
        val totalEffectiveMinutes: Int,
        val normalMinutes: Int,
        val mediumMinutes: Int,
        val highMinutes: Int,
        val baseMilli: Long,
        val totalMilli: Long
    )

    private fun computeNonOverlappingStudyForDay(
        daySlices: List<DaySlice>,
        sessionsById: Map<String, SessionEntity>
    ): DayStudyComputation {
        val studySlices = daySlices
            .filter { it.activityType == ActivityType.STUDY && it.endMinuteOfDay > it.startMinuteOfDay }
            .sortedWith(
                compareBy<DaySlice> { it.startMinuteOfDay }
                    .thenBy { sessionsById[it.sessionId]?.createdAt ?: 0L }
                    .thenBy { it.sessionId }
            )

        if (studySlices.isEmpty()) {
            return DayStudyComputation(0, 0, 0, 0, 0L, 0L)
        }

        val occupied = mutableListOf<Pair<Int, Int>>()
        var normalMin = 0
        var mediumMin = 0
        var highMin = 0
        var baseMilli = 0L
        var totalMilli = 0L

        for (slice in studySlices) {
            val remainingSegments = subtractIntervals(
                source = listOf(slice.startMinuteOfDay to slice.endMinuteOfDay),
                toRemove = occupied
            )
            val effectiveMin = remainingSegments.sumOf { (s, e) -> (e - s).coerceAtLeast(0) }
            if (effectiveMin > 0) {
                val conc = sessionsById[slice.sessionId]?.concentrationEnum() ?: ConcentrationLevel.NORMAL
                when (conc) {
                    ConcentrationLevel.NORMAL -> normalMin += effectiveMin
                    ConcentrationLevel.MEDIUM -> mediumMin += effectiveMin
                    ConcentrationLevel.HIGH -> highMin += effectiveMin
                }
                baseMilli += studySessionEarningsMilli(effectiveMin, ConcentrationLevel.NORMAL)
                totalMilli += studySessionEarningsMilli(effectiveMin, conc)
                occupied.addAll(remainingSegments)
            }
        }

        return DayStudyComputation(
            totalEffectiveMinutes = normalMin + mediumMin + highMin,
            normalMinutes = normalMin,
            mediumMinutes = mediumMin,
            highMinutes = highMin,
            baseMilli = baseMilli,
            totalMilli = totalMilli
        )
    }

    private fun computeMilestone1(
        startDate: LocalDay,
        deadlineDate: LocalDay,
        dailyStudyMap: Map<LocalDay, Int>,
        config: EconomyConfig,
        today: LocalDay
    ): Milestone1Status {
        val targetMin = config.milestone1TargetMinutes
        val targetMoney = config.milestone1TargetMoney

        val completedMinutes = dailyStudyMap
            .filterKeys { it >= startDate }
            .values
            .sum()

        val minutesOnOrBeforeDeadline = dailyStudyMap
            .filterKeys { it >= startDate && it <= deadlineDate }
            .values
            .sum()

        val completedOnTime = minutesOnOrBeforeDeadline >= targetMin
        val rawDaysUntilDeadline = today.daysUntil(deadlineDate)

        if (completedOnTime) {
            return Milestone1Status(
                startDate = startDate,
                deadlineDate = deadlineDate,
                targetStudyMinutes = targetMin,
                recoveryStudyMinutes = 0,
                effectiveTargetStudyMinutes = targetMin,
                completedStudyMinutes = completedMinutes,
                remainingStudyMinutes = 0,
                targetMoney = targetMoney,
                earnedMoneyTowardMilestone = targetMoney,
                eligibleRewardMoney = targetMoney,
                lostRewardMoney = 0.0,
                pendingRewardMoney = 0.0,
                daysRemaining = rawDaysUntilDeadline.coerceAtLeast(0),
                overdueDays = 0,
                decayPercentagePerDay = config.overdueDecayPercentPerDay,
                totalDecayPercentage = 0.0,
                requiredDailyAverageMinutes = 0,
                isOverdue = false,
                isCompleted = true,
                completedOnTime = true
            )
        }

        if (rawDaysUntilDeadline >= 0) {
            val remainingMin = (targetMin - completedMinutes).coerceAtLeast(0)
            val earnedToward = round2(studyMinutesToMoney(completedMinutes).coerceAtMost(targetMoney))
            val pending = round2((targetMoney - earnedToward).coerceAtLeast(0.0))
            val daysDivisor = rawDaysUntilDeadline.coerceAtLeast(1)
            val reqDaily = if (remainingMin == 0) 0 else ceil(remainingMin.toDouble() / daysDivisor).toInt()

            return Milestone1Status(
                startDate = startDate,
                deadlineDate = deadlineDate,
                targetStudyMinutes = targetMin,
                recoveryStudyMinutes = 0,
                effectiveTargetStudyMinutes = targetMin,
                completedStudyMinutes = completedMinutes,
                remainingStudyMinutes = remainingMin,
                targetMoney = targetMoney,
                earnedMoneyTowardMilestone = earnedToward,
                eligibleRewardMoney = targetMoney,
                lostRewardMoney = 0.0,
                pendingRewardMoney = pending,
                daysRemaining = rawDaysUntilDeadline,
                overdueDays = 0,
                decayPercentagePerDay = config.overdueDecayPercentPerDay,
                totalDecayPercentage = 0.0,
                requiredDailyAverageMinutes = reqDaily,
                isOverdue = false,
                isCompleted = remainingMin == 0,
                completedOnTime = remainingMin == 0
            )
        }

        val overdueDays = abs(rawDaysUntilDeadline).coerceAtLeast(1)
        val earnedBeforeDeadline = studyMinutesToMoney(minutesOnOrBeforeDeadline).coerceAtMost(targetMoney)
        val unclaimedPendingBase = (targetMoney - earnedBeforeDeadline).coerceAtLeast(0.0)
        val totalDecayPct = (overdueDays * config.overdueDecayPercentPerDay).coerceAtMost(100.0)
        val lostReward = round2(unclaimedPendingBase * (totalDecayPct / 100.0))
        val eligibleReward = round2((targetMoney - lostReward).coerceAtLeast(0.0))

        val recoveryMinutes = ceil(lostReward * STUDY_MINUTES_PER_MONEY).toInt()
        val effectiveTargetMin = targetMin + recoveryMinutes
        val remainingMin = (effectiveTargetMin - completedMinutes).coerceAtLeast(0)
        val isCompletedAfterRecovery = remainingMin == 0

        val earnedToward = round2(studyMinutesToMoney(completedMinutes).coerceAtMost(targetMoney))
        val pending = if (isCompletedAfterRecovery) 0.0 else round2((eligibleReward - earnedToward).coerceAtLeast(0.0))

        return Milestone1Status(
            startDate = startDate,
            deadlineDate = deadlineDate,
            targetStudyMinutes = targetMin,
            recoveryStudyMinutes = recoveryMinutes,
            effectiveTargetStudyMinutes = effectiveTargetMin,
            completedStudyMinutes = completedMinutes,
            remainingStudyMinutes = remainingMin,
            targetMoney = targetMoney,
            earnedMoneyTowardMilestone = earnedToward,
            eligibleRewardMoney = eligibleReward,
            lostRewardMoney = lostReward,
            pendingRewardMoney = pending,
            daysRemaining = 0,
            overdueDays = overdueDays,
            decayPercentagePerDay = config.overdueDecayPercentPerDay,
            totalDecayPercentage = totalDecayPct,
            requiredDailyAverageMinutes = remainingMin,
            isOverdue = !isCompletedAfterRecovery,
            isCompleted = isCompletedAfterRecovery,
            completedOnTime = false
        )
    }

    private fun computeMilestone2(
        milestone1: Milestone1Status,
        reward1ClaimedAt: Long?,
        sessions: List<SessionEntity>,
        sessionsById: Map<String, SessionEntity>,
        config: EconomyConfig,
        today: LocalDay,
        timeZone: TimeZone
    ): Milestone2Status {
        val unlocked = milestone1.completedOnTime && reward1ClaimedAt != null
        if (!unlocked || reward1ClaimedAt == null) {
            return Milestone2Status(
                isUnlocked = false,
                startDate = null,
                deadlineDate = null,
                targetMoney = config.milestone2TargetMoney,
                earnedMoney = 0.0,
                remainingMoney = config.milestone2TargetMoney,
                requiredStudyMinutesRemaining = ceil(config.milestone2TargetMoney * STUDY_MINUTES_PER_MONEY).toInt(),
                daysRemaining = config.milestone2Days,
                isCompleted = false,
                isExpired = false
            )
        }

        val startDate = LocalDay.fromEpochMillis(reward1ClaimedAt, timeZone)
        val deadlineDate = startDate.plusDays(config.milestone2Days)

        val eligibleSessions = sessions.filter { s ->
            s.activityEnum() == ActivityType.STUDY &&
                (s.startDateTime >= reward1ClaimedAt || s.createdAt >= reward1ClaimedAt)
        }
        val slicesByDay = TimeCalculationEngine.sliceSessionsByDay(eligibleSessions, timeZone)
        val earnedMilliInWindow = slicesByDay
            .filterKeys { it >= startDate && it <= deadlineDate }
            .values
            .sumOf { slices -> computeNonOverlappingStudyForDay(slices, sessionsById).totalMilli }

        val targetMilli = toMilli(config.milestone2TargetMoney)
        val cappedEarnedMilli = earnedMilliInWindow.coerceAtMost(targetMilli)
        val remainingMilli = (targetMilli - cappedEarnedMilli).coerceAtLeast(0L)
        val earnedMoney = fromMilli(cappedEarnedMilli)
        val remainingMoney = fromMilli(remainingMilli)
        val reqStudyRemaining = ceil(remainingMoney * STUDY_MINUTES_PER_MONEY).toInt()
        val daysRemaining = today.daysUntil(deadlineDate).coerceAtLeast(0)
        val isCompleted = cappedEarnedMilli >= targetMilli
        val isExpired = !isCompleted && today > deadlineDate

        return Milestone2Status(
            isUnlocked = true,
            startDate = startDate,
            deadlineDate = deadlineDate,
            targetMoney = config.milestone2TargetMoney,
            earnedMoney = earnedMoney,
            remainingMoney = remainingMoney,
            requiredStudyMinutesRemaining = reqStudyRemaining,
            daysRemaining = daysRemaining,
            isCompleted = isCompleted,
            isExpired = isExpired
        )
    }

    /**
     * Combined Social Media & Video Content (Instagram + YouTube) daily penalty calculation (Sections 1 & 5):
     * - Normal day:
     *     First 120m: floor(min(combined, 120) / 10) * 0.05 (max 0.60)
     *     Excess > 120m: floor((combined - 120) / 10) * 0.25
     * - Scheduled Reward 01 active day:
     *     First 120m of combined Instagram + YouTube: EXEMPT (0.00 penalty)
     *     Usage exceeding 120m: normal excess penalty applies (floor((combined - 120) / 10) * 0.25)
     */
    fun computeSocialMediaDayStatus(
        day: LocalDay,
        daySlices: List<DaySlice>,
        isReward01ExemptDay: Boolean,
        legacyExemptions: List<RewardClaimEntity>,
        config: EconomyConfig,
        nowMillis: Long,
        timeZone: TimeZone
    ): SocialMediaDayStatus {
        val igIntervals = daySlices
            .filter { it.activityType == ActivityType.INSTAGRAM }
            .map { it.startMinuteOfDay to it.endMinuteOfDay }
        val ytIntervals = daySlices
            .filter { it.activityType == ActivityType.YOUTUBE }
            .map { it.startMinuteOfDay to it.endMinuteOfDay }
        val combinedIntervals = igIntervals + ytIntervals

        val igMinutes = TimeCalculationEngine.mergedIntervalMinutes(igIntervals)
        val ytMinutes = TimeCalculationEngine.mergedIntervalMinutes(ytIntervals)
        val totalUsage = TimeCalculationEngine.mergedIntervalMinutes(combinedIntervals)

        val threshold = config.socialNormalThresholdMinutes // 120m
        val normalRateMilli = toMilli(config.normalSocialPenaltyPer10Min) // 50L
        val excessRateMilli = toMilli(config.excessSocialPenaltyPer10Min) // 250L

        if (isReward01ExemptDay) {
            // Section 5: First 2 hours (120m) of combined Instagram + YouTube are exempt; excess > 120m charged at excess rate
            val exemptUsage = minOf(totalUsage, REWARD_SOCIAL_EXEMPTION_MINUTES)
            val excessMinutes = (totalUsage - REWARD_SOCIAL_EXEMPTION_MINUTES).coerceAtLeast(0)
            val excessIntervals = excessMinutes / 10
            val excessPenaltyMilli = excessIntervals * excessRateMilli
            val exemptionRemMin = (REWARD_SOCIAL_EXEMPTION_MINUTES - totalUsage).coerceAtLeast(0)
            val minutesUntilNext = if (excessMinutes == 0) {
                if (exemptionRemMin > 0) exemptionRemMin + 10 else 10
            } else {
                10 - (excessMinutes % 10)
            }

            return SocialMediaDayStatus(
                day = day,
                instagramMinutes = igMinutes,
                youtubeMinutes = ytMinutes,
                totalUsageMinutes = totalUsage,
                isReward01ExemptDay = true,
                exemptAllowanceMinutes = REWARD_SOCIAL_EXEMPTION_MINUTES,
                exemptUsageMinutes = exemptUsage,
                chargeableUsageMinutes = excessMinutes,
                normalThresholdMinutes = threshold,
                normalUsageMinutes = 0,
                normalRemainingMinutes = exemptionRemMin,
                excessMinutes = excessMinutes,
                normalCompletedIntervals = 0,
                completedExcessIntervals = excessIntervals,
                minutesUntilNextPenalty = minutesUntilNext,
                normalPenaltyAmount = 0.0,
                excessPenaltyAmount = fromMilli(excessPenaltyMilli),
                penaltyAmount = fromMilli(excessPenaltyMilli),
                normalRatePer10Min = config.normalSocialPenaltyPer10Min,
                penaltyRatePer10Min = config.excessSocialPenaltyPer10Min,
                isLimitExceeded = excessMinutes > 0,
                activeExemptionClaim = null,
                exemptionRemainingMinutes = exemptionRemMin
            )
        }

        // Support legacy v2 timestamp exemptions if present on non-reservation days
        val dayStartMs = day.startOfDayMillis(timeZone)
        val dayEndMs = day.endOfDayExclusiveMillis(timeZone)
        val exemptIntervalsOnDay = legacyExemptions.mapNotNull { claim ->
            val bStart = claim.benefitStart ?: return@mapNotNull null
            val bEnd = claim.benefitEnd ?: return@mapNotNull null
            val segStart = maxOf(bStart, dayStartMs)
            val segEnd = minOf(bEnd, dayEndMs)
            if (segEnd > segStart) {
                val sMin = ((segStart - dayStartMs) / 60_000L).toInt().coerceIn(0, 1440)
                val eMin = ((segEnd - dayStartMs) / 60_000L).toInt().coerceIn(sMin, 1440)
                if (eMin > sMin) sMin to eMin else null
            } else null
        }

        val chargeableIntervals = subtractIntervals(combinedIntervals, exemptIntervalsOnDay)
        val chargeableUsage = TimeCalculationEngine.mergedIntervalMinutes(chargeableIntervals)
        val exemptUsage = (totalUsage - chargeableUsage).coerceAtLeast(0)

        val normalUsage = minOf(chargeableUsage, threshold)
        val normalRemaining = (threshold - chargeableUsage).coerceAtLeast(0)
        val excessMinutes = (chargeableUsage - threshold).coerceAtLeast(0)

        val normalIntervals = normalUsage / 10
        val excessIntervals = excessMinutes / 10

        val normalPenaltyMilli = normalIntervals * normalRateMilli
        val excessPenaltyMilli = excessIntervals * excessRateMilli
        val totalPenaltyMilli = normalPenaltyMilli + excessPenaltyMilli

        val minutesUntilNext = if (chargeableUsage == 0) 10 else 10 - (chargeableUsage % 10)

        val activeClaim = legacyExemptions.firstOrNull { claim ->
            val bStart = claim.benefitStart ?: return@firstOrNull false
            val bEnd = claim.benefitEnd ?: return@firstOrNull false
            nowMillis in bStart until bEnd
        }
        val exemptionRemMin = activeClaim?.benefitEnd?.let { endMs ->
            ceil(((endMs - nowMillis).coerceAtLeast(0L)) / 60_000.0).toInt()
        } ?: 0

        return SocialMediaDayStatus(
            day = day,
            instagramMinutes = igMinutes,
            youtubeMinutes = ytMinutes,
            totalUsageMinutes = totalUsage,
            isReward01ExemptDay = false,
            exemptAllowanceMinutes = if (activeClaim != null) REWARD_SOCIAL_EXEMPTION_MINUTES else 0,
            exemptUsageMinutes = exemptUsage,
            chargeableUsageMinutes = chargeableUsage,
            normalThresholdMinutes = threshold,
            normalUsageMinutes = normalUsage,
            normalRemainingMinutes = normalRemaining,
            excessMinutes = excessMinutes,
            normalCompletedIntervals = normalIntervals,
            completedExcessIntervals = excessIntervals,
            minutesUntilNextPenalty = minutesUntilNext,
            normalPenaltyAmount = fromMilli(normalPenaltyMilli),
            excessPenaltyAmount = fromMilli(excessPenaltyMilli),
            penaltyAmount = fromMilli(totalPenaltyMilli),
            normalRatePer10Min = config.normalSocialPenaltyPer10Min,
            penaltyRatePer10Min = config.excessSocialPenaltyPer10Min,
            isLimitExceeded = excessMinutes > 0,
            activeExemptionClaim = activeClaim,
            exemptionRemainingMinutes = exemptionRemMin
        )
    }

    fun computeGamingDayStatus(
        day: LocalDay,
        daySlices: List<DaySlice>,
        config: EconomyConfig
    ): GamingDayStatus {
        val gamingIntervals = daySlices
            .filter { it.activityType == ActivityType.VIDEO_GAMES }
            .map { it.startMinuteOfDay to it.endMinuteOfDay }

        val totalUsage = TimeCalculationEngine.mergedIntervalMinutes(gamingIntervals)
        val threshold = config.gamingNormalThresholdMinutes // 120m
        val normalUsage = minOf(totalUsage, threshold)
        val normalRemaining = (threshold - totalUsage).coerceAtLeast(0)
        val excessMinutes = (totalUsage - threshold).coerceAtLeast(0)

        val normalIntervals = normalUsage / 10
        val excessIntervals = excessMinutes / 10

        val normalRateMilli = toMilli(config.normalGamingPenaltyPer10Min) // 25L
        val excessRateMilli = toMilli(config.excessGamingPenaltyPer10Min) // 250L
        val normalPenaltyMilli = normalIntervals * normalRateMilli
        val excessPenaltyMilli = excessIntervals * excessRateMilli
        val totalPenaltyMilli = normalPenaltyMilli + excessPenaltyMilli

        val minutesUntilNext = if (totalUsage == 0) 10 else 10 - (totalUsage % 10)

        return GamingDayStatus(
            day = day,
            totalUsageMinutes = totalUsage,
            normalThresholdMinutes = threshold,
            normalUsageMinutes = normalUsage,
            normalRemainingMinutes = normalRemaining,
            excessMinutes = excessMinutes,
            normalCompletedIntervals = normalIntervals,
            completedExcessIntervals = excessIntervals,
            minutesUntilNextPenalty = minutesUntilNext,
            normalPenaltyAmount = fromMilli(normalPenaltyMilli),
            excessPenaltyAmount = fromMilli(excessPenaltyMilli),
            penaltyAmount = fromMilli(totalPenaltyMilli),
            normalRatePer10Min = config.normalGamingPenaltyPer10Min,
            excessRatePer10Min = config.excessGamingPenaltyPer10Min,
            isLimitExceeded = excessMinutes > 0
        )
    }

    private fun subtractIntervals(
        source: List<Pair<Int, Int>>,
        toRemove: List<Pair<Int, Int>>
    ): List<Pair<Int, Int>> {
        if (source.isEmpty() || toRemove.isEmpty()) return source
        var current = source
        for ((remStart, remEnd) in toRemove) {
            val next = mutableListOf<Pair<Int, Int>>()
            for ((s, e) in current) {
                if (e <= remStart || s >= remEnd) {
                    next += s to e
                } else {
                    if (s < remStart) next += s to remStart
                    if (e > remEnd) next += remEnd to e
                }
            }
            current = next
        }
        return current
    }

    private fun computeDailyDisciplineScore(
        todayTarget: DailyStudyTargetStatus,
        todaySocial: SocialMediaDayStatus,
        todaySleepMinutes: Int
    ): DailyDisciplineScore {
        val reqStudy = todayTarget.totalRequiredMinutes.coerceAtLeast(1)
        val studyPoints = ((todayTarget.completedMinutes.toDouble() / reqStudy.toDouble()) * 50.0)
            .roundToInt()
            .coerceIn(0, 50)

        val socialPoints = if (todaySocial.excessMinutes <= 0) {
            30
        } else {
            (30 - ((todaySocial.excessMinutes + 9) / 10) * 5).coerceIn(0, 30)
        }

        val sleepPoints = ((todaySleepMinutes.toDouble() / 420.0) * 20.0)
            .roundToInt()
            .coerceIn(0, 20)

        return DailyDisciplineScore(
            totalScore = (studyPoints + socialPoints + sleepPoints).coerceIn(0, 100),
            studyPoints = studyPoints,
            socialMediaPoints = socialPoints,
            sleepPoints = sleepPoints,
            sleepMinutes = todaySleepMinutes
        )
    }
}
