package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wallet")
data class WalletEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = SINGLETON_ID,

    @ColumnInfo(name = "balance")
    val balance: Double = 0.0,

    @ColumnInfo(name = "total_earned")
    val totalEarned: Double = 0.0,

    @ColumnInfo(name = "total_lost")
    val totalLost: Double = 0.0,

    @ColumnInfo(name = "total_spent")
    val totalSpent: Double = 0.0,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = "primary_wallet"
    }
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["created_at"]),
        Index(value = ["type"])
    ]
)
data class TransactionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "type")
    val type: String, // STUDY_EARNING, SOCIAL_PENALTY, GAMING_PENALTY, MILESTONE_BONUS, REWARD_CLAIM, DEADLINE_DECAY, CORRECTION

    @ColumnInfo(name = "amount")
    val amount: Double, // positive for credit, negative for debit

    @ColumnInfo(name = "description")
    val description: String,

    @ColumnInfo(name = "reference_session_ids")
    val referenceSessionIds: String = "", // comma-separated session IDs or reference keys

    @ColumnInfo(name = "previous_balance")
    val previousBalance: Double,

    @ColumnInfo(name = "new_balance")
    val newBalance: Double,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "activity_type", defaultValue = "")
    val activityType: String = "",

    @ColumnInfo(name = "daily_usage_minutes", defaultValue = "0")
    val dailyUsageMinutes: Int = 0,

    @ColumnInfo(name = "normal_penalty", defaultValue = "0.0")
    val normalPenalty: Double = 0.0,

    @ColumnInfo(name = "excess_penalty", defaultValue = "0.0")
    val excessPenalty: Double = 0.0,

    @ColumnInfo(name = "calculation_reference", defaultValue = "")
    val calculationReference: String = ""
)

@Entity(tableName = "study_challenges")
data class StudyChallengeEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String, // "milestone_1_100h" or "milestone_2_30m"

    @ColumnInfo(name = "challenge_type")
    val challengeType: String, // FIRST_MILESTONE_100H, SECOND_MILESTONE_30M

    @ColumnInfo(name = "target_study_minutes")
    val targetStudyMinutes: Int,

    @ColumnInfo(name = "target_money")
    val targetMoney: Double,

    @ColumnInfo(name = "start_date")
    val startDate: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "deadline")
    val deadline: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "completed_minutes")
    val completedMinutes: Int = 0,

    @ColumnInfo(name = "status")
    val status: String, // LOCKED, ACTIVE, OVERDUE, COMPLETED_ON_TIME, COMPLETED_LATE, EXPIRED

    @ColumnInfo(name = "reward_decay_percentage")
    val rewardDecayPercentage: Double = 5.0,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
) {
    companion object {
        const val ID_MILESTONE_1 = "milestone_1_100h"
        const val ID_MILESTONE_2 = "milestone_2_30m"

        const val TYPE_MILESTONE_1 = "FIRST_MILESTONE_100H"
        const val TYPE_MILESTONE_2 = "SECOND_MILESTONE_30M"

        const val STATUS_LOCKED = "LOCKED"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_OVERDUE = "OVERDUE"
        const val STATUS_COMPLETED_ON_TIME = "COMPLETED_ON_TIME"
        const val STATUS_COMPLETED_LATE = "COMPLETED_LATE"
        const val STATUS_EXPIRED = "EXPIRED"
    }
}

