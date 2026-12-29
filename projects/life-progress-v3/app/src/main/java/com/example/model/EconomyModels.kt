package com.example.model

import com.example.data.DailyDisciplineEntity
import com.example.data.RewardBenefitEntity
import com.example.data.RewardClaimEntity
import com.example.data.RewardCycleEntity
import com.example.data.RewardDefinitionEntity
import com.example.data.RewardEntity
import com.example.data.RewardReservationEntity
import com.example.data.StudyChallengeEntity
import com.example.data.TransactionEntity
import com.example.data.WalletEntity

enum class ConcentrationLevel(
    val storageKey: String,
    val label: String,
    val multiplier: Double,
    val bonusPercent: Int,
    val subtitle: String
) {
    NORMAL("normal", "NORMAL", 1.00, 0, "Standard earnings"),
    MEDIUM("medium", "MEDIUM", 1.05, 5, "+5% bonus"),
    HIGH("high", "HIGH", 1.10, 10, "+10% bonus");

    companion object {
        fun fromKey(key: String?): ConcentrationLevel =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: NORMAL
    }
}

enum class PenaltySource {
    SOCIAL_MEDIA,
    GAMING,
    HISTORICAL_ADJUSTMENT
}

enum class RewardDisplayStatus(val label: String) {
    LOCKED("LOCKED"),
    IN_PROGRESS("IN PROGRESS"),
    CLAIMABLE("CLAIMABLE"),
    RESERVED("RESERVED"),
    UPCOMING("UPCOMING"),
    ACTIVE_TODAY("ACTIVE TODAY"),
    COMPLETED("COMPLETED"),
    EXPIRED("EXPIRED")
}

enum class TransactionCategory(val storageKey: String, val label: String) {
    STUDY_EARNING("STUDY_EARNING", "Study Earnings"),
    SOCIAL_PENALTY("SOCIAL_PENALTY", "Social & Video Penalties"),
    GAMING_PENALTY("GAMING_PENALTY", "Gaming Penalties"),
    MILESTONE_BONUS("MILESTONE_BONUS", "Milestones"),
    REWARD_CLAIM("REWARD_CLAIM", "Reward Claims"),
    DEADLINE_DECAY("DEADLINE_DECAY", "Deadline Decay"),
    CORRECTION("CORRECTION", "Corrections");

    companion object {
        fun fromKey(key: String): TransactionCategory =
            entries.firstOrNull { it.storageKey == key } ?: CORRECTION
    }
}

data class EconomyConfig(
    val dailyMinStudyMinutes: Int = 300,           // 5 hours normal minimum
    val rewardDayStudyMinutes: Int = 180,          // 3 hours on a scheduled reward day
    val milestone1TargetMinutes: Int = 6000,       // 100 hours
    val milestone1TargetMoney: Double = 20.0,
    val milestone1Days: Int = 20,
    val overdueDecayPercentPerDay: Double = 5.0,   // 5% per overdue day
    val socialNormalThresholdMinutes: Int = 120,   // 2 hours combined Instagram + YouTube threshold
    val normalSocialPenaltyPer10Min: Double = 0.05,// 0.05 per 10m up to 2h
    val excessSocialPenaltyPer10Min: Double = 0.25,// 0.25 per 10m after 2h
    val gamingNormalThresholdMinutes: Int = 60,    // Reward Economy 4.0: 1 hour normal gaming threshold
    val normalGamingPenaltyPer10Min: Double = 0.025,// 0.025 per 10m up to 1h
    val excessGamingPenaltyPer10Min: Double = 0.25,// 0.25 per 10m after 1h
    val reward2TargetMinutes: Int = 9000,          // Reward Economy 4.0: 150 study hours (independent of Reward 01)
    val milestone2TargetMoney: Double = 30.0,
    val milestone2Days: Int = 10,
    val allowNegativeBalance: Boolean = true,      // Discipline Economy 2.0+ supports negative balances
    val challenge1StartDateIso: String? = null     // null -> auto-initialized on first launch/earliest session
)

