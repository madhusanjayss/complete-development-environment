package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EconomyDao {

    // Wallet
    @Query("SELECT * FROM wallet WHERE id = :id LIMIT 1")
    fun observeWallet(id: String = WalletEntity.SINGLETON_ID): Flow<WalletEntity?>

    @Query("SELECT * FROM wallet WHERE id = :id LIMIT 1")
    suspend fun getWalletOnce(id: String = WalletEntity.SINGLETON_ID): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WalletEntity)

    @Query("DELETE FROM wallet")
    suspend fun deleteWallet()

    // Transactions (Immutable append-only audit ledger)
    @Query("SELECT * FROM transactions ORDER BY created_at DESC, rowid DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY created_at ASC, rowid ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    // Study Challenges
    @Query("SELECT * FROM study_challenges ORDER BY created_at ASC")
    fun observeChallenges(): Flow<List<StudyChallengeEntity>>

    @Query("SELECT * FROM study_challenges ORDER BY created_at ASC")
    suspend fun getChallengesOnce(): List<StudyChallengeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenge(challenge: StudyChallengeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenges(challenges: List<StudyChallengeEntity>)

    @Query("DELETE FROM study_challenges")
    suspend fun deleteAllChallenges()

    // Daily Discipline
    @Query("SELECT * FROM daily_discipline ORDER BY date ASC")
    fun observeDailyDiscipline(): Flow<List<DailyDisciplineEntity>>

    @Query("SELECT * FROM daily_discipline ORDER BY date ASC")
    suspend fun getDailyDisciplineOnce(): List<DailyDisciplineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyDisciplines(items: List<DailyDisciplineEntity>)

    @Query("DELETE FROM daily_discipline")
    suspend fun deleteAllDailyDiscipline()

    // Rewards
    @Query("SELECT * FROM rewards")
    fun observeRewards(): Flow<List<RewardEntity>>

    @Query("SELECT * FROM rewards")
    suspend fun getRewardsOnce(): List<RewardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewards(rewards: List<RewardEntity>)

    @Query("DELETE FROM rewards")
    suspend fun deleteAllRewards()

    // Reward Claims (Legacy + Milestone 2 anchor)
    @Query("SELECT * FROM reward_claims ORDER BY claimed_at DESC")
    fun observeRewardClaims(): Flow<List<RewardClaimEntity>>

    @Query("SELECT * FROM reward_claims ORDER BY claimed_at DESC")
    suspend fun getRewardClaimsOnce(): List<RewardClaimEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardClaim(claim: RewardClaimEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardClaims(claims: List<RewardClaimEntity>)

    @Update
    suspend fun updateRewardClaim(claim: RewardClaimEntity)

    @Query("DELETE FROM reward_claims")
    suspend fun deleteAllRewardClaims()

    // Reward Reservations (Reward System 3.0)
    @Query("SELECT * FROM reward_reservations ORDER BY selected_date ASC")
    fun observeRewardReservations(): Flow<List<RewardReservationEntity>>

    @Query("SELECT * FROM reward_reservations ORDER BY selected_date ASC")
    suspend fun getRewardReservationsOnce(): List<RewardReservationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardReservation(reservation: RewardReservationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardReservations(reservations: List<RewardReservationEntity>)

    @Query("UPDATE reward_reservations SET activation_acknowledged = 1 WHERE id = :reservationId")
    suspend fun markReservationAcknowledged(reservationId: String)

    @Query("DELETE FROM reward_reservations")
    suspend fun deleteAllRewardReservations()

    // Reward Benefits (Reward System 3.0)
    @Query("SELECT * FROM reward_benefits ORDER BY activation_date ASC")
    fun observeRewardBenefits(): Flow<List<RewardBenefitEntity>>

    @Query("SELECT * FROM reward_benefits ORDER BY activation_date ASC")
    suspend fun getRewardBenefitsOnce(): List<RewardBenefitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardBenefits(benefits: List<RewardBenefitEntity>)

    @Query("DELETE FROM reward_benefits")
    suspend fun deleteAllRewardBenefits()

    // Reward Cycles (Reward Economy 4.0)
    @Query("SELECT * FROM reward_cycles ORDER BY cycle_number ASC")
    fun observeRewardCycles(): Flow<List<RewardCycleEntity>>

    @Query("SELECT * FROM reward_cycles ORDER BY cycle_number ASC")
    suspend fun getRewardCyclesOnce(): List<RewardCycleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardCycle(cycle: RewardCycleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardCycles(cycles: List<RewardCycleEntity>)

    @Query("DELETE FROM reward_cycles")
    suspend fun deleteAllRewardCycles()

    // Reward Definitions (Reward Economy 4.0)
    @Query("SELECT * FROM reward_definitions")
    fun observeRewardDefinitions(): Flow<List<RewardDefinitionEntity>>

    @Query("SELECT * FROM reward_definitions")
    suspend fun getRewardDefinitionsOnce(): List<RewardDefinitionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardDefinitions(definitions: List<RewardDefinitionEntity>)

    @Query("DELETE FROM reward_definitions")
    suspend fun deleteAllRewardDefinitions()

    /**
     * Atomically executes a Reward Economy 4.0 claim:
     * 1. Appends the REWARD_CLAIM wallet ledger entry
     * 2. Persists the scheduled RewardReservationEntity
     * 3. Persists the date-scoped RewardBenefitEntity rows
     * 4. Records the permanent RewardClaimEntity in history
     * 5. Marks the completed RewardCycleEntity as COMPLETED
     * 6. Starts the brand-new active RewardCycleEntity (cycleNumber + 1)
     */
    @androidx.room.Transaction
    suspend fun executeAtomicRewardClaim(
        transaction: TransactionEntity,
        reservation: RewardReservationEntity,
        benefits: List<RewardBenefitEntity>,
        claim: RewardClaimEntity,
        closedCycle: RewardCycleEntity,
        nextCycle: RewardCycleEntity
    ) {
        insertTransaction(transaction)
        upsertRewardReservation(reservation)
        upsertRewardBenefits(benefits)
        upsertRewardClaim(claim)
        upsertRewardCycle(closedCycle)
        upsertRewardCycle(nextCycle)
    }
}