@Entity(tableName = "daily_discipline")
data class DailyDisciplineEntity(
    @PrimaryKey
    @ColumnInfo(name = "date")
    val date: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "actual_study_minutes")
    val actualStudyMinutes: Int,

    @ColumnInfo(name = "required_study_minutes")
    val requiredStudyMinutes: Int,

    @ColumnInfo(name = "carried_deficit_minutes")
    val carriedDeficitMinutes: Int,

    @ColumnInfo(name = "social_media_minutes")
    val socialMediaMinutes: Int,

    @ColumnInfo(name = "social_media_penalty")
    val socialMediaPenalty: Double,

    @ColumnInfo(name = "daily_target_completed")
    val dailyTargetCompleted: Boolean,

    @ColumnInfo(name = "social_normal_penalty", defaultValue = "0.0")
    val socialNormalPenalty: Double = 0.0,

    @ColumnInfo(name = "social_excess_penalty", defaultValue = "0.0")
    val socialExcessPenalty: Double = 0.0,

    @ColumnInfo(name = "gaming_minutes", defaultValue = "0")
    val gamingMinutes: Int = 0,

    @ColumnInfo(name = "gaming_normal_penalty", defaultValue = "0.0")
    val gamingNormalPenalty: Double = 0.0,

    @ColumnInfo(name = "gaming_excess_penalty", defaultValue = "0.0")
    val gamingExcessPenalty: Double = 0.0,

    @ColumnInfo(name = "gaming_penalty", defaultValue = "0.0")
    val gamingPenalty: Double = 0.0,

    // Reward System 3.0 combined social media & study compensation columns
    @ColumnInfo(name = "instagram_minutes", defaultValue = "0")
    val instagramMinutes: Int = 0,

    @ColumnInfo(name = "youtube_minutes", defaultValue = "0")
    val youtubeMinutes: Int = 0,

    @ColumnInfo(name = "combined_social_media_minutes", defaultValue = "0")
    val combinedSocialMediaMinutes: Int = 0,

    @ColumnInfo(name = "normal_study_requirement_minutes", defaultValue = "300")
    val normalStudyRequirementMinutes: Int = 300,

    @ColumnInfo(name = "reward_study_requirement_minutes")
    val rewardStudyRequirementMinutes: Int? = null,

    @ColumnInfo(name = "compensation_minutes", defaultValue = "0")
    val compensationMinutes: Int = 0,

    @ColumnInfo(name = "compensation_status", defaultValue = "NONE")
    val compensationStatus: String = "NONE" // NONE, PENDING, CLEARED, SEVERE
)

@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String, // "reward_cheat_day_lite", "reward_premium_celebration"

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "cost")
    val cost: Double,

    @ColumnInfo(name = "unlock_condition")
    val unlockCondition: String,

    @ColumnInfo(name = "status")
    val status: String, // LOCKED, IN_PROGRESS, CLAIMABLE, RESERVED, UPCOMING, ACTIVE_TODAY, COMPLETED, EXPIRED, UNLOCKED, CLAIMED

    @ColumnInfo(name = "claimed_at")
    val claimedAt: Long? = null
) {
    companion object {
        const val ID_CHEAT_DAY_LITE = "reward_cheat_day_lite"
        const val ID_PREMIUM_CELEBRATION = "reward_premium_celebration"

        const val STATUS_LOCKED = "LOCKED"
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_CLAIMABLE = "CLAIMABLE"
        const val STATUS_UNLOCKED = "UNLOCKED"
        const val STATUS_RESERVED = "RESERVED"
        const val STATUS_UPCOMING = "UPCOMING"
        const val STATUS_ACTIVE_TODAY = "ACTIVE_TODAY"
        const val STATUS_CLAIMED = "CLAIMED"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_EXPIRED = "EXPIRED"
    }
}

@Entity(
    tableName = "reward_claims",
    indices = [
        Index(value = ["reward_id"]),
        Index(value = ["cycle_id"])
    ]
)
data class RewardClaimEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "reward_id")
    val rewardId: String,

    @ColumnInfo(name = "amount_spent")
    val amountSpent: Double,

    @ColumnInfo(name = "claimed_at")
    val claimedAt: Long,

    @ColumnInfo(name = "benefit_start")
    val benefitStart: Long? = null,

    @ColumnInfo(name = "benefit_end")
    val benefitEnd: Long? = null,

    @ColumnInfo(name = "status")
    val status: String, // RESERVED, UPCOMING, ACTIVE, COMPLETED, READY

    @ColumnInfo(name = "cycle_id", defaultValue = "")
    val cycleId: String = "",

    @ColumnInfo(name = "cycle_number", defaultValue = "1")
    val cycleNumber: Int = 1,

    @ColumnInfo(name = "selected_reward_date", defaultValue = "")
    val selectedRewardDate: String = "",

    @ColumnInfo(name = "activated_at")
    val activatedAt: Long? = null,

    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,

    @ColumnInfo(name = "transaction_id", defaultValue = "")
    val transactionId: String = "",

    @ColumnInfo(name = "cycle_study_minutes", defaultValue = "0")
    val cycleStudyMinutes: Int = 0,

    @ColumnInfo(name = "cycle_earned_money", defaultValue = "0.0")
    val cycleEarnedMoney: Double = 0.0,

    @ColumnInfo(name = "reward_name", defaultValue = "")
    val rewardName: String = "",

    @ColumnInfo(name = "unlock_requirement_summary", defaultValue = "")
    val unlockRequirementSummary: String = ""
) {
    companion object {
        const val STATUS_READY = "READY"
        const val STATUS_RESERVED = "RESERVED"
        const val STATUS_UPCOMING = "UPCOMING"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}

/**
 * Reward Economy 4.0 reward achievement cycle.
 * Each reward claim closes the active cycle and starts a brand-new cycle with reset study/earnings counters
 * while leaving actual wallet balance, lifetime stats, and session history untouched.
 */
@Entity(
    tableName = "reward_cycles",
    indices = [
        Index(value = ["cycle_number"], unique = true),
        Index(value = ["status"])
    ]
)
data class RewardCycleEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "cycle_number")
    val cycleNumber: Int,

    @ColumnInfo(name = "start_timestamp_millis")
    val startTimestampMillis: Long,

    @ColumnInfo(name = "start_date")
    val startDate: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "end_date")
    val endDate: String? = null,

    @ColumnInfo(name = "study_minutes")
    val studyMinutes: Int = 0,

    @ColumnInfo(name = "eligible_earned_money")
    val eligibleEarnedMoney: Double = 0.0,

    @ColumnInfo(name = "status")
    val status: String, // ACTIVE, COMPLETED

    @ColumnInfo(name = "claimed_reward_id")
    val claimedRewardId: String? = null
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}