data class Milestone1Status(
    val startDate: LocalDay,
    val deadlineDate: LocalDay,
    val targetStudyMinutes: Int,          // base 6000m (100h)
    val recoveryStudyMinutes: Int,        // extra study needed to recover decayed pending reward
    val effectiveTargetStudyMinutes: Int, // target + recovery
    val completedStudyMinutes: Int,
    val remainingStudyMinutes: Int,
    val targetMoney: Double,              // 20.00
    val earnedMoneyTowardMilestone: Double,
    val eligibleRewardMoney: Double,      // reduced by decay on unclaimed portion if overdue
    val lostRewardMoney: Double,          // total pending reward decayed
    val pendingRewardMoney: Double,       // remaining unclaimed reward available to earn
    val daysRemaining: Int,               // >= 0 when before/on deadline
    val overdueDays: Int,                 // > 0 when past deadline and incomplete
    val decayPercentagePerDay: Double,
    val totalDecayPercentage: Double,
    val requiredDailyAverageMinutes: Int,
    val isOverdue: Boolean,
    val isCompleted: Boolean,
    val completedOnTime: Boolean
)

data class Milestone2Status(
    val isUnlocked: Boolean,
    val startDate: LocalDay?,
    val deadlineDate: LocalDay?,
    val targetMoney: Double,              // 30.00
    val earnedMoney: Double,
    val remainingMoney: Double,
    val requiredStudyMinutesRemaining: Int,
    val daysRemaining: Int,
    val isCompleted: Boolean,
    val isExpired: Boolean
)

/**
 * Tracks an individual past date's remaining uncompensated study deficit in FIFO order.
 */
data class DeficitOriginEntry(
    val originDate: LocalDay,
    val originalDeficitMinutes: Int,
    val remainingMinutes: Int
)

data class DailyStudyTargetStatus(
    val day: LocalDay,
    val normalTargetMinutes: Int,         // 300m (5h) or 180m (3h) if reward day active
    val standardDailyTargetMinutes: Int,  // always config.dailyMinStudyMinutes (5h)
    val isRewardDayReducedTarget: Boolean,// true when scheduled Reward 01 or Reward 02 is active today
    val activeRewardName: String?,        // e.g. "Cheat Day Lite" or "Premium Celebration"
    val previousDeficitMinutes: Int,      // total outstanding deficit carried in from prior days
    val outstandingDeficits: List<DeficitOriginEntry>, // remaining origin dates (after today's extra study clears oldest first)
    val initialDayDeficits: List<DeficitOriginEntry>,  // origin dates entering today before today's study
    val totalRequiredMinutes: Int,        // normalTargetMinutes + previousDeficitMinutes
    val completedMinutes: Int,
    val deficitClearedTodayMinutes: Int,
    val remainingMinutes: Int,
    val isTargetCompleted: Boolean,
    val extraStudyBeyondTargetMinutes: Int
) {
    val hasDeficit: Boolean get() = previousDeficitMinutes > 0
    val remainingCompensationMinutes: Int get() = outstandingDeficits.sumOf { it.remainingMinutes }
    val isLargeDeficit: Boolean get() = remainingCompensationMinutes > 240 // > 4h severe warning
}

/**
 * Combined Social Media & Video Content (Instagram + YouTube) daily usage and penalty status.
 */
data class SocialMediaDayStatus(
    val day: LocalDay,
    val instagramMinutes: Int,
    val youtubeMinutes: Int,
    val totalUsageMinutes: Int,           // combined Instagram + YouTube
    val isReward01ExemptDay: Boolean,     // true when Reward 01 is scheduled for this exact calendar day
    val exemptAllowanceMinutes: Int,      // 120m on Reward 01 active day, else 0m
    val exemptUsageMinutes: Int,          // usage covered by Reward 01 2h exemption
    val chargeableUsageMinutes: Int,      // total - exempt
    val normalThresholdMinutes: Int,      // 120m (2h)
    val normalUsageMinutes: Int,          // chargeable minutes in normal 0..120m tier (0 on Reward 01 day)
    val normalRemainingMinutes: Int,      // max(0, 120 - totalUsageMinutes)
    val excessMinutes: Int,               // max(0, totalUsageMinutes - 120)
    val normalCompletedIntervals: Int,    // floor(normalUsage / 10)
    val completedExcessIntervals: Int,    // floor(excessMinutes / 10)
    val minutesUntilNextPenalty: Int,     // 1..10
    val normalPenaltyAmount: Double,      // normalCompletedIntervals * 0.05
    val excessPenaltyAmount: Double,      // completedExcessIntervals * 0.25
    val penaltyAmount: Double,            // normal + excess
    val normalRatePer10Min: Double,       // 0.05
    val penaltyRatePer10Min: Double,      // 0.25 (excess)
    val isLimitExceeded: Boolean,         // excessMinutes > 0
    val activeExemptionClaim: RewardClaimEntity?,
    val exemptionRemainingMinutes: Int
)

