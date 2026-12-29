package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SessionEntity::class,
        WalletEntity::class,
        TransactionEntity::class,
        StudyChallengeEntity::class,
        DailyDisciplineEntity::class,
        RewardEntity::class,
        RewardClaimEntity::class,
        RewardReservationEntity::class,
        RewardBenefitEntity::class,
        RewardCycleEntity::class,
        RewardDefinitionEntity::class,
        LiveTimerSessionEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun economyDao(): EconomyDao
    abstract fun liveTimerSessionDao(): LiveTimerSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet` (
                        `id` TEXT NOT NULL,
                        `balance` REAL NOT NULL,
                        `total_earned` REAL NOT NULL,
                        `total_lost` REAL NOT NULL,
                        `total_spent` REAL NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `description` TEXT NOT NULL,
                        `reference_session_ids` TEXT NOT NULL,
                        `previous_balance` REAL NOT NULL,
                        `new_balance` REAL NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_created_at` ON `transactions` (`created_at`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_challenges` (
                        `id` TEXT NOT NULL,
                        `challenge_type` TEXT NOT NULL,
                        `target_study_minutes` INTEGER NOT NULL,
                        `target_money` REAL NOT NULL,
                        `start_date` TEXT NOT NULL,
                        `deadline` TEXT NOT NULL,
                        `completed_minutes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `reward_decay_percentage` REAL NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_discipline` (
                        `date` TEXT NOT NULL,
                        `actual_study_minutes` INTEGER NOT NULL,
                        `required_study_minutes` INTEGER NOT NULL,
                        `carried_deficit_minutes` INTEGER NOT NULL,
                        `social_media_minutes` INTEGER NOT NULL,
                        `social_media_penalty` REAL NOT NULL,
                        `daily_target_completed` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rewards` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `cost` REAL NOT NULL,
                        `unlock_condition` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `claimed_at` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_claims` (
                        `id` TEXT NOT NULL,
                        `reward_id` TEXT NOT NULL,
                        `amount_spent` REAL NOT NULL,
                        `claimed_at` INTEGER NOT NULL,
                        `benefit_start` INTEGER,
                        `benefit_end` INTEGER,
                        `status` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_claims_reward_id` ON `reward_claims` (`reward_id`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sessions` ADD COLUMN `concentration_level` TEXT NOT NULL DEFAULT 'normal'")
                db.execSQL("ALTER TABLE `sessions` ADD COLUMN `concentration_multiplier` REAL NOT NULL DEFAULT 1.0")

                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `activity_type` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `daily_usage_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `normal_penalty` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `excess_penalty` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `calculation_reference` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `social_normal_penalty` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `social_excess_penalty` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `gaming_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `gaming_normal_penalty` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `gaming_excess_penalty` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `gaming_penalty` REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `instagram_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `youtube_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `combined_social_media_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `normal_study_requirement_minutes` INTEGER NOT NULL DEFAULT 300")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `reward_study_requirement_minutes` INTEGER")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `compensation_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_discipline` ADD COLUMN `compensation_status` TEXT NOT NULL DEFAULT 'NONE'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_reservations` (
                        `id` TEXT NOT NULL,
                        `reward_id` TEXT NOT NULL,
                        `selected_date` TEXT NOT NULL,
                        `amount_paid` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `claimed_at` INTEGER NOT NULL,
                        `activated_at` INTEGER,
                        `completed_at` INTEGER,
                        `activation_acknowledged` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_reservations_reward_id` ON `reward_reservations` (`reward_id`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reward_reservations_selected_date` ON `reward_reservations` (`selected_date`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_benefits` (
                        `id` TEXT NOT NULL,
                        `reservation_id` TEXT NOT NULL,
                        `benefit_type` TEXT NOT NULL,
                        `allowed_duration_minutes` INTEGER NOT NULL,
                        `daily_study_requirement_minutes` INTEGER NOT NULL,
                        `activation_date` TEXT NOT NULL,
                        `expiration_date` TEXT NOT NULL,
                        `used_duration_minutes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_benefits_reservation_id` ON `reward_benefits` (`reservation_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_benefits_activation_date` ON `reward_benefits` (`activation_date`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `cycle_id` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `cycle_number` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `selected_reward_date` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `activated_at` INTEGER")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `completed_at` INTEGER")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `transaction_id` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `cycle_study_minutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `cycle_earned_money` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `reward_name` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `reward_claims` ADD COLUMN `unlock_requirement_summary` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_claims_cycle_id` ON `reward_claims` (`cycle_id`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_cycles` (
                        `id` TEXT NOT NULL,
                        `cycle_number` INTEGER NOT NULL,
                        `start_timestamp_millis` INTEGER NOT NULL,
                        `start_date` TEXT NOT NULL,
                        `end_date` TEXT,
                        `study_minutes` INTEGER NOT NULL,
                        `eligible_earned_money` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `claimed_reward_id` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reward_cycles_cycle_number` ON `reward_cycles` (`cycle_number`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_cycles_status` ON `reward_cycles` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_definitions` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `cost` REAL NOT NULL,
                        `target_study_minutes` INTEGER NOT NULL,
                        `target_earned_money` REAL NOT NULL,
                        `benefits` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `live_timer_sessions` (
                        `id` TEXT NOT NULL,
                        `activity_type` TEXT NOT NULL,
                        `session_start_timestamp` INTEGER NOT NULL,
                        `active_segment_start_timestamp` INTEGER,
                        `pause_timestamp` INTEGER,
                        `accumulated_active_millis` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `completion_timestamp` INTEGER,
                        `completed_session_id` TEXT,
                        `accumulated_by_day` TEXT NOT NULL DEFAULT '',
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_timer_sessions_status` ON `live_timer_sessions` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_live_timer_sessions_session_start_timestamp` ON `live_timer_sessions` (`session_start_timestamp`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `live_timer_sessions` ADD COLUMN `stop_reason` TEXT")
                db.execSQL("ALTER TABLE `live_timer_sessions` ADD COLUMN `notification_visible` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `live_timer_sessions` ADD COLUMN `next_reminder_at_millis` INTEGER")
                db.execSQL("ALTER TABLE `live_timer_sessions` ADD COLUMN `reminder_count` INTEGER NOT NULL DEFAULT 0")

                // Preserve visibility for any currently active/paused sessions upgrading from v6
                db.execSQL("UPDATE `live_timer_sessions` SET `notification_visible` = 1 WHERE `status` IN ('RUNNING', 'PAUSED')")
                db.execSQL("UPDATE `live_timer_sessions` SET `stop_reason` = 'PAUSED' WHERE `status` = 'PAUSED' AND `stop_reason` IS NULL")

                // Ensure any pre-existing duplicate completed_session_id values cannot block unique index creation
                db.execSQL(
                    """
                    UPDATE `live_timer_sessions`
                    SET `completed_session_id` = NULL
                    WHERE `completed_session_id` IS NOT NULL
                      AND `rowid` NOT IN (
                        SELECT MIN(`rowid`) FROM `live_timer_sessions`
                        WHERE `completed_session_id` IS NOT NULL
                        GROUP BY `completed_session_id`
                      )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_live_timer_sessions_completed_session_id` ON `live_timer_sessions` (`completed_session_id`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "life_progress_tracker.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