/**
 * Reward Economy 4.0 static reward catalog definition stored in SQLite.
 */
@Entity(tableName = "reward_definitions")
data class RewardDefinitionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "cost")
    val cost: Double,

    @ColumnInfo(name = "target_study_minutes")
    val targetStudyMinutes: Int,

    @ColumnInfo(name = "target_earned_money")
    val targetEarnedMoney: Double,

    @ColumnInfo(name = "benefits")
    val benefits: String
)

/**
 * Reward System 3.0 scheduled reward reservation.
 * Benefits stay dormant until [selectedDate], activate automatically on [selectedDate],
 * and expire automatically at the end of [selectedDate].
 */
@Entity(
    tableName = "reward_reservations",
    indices = [
        Index(value = ["reward_id"]),
        Index(value = ["selected_date"], unique = true)
    ]
)
data class RewardReservationEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "reward_id")
    val rewardId: String,

    @ColumnInfo(name = "selected_date")
    val selectedDate: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "amount_paid")
    val amountPaid: Double,

    @ColumnInfo(name = "status")
    val status: String, // RESERVED, UPCOMING, ACTIVE, COMPLETED

    @ColumnInfo(name = "claimed_at")
    val claimedAt: Long,

    @ColumnInfo(name = "activated_at")
    val activatedAt: Long? = null,

    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,

    @ColumnInfo(name = "activation_acknowledged", defaultValue = "0")
    val activationAcknowledged: Boolean = false
) {
    companion object {
        const val STATUS_RESERVED = "RESERVED"
        const val STATUS_UPCOMING = "UPCOMING"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}

/**
 * Individual entitlements linked to a [RewardReservationEntity], scoped strictly to [activationDate]..[expirationDate].
 */
@Entity(
    tableName = "reward_benefits",
    indices = [
        Index(value = ["reservation_id"]),
        Index(value = ["activation_date"])
    ]
)
data class RewardBenefitEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "reservation_id")
    val reservationId: String,

    @ColumnInfo(name = "benefit_type")
    val benefitType: String, // LAYS_2_PACKETS, SOCIAL_MEDIA_EXEMPTION_2H, MOVIE_3H, REDUCED_STUDY_3H

    @ColumnInfo(name = "allowed_duration_minutes")
    val allowedDurationMinutes: Int,

    @ColumnInfo(name = "daily_study_requirement_minutes")
    val dailyStudyRequirementMinutes: Int,

    @ColumnInfo(name = "activation_date")
    val activationDate: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "expiration_date")
    val expirationDate: String, // ISO YYYY-MM-DD

    @ColumnInfo(name = "used_duration_minutes")
    val usedDurationMinutes: Int = 0,

    @ColumnInfo(name = "status")
    val status: String // SCHEDULED, ACTIVE, EXPIRED
) {
    companion object {
        const val TYPE_LAYS_2_PACKETS = "LAYS_2_PACKETS"
        const val TYPE_SOCIAL_EXEMPTION_2H = "SOCIAL_MEDIA_EXEMPTION_2H"
        const val TYPE_MOVIE_3H = "MOVIE_3H"
        const val TYPE_REDUCED_STUDY_3H = "REDUCED_STUDY_3H"

        const val STATUS_SCHEDULED = "SCHEDULED"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_EXPIRED = "EXPIRED"
    }
}