data class GamingDayStatus(
    val day: LocalDay,
    val totalUsageMinutes: Int,
    val normalThresholdMinutes: Int,      // 120m (2h)
    val normalUsageMinutes: Int,          // min(total, 120)
    val normalRemainingMinutes: Int,      // max(0, 120 - total)
    val excessMinutes: Int,               // max(0, total - 120)
    val normalCompletedIntervals: Int,    // floor(normalUsage / 10)
    val completedExcessIntervals: Int,    // floor(excessMinutes / 10)
    val minutesUntilNextPenalty: Int,     // 1..10
    val normalPenaltyAmount: Double,      // normalCompletedIntervals * 0.025
    val excessPenaltyAmount: Double,      // completedExcessIntervals * 0.25
    val penaltyAmount: Double,            // normal + excess
    val normalRatePer10Min: Double,       // 0.025
    val excessRatePer10Min: Double,       // 0.25
    val isLimitExceeded: Boolean          // total > 120m
)

data class ActiveRewardDayInfo(
    val reservation: RewardReservationEntity,
    val rewardName: String,
    val isCheatDayLite: Boolean,
    val isPremiumCelebration: Boolean,
    val benefits: List<RewardBenefitEntity>,
    val socialExemptionUsedMinutes: Int,
    val socialExemptionRemainingMinutes: Int,
    val reducedStudyTargetMinutes: Int
)

data class ConcentrationAnalytics(
    val normalMinutes: Int,
    val mediumMinutes: Int,
    val highMinutes: Int,
    val normalSessionCount: Int,
    val mediumSessionCount: Int,
    val highSessionCount: Int,
    val totalBaseStudyMoney: Double,
    val totalConcentrationBonusMoney: Double,
    val mostFrequentLevel: ConcentrationLevel?
) {
    val totalStudyMinutes: Int get() = normalMinutes + mediumMinutes + highMinutes
}

data class WalletBreakdown(
    val currentBalance: Double,
    val totalStudyEarnings: Double,        // base + concentration bonus
    val totalBaseStudyEarnings: Double,
    val totalConcentrationBonuses: Double,
    val totalSocialDeductions: Double,
    val totalGamingDeductions: Double,
    val totalOtherDeductions: Double,
    val totalRewardsSpent: Double
) {
    val isNegative: Boolean get() = currentBalance < -0.0005
    val amountToReturnToZero: Double get() = if (isNegative) -currentBalance else 0.0
}

data class DailyDisciplineScore(
    val totalScore: Int,         // 0..100
    val studyPoints: Int,        // 0..50
    val socialMediaPoints: Int,  // 0..30
    val sleepPoints: Int,        // 0..20
    val sleepMinutes: Int
)

/**
 * Cleanly separates the five independent economy counters (Reward Economy 4.0 Section 3):
 * 1. Lifetime study hours
 * 2. Lifetime earned money
 * 3. Current reward-cycle study hours
 * 4. Current reward-cycle eligible earnings
 * 5. Current wallet balance
 */
data class RewardCycleProgress(
    val cycleId: String,
    val cycleNumber: Int,
    val cycleStartDate: LocalDay,
    val cycleStartTimestampMillis: Long,
    val lifetimeStudyMinutes: Int,
    val lifetimeEarnedMoney: Double,
    val cycleStudyMinutes: Int,
    val cycleEligibleEarnedMoney: Double,
    val walletBalance: Double
)

/**
 * Independent unlock and progress state for a single reward in the current reward cycle.
 */
data class IndependentRewardProgress(
    val rewardId: String,
    val name: String,
    val cost: Double,
    val targetStudyMinutes: Int,
    val targetMoney: Double,
    val completedStudyMinutes: Int,
    val earnedMoney: Double,
    val remainingStudyMinutes: Int,
    val remainingMoney: Double,
    val displayStatus: RewardDisplayStatus,
    val canClaim: Boolean,
    val blockReason: String?,
    val activeOrUpcomingReservation: RewardReservationEntity?
) {
    val studyProgressFraction: Float
        get() = (completedStudyMinutes.toFloat() / targetStudyMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val moneyProgressFraction: Float
        get() = (earnedMoney.toFloat() / targetMoney.coerceAtLeast(0.01).toFloat()).coerceIn(0f, 1f)
}

/**
 * Permanent Reward Claim History entry combining claim, reservation, and closed cycle audit details.
 */
data class RewardClaimHistoryItem(
    val claimNumber: Int,
    val claim: RewardClaimEntity,
    val rewardName: String,
    val rewardTypeLabel: String,
    val amountSpent: Double,
    val claimedAt: Long,
    val selectedRewardDate: LocalDay?,
    val effectiveStatus: RewardDisplayStatus,
    val cycleNumber: Int,
    val cycleStudyMinutes: Int,
    val cycleEarnedMoney: Double,
    val unlockRequirements: String,
    val transactionReference: String,
    val activatedAt: Long?,
    val completedAt: Long?,
    val reservation: RewardReservationEntity?
)

data class EconomySnapshot(
    val wallet: WalletEntity,
    val walletBreakdown: WalletBreakdown,
    val milestone1: Milestone1Status,
    val milestone2: Milestone2Status,
    val cycleProgress: RewardCycleProgress,
    val reward1Progress: IndependentRewardProgress,
    val reward2Progress: IndependentRewardProgress,
    val activeCycleEntity: RewardCycleEntity,
    val allCycles: List<RewardCycleEntity>,
    val rewardDefinitions: List<RewardDefinitionEntity>,
    val rewardClaimHistory: List<RewardClaimHistoryItem>,
    val todayStudyTarget: DailyStudyTargetStatus,
    val todaySocialMedia: SocialMediaDayStatus,
    val todayGaming: GamingDayStatus,
    val concentrationAnalytics: ConcentrationAnalytics,
    val todayDisciplineScore: DailyDisciplineScore,
    val dailyRecords: List<DailyDisciplineEntity>,
    val reward1: RewardEntity,
    val reward2: RewardEntity,
    val reward1DisplayStatus: RewardDisplayStatus,
    val reward2DisplayStatus: RewardDisplayStatus,
    val reward1Reservation: RewardReservationEntity?,
    val reward2Reservation: RewardReservationEntity?,
    val rewardReservations: List<RewardReservationEntity>,
    val rewardBenefits: List<RewardBenefitEntity>,
    val activeRewardToday: ActiveRewardDayInfo?,
    val occupiedRewardDates: Set<LocalDay>,
    val rewardClaims: List<RewardClaimEntity>,
    val challenge1Entity: StudyChallengeEntity,
    val challenge2Entity: StudyChallengeEntity?,
    val canClaimReward1: Boolean,
    val canClaimReward2: Boolean,
    val reward1BlockReason: String?,
    val reward2BlockReason: String?,
    val pendingExemptionToActivate: RewardClaimEntity?
)

sealed interface EconomyAnimationEvent {
    val eventId: Long

    data class MoneyEarned(
        override val eventId: Long,
        val previousBalance: Double,
        val amountEarned: Double,
        val newBalance: Double,
        val reason: String,
        val concentrationLevel: ConcentrationLevel? = null,
        val studyDurationMinutes: Int = 0,
        val bonusPercent: Int = 0
    ) : EconomyAnimationEvent

    data class MoneyLost(
        override val eventId: Long,
        val previousBalance: Double,
        val amountLost: Double,
        val newBalance: Double,
        val reason: String,
        val source: PenaltySource = PenaltySource.SOCIAL_MEDIA,
        val normalPenalty: Double = 0.0,
        val excessPenalty: Double = 0.0,
        val isExcessTriggered: Boolean = false,
        val instagramMinutes: Int = 0,
        val youtubeMinutes: Int = 0,
        val combinedSocialMinutes: Int = 0,
        val excessMinutes: Int = 0
    ) : EconomyAnimationEvent

    data class FirstMilestoneCompleted(
        override val eventId: Long,
        val totalHours: Double,
        val unlockedMoney: Double
    ) : EconomyAnimationEvent

    data class SecondMilestoneCompleted(
        override val eventId: Long,
        val unlockedMoney: Double
    ) : EconomyAnimationEvent

    data class RewardClaimed(
        override val eventId: Long,
        val rewardName: String,
        val cost: Double,
        val includesExemption: Boolean,
        val scheduledDate: LocalDay? = null
    ) : EconomyAnimationEvent

    /**
     * Triggered once when today matches a scheduled RewardReservation's selected date.
     */
    data class RewardDayActivated(
        override val eventId: Long,
        val reservationId: String,
        val rewardId: String,
        val rewardName: String,
        val selectedDate: LocalDay,
        val isCheatDayLite: Boolean
    ) : EconomyAnimationEvent
}

data class EconomyReconciliationResult(
    val snapshot: EconomySnapshot,
    val newTransactions: List<TransactionEntity>,
    val updatedReservations: List<RewardReservationEntity> = emptyList(),
    val updatedBenefits: List<RewardBenefitEntity> = emptyList(),
    val updatedCycles: List<RewardCycleEntity> = emptyList(),
    val updatedClaims: List<RewardClaimEntity> = emptyList(),
    val triggeredEvents: List<EconomyAnimationEvent>
)
