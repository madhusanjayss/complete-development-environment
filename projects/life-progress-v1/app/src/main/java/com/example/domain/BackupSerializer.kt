package com.example.domain

import com.example.backup.BackupEncryptionManager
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
import com.example.model.ActivityConfig
import com.example.model.ActivityIconKey
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.BackupFrequency
import com.example.model.BackupTriggerType
import com.example.model.CloudBackupSettings
import com.example.model.ConcentrationLevel
import com.example.model.EconomyConfig
import com.example.model.LocalDay
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.UserProfile
import com.example.model.WeekStartDay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class ParsedBackup(
    val sessions: List<SessionEntity>,
    val settings: AppSettings?,
    val transactions: List<TransactionEntity> = emptyList(),
    val challenges: List<StudyChallengeEntity> = emptyList(),
    val rewardClaims: List<RewardClaimEntity> = emptyList(),
    val rewardReservations: List<RewardReservationEntity> = emptyList(),
    val rewardBenefits: List<RewardBenefitEntity> = emptyList(),
    val rewardCycles: List<RewardCycleEntity> = emptyList(),
    val wallet: WalletEntity? = null,
    val dailyDisciplines: List<DailyDisciplineEntity> = emptyList(),
    val rewards: List<RewardEntity> = emptyList(),
    val rewardDefinitions: List<RewardDefinitionEntity> = emptyList(),
    val userProfile: UserProfile? = null,
    val backupScheduleSettings: CloudBackupSettings? = null,
    val schemaVersion: Int = 1,
    val appId: String = BackupSerializer.APP_IDENTIFIER,
    val appVersion: String = "1.0",
    val backupId: String = "",
    val backupType: BackupTriggerType = BackupTriggerType.MANUAL,
    val createdAtMillis: Long = 0L,
    val deviceName: String? = null,
    val integrityVerified: Boolean = true
) {
    val totalRecordCount: Int
        get() = sessions.size +
            transactions.size +
            challenges.size +
            rewardClaims.size +
            rewardReservations.size +
            rewardBenefits.size +
            rewardCycles.size +
            dailyDisciplines.size +
            rewards.size +
            rewardDefinitions.size +
            (if (wallet != null) 1 else 0)
}

/**
 * Serializer/deserializer for CSV export and JSON Schema v6 full cloud/local backup & restore.
 *
 * Covers ALL 11 Room tables (`sessions`, `wallet`, `transactions`, `study_challenges`,
 * `daily_discipline`, `rewards`, `reward_claims`, `reward_cycles`, `reward_reservations`,
 * `reward_benefits`, `reward_definitions`), `user_profile`, `settings`, `backup_schedule_settings`,
 * `device_metadata`, and SHA-256 payload integrity metadata.
 *
 * Fully backward-compatible with v1–v5 JSON snapshots and CSV exports via automatic migration.
 */
object BackupSerializer {

    const val CURRENT_SCHEMA_VERSION = 6
    const val APP_IDENTIFIER = "com.aistudio.lifeprogress"
    const val APP_NAME = "Life Progress"

    private fun isoFormatter(): SimpleDateFormat {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
    }

    fun exportToJson(
        sessions: List<SessionEntity>,
        settings: AppSettings,
        transactions: List<TransactionEntity> = emptyList(),
        challenges: List<StudyChallengeEntity> = emptyList(),
        rewardClaims: List<RewardClaimEntity> = emptyList(),
        rewardReservations: List<RewardReservationEntity> = emptyList(),
        rewardBenefits: List<RewardBenefitEntity> = emptyList(),
        rewardCycles: List<RewardCycleEntity> = emptyList(),
        wallet: WalletEntity? = null,
        dailyDisciplines: List<DailyDisciplineEntity> = emptyList(),
        rewards: List<RewardEntity> = emptyList(),
        rewardDefinitions: List<RewardDefinitionEntity> = emptyList(),
        userProfile: UserProfile? = null,
        backupScheduleSettings: CloudBackupSettings? = null,
        appVersion: String = "1.0",
        backupType: BackupTriggerType = BackupTriggerType.MANUAL,
        backupId: String = UUID.randomUUID().toString(),
        deviceName: String = "Android Device",
        createdAtMillis: Long = System.currentTimeMillis()
    ): String {
        val dataObj = JSONObject()

        // Settings
        val settingsObj = JSONObject().apply {
            put("theme", settings.theme.storageKey)
            put("time_format", settings.timeFormat.storageKey)
            put("week_start_day", settings.weekStartDay.storageKey)
            val activitiesObj = JSONObject()
            ActivityType.entries.forEach { type ->
                val cfg = settings.configFor(type)
                activitiesObj.put(
                    type.storageKey,
                    JSONObject().apply {
                        put("name", cfg.displayName)
                        put("icon", cfg.iconKey.key)
                    }
                )
            }
            put("activities", activitiesObj)
            put(
                "economy_config",
                JSONObject().apply {
                    put("daily_min_study_minutes", settings.economyConfig.dailyMinStudyMinutes)
                    put("overdue_decay_percent", settings.economyConfig.overdueDecayPercentPerDay)
                    put("normal_social_penalty", settings.economyConfig.normalSocialPenaltyPer10Min)
                    put("allow_negative_balance", settings.economyConfig.allowNegativeBalance)
                    if (!settings.economyConfig.challenge1StartDateIso.isNullOrBlank()) {
                        put("challenge_1_start_date", settings.economyConfig.challenge1StartDateIso)
                    }
                }
            )
        }
        dataObj.put("settings", settingsObj)

        // User Profile (generic)
        if (userProfile != null) {
            dataObj.put(
                "user_profile",
                JSONObject().apply {
                    put("name", userProfile.name)
                    put("primary_aim", userProfile.primaryAim)
                    put("onboarding_completed", userProfile.onboardingCompleted)
                }
            )
        }

        // Cloud Backup Schedule preferences (non-secret; never includes tokens or passphrases)
        if (backupScheduleSettings != null) {
            dataObj.put(
                "backup_schedule_settings",
                JSONObject().apply {
                    put("auto_backup_enabled", backupScheduleSettings.autoBackupEnabled)
                    put("frequency", backupScheduleSettings.frequency.storageKey)
                    put("scheduled_hour", backupScheduleSettings.scheduledHour)
                    put("scheduled_minute", backupScheduleSettings.scheduledMinute)
                    put("weekly_day_of_week", backupScheduleSettings.weeklyDayOfWeek)
                    put("monthly_day_of_month", backupScheduleSettings.monthlyDayOfMonth)
                    put("wifi_only", backupScheduleSettings.wifiOnly)
                    put("retain_daily_count", backupScheduleSettings.retainDailyCount)
                    put("retain_weekly_count", backupScheduleSettings.retainWeeklyCount)
                    put("retain_monthly_count", backupScheduleSettings.retainMonthlyCount)
                }
            )
        }

        // Table 1: sessions
        val sessionsArr = JSONArray()
        sessions.sortedBy { it.startDateTime }.forEach { s ->
            sessionsArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("activity_type", s.activityType)
                    put("start_datetime", s.startDateTime)
                    put("end_datetime", s.endDateTime)
                    put("duration_minutes", s.durationMinutes)
                    put("concentration_level", s.concentrationLevel)
                    put("concentration_multiplier", s.concentrationMultiplier)
                    if (s.activeSegments.isNotBlank()) {
                        put("active_segments", s.activeSegments)
                    }
                    put("created_at", s.createdAt)
                    put("updated_at", s.updatedAt)
                }
            )
        }
        dataObj.put("sessions", sessionsArr)

        // Table 2: wallet
        if (wallet != null) {
            dataObj.put(
                "wallet",
                JSONObject().apply {
                    put("id", wallet.id)
                    put("balance", wallet.balance)
                    put("total_earned", wallet.totalEarned)
                    put("total_lost", wallet.totalLost)
                    put("total_spent", wallet.totalSpent)
                    put("updated_at", wallet.updatedAt)
                }
            )
        }

        // Table 3: transactions
        val txArr = JSONArray()
        transactions.sortedBy { it.createdAt }.forEach { tx ->
            txArr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type)
                    put("amount", tx.amount)
                    put("description", tx.description)
                    put("reference_session_ids", tx.referenceSessionIds)
                    put("previous_balance", tx.previousBalance)
                    put("new_balance", tx.newBalance)
                    put("created_at", tx.createdAt)
                    put("activity_type", tx.activityType)
                    put("daily_usage_minutes", tx.dailyUsageMinutes)
                    put("normal_penalty", tx.normalPenalty)
                    put("excess_penalty", tx.excessPenalty)
                    put("calculation_reference", tx.calculationReference)
                }
            )
        }
        dataObj.put("transactions", txArr)

        // Table 4: study_challenges
        val challengesArr = JSONArray()
        challenges.forEach { c ->
            challengesArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("challenge_type", c.challengeType)
                    put("target_study_minutes", c.targetStudyMinutes)
                    put("target_money", c.targetMoney)
                    put("start_date", c.startDate)
                    put("deadline", c.deadline)
                    put("completed_minutes", c.completedMinutes)
                    put("status", c.status)
                    put("reward_decay_percentage", c.rewardDecayPercentage)
                    put("created_at", c.createdAt)
                }
            )
        }
        dataObj.put("study_challenges", challengesArr)

        // Table 5: daily_discipline
        val dailyArr = JSONArray()
        dailyDisciplines.sortedBy { it.date }.forEach { d ->
            dailyArr.put(
                JSONObject().apply {
                    put("date", d.date)
                    put("actual_study_minutes", d.actualStudyMinutes)
                    put("required_study_minutes", d.requiredStudyMinutes)
                    put("carried_deficit_minutes", d.carriedDeficitMinutes)
                    put("social_media_minutes", d.socialMediaMinutes)
                    put("social_media_penalty", d.socialMediaPenalty)
                    put("daily_target_completed", d.dailyTargetCompleted)
                    put("social_normal_penalty", d.socialNormalPenalty)
                    put("social_excess_penalty", d.socialExcessPenalty)
                    put("gaming_minutes", d.gamingMinutes)
                    put("gaming_normal_penalty", d.gamingNormalPenalty)
                    put("gaming_excess_penalty", d.gamingExcessPenalty)
                    put("gaming_penalty", d.gamingPenalty)
                    put("instagram_minutes", d.instagramMinutes)
                    put("youtube_minutes", d.youtubeMinutes)
                    put("combined_social_media_minutes", d.combinedSocialMediaMinutes)
                    put("normal_study_requirement_minutes", d.normalStudyRequirementMinutes)
                    if (d.rewardStudyRequirementMinutes != null) {
                        put("reward_study_requirement_minutes", d.rewardStudyRequirementMinutes)
                    }
                    put("compensation_minutes", d.compensationMinutes)
                    put("compensation_status", d.compensationStatus)
                }
            )
        }
        dataObj.put("daily_discipline", dailyArr)

        // Table 6: rewards
        val rewardsArr = JSONArray()
        rewards.forEach { r ->
            rewardsArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("cost", r.cost)
                    put("unlock_condition", r.unlockCondition)
                    put("status", r.status)
                    if (r.claimedAt != null) put("claimed_at", r.claimedAt)
                }
            )
        }
        dataObj.put("rewards", rewardsArr)

        // Table 7: reward_claims
        val claimsArr = JSONArray()
        rewardClaims.forEach { cl ->
            claimsArr.put(
                JSONObject().apply {
                    put("id", cl.id)
                    put("reward_id", cl.rewardId)
                    put("amount_spent", cl.amountSpent)
                    put("claimed_at", cl.claimedAt)
                    if (cl.benefitStart != null) put("benefit_start", cl.benefitStart)
                    if (cl.benefitEnd != null) put("benefit_end", cl.benefitEnd)
                    put("status", cl.status)
                    put("cycle_id", cl.cycleId)
                    put("cycle_number", cl.cycleNumber)
                    put("selected_reward_date", cl.selectedRewardDate)
                    if (cl.activatedAt != null) put("activated_at", cl.activatedAt)
                    if (cl.completedAt != null) put("completed_at", cl.completedAt)
                    put("transaction_id", cl.transactionId)
                    put("cycle_study_minutes", cl.cycleStudyMinutes)
                    put("cycle_earned_money", cl.cycleEarnedMoney)
                    put("reward_name", cl.rewardName)
                    put("unlock_requirement_summary", cl.unlockRequirementSummary)
                }
            )
        }
        dataObj.put("reward_claims", claimsArr)

        // Table 8: reward_cycles
        val cyclesArr = JSONArray()
        rewardCycles.forEach { cy ->
            cyclesArr.put(
                JSONObject().apply {
                    put("id", cy.id)
                    put("cycle_number", cy.cycleNumber)
                    put("start_timestamp_millis", cy.startTimestampMillis)
                    put("start_date", cy.startDate)
                    if (cy.endDate != null) put("end_date", cy.endDate)
                    put("study_minutes", cy.studyMinutes)
                    put("eligible_earned_money", cy.eligibleEarnedMoney)
                    put("status", cy.status)
                    if (cy.claimedRewardId != null) put("claimed_reward_id", cy.claimedRewardId)
                }
            )
        }
        dataObj.put("reward_cycles", cyclesArr)

        // Table 9: reward_reservations
        val reservationsArr = JSONArray()
        rewardReservations.forEach { r ->
            reservationsArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("reward_id", r.rewardId)
                    put("selected_date", r.selectedDate)
                    put("amount_paid", r.amountPaid)
                    put("status", r.status)
                    put("claimed_at", r.claimedAt)
                    if (r.activatedAt != null) put("activated_at", r.activatedAt)
                    if (r.completedAt != null) put("completed_at", r.completedAt)
                    put("activation_acknowledged", r.activationAcknowledged)
                }
            )
        }
        dataObj.put("reward_reservations", reservationsArr)

        // Table 10: reward_benefits
        val benefitsArr = JSONArray()
        rewardBenefits.forEach { b ->
            benefitsArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("reservation_id", b.reservationId)
                    put("benefit_type", b.benefitType)
                    put("allowed_duration_minutes", b.allowedDurationMinutes)
                    put("daily_study_requirement_minutes", b.dailyStudyRequirementMinutes)
                    put("activation_date", b.activationDate)
                    put("expiration_date", b.expirationDate)
                    put("used_duration_minutes", b.usedDurationMinutes)
                    put("status", b.status)
                }
            )
        }
        dataObj.put("reward_benefits", benefitsArr)

        // Table 11: reward_definitions
        val definitionsArr = JSONArray()
        rewardDefinitions.forEach { def ->
            definitionsArr.put(
                JSONObject().apply {
                    put("id", def.id)
                    put("name", def.name)
                    put("cost", def.cost)
                    put("target_study_minutes", def.targetStudyMinutes)
                    put("target_earned_money", def.targetEarnedMoney)
                    put("benefits", def.benefits)
                }
            )
        }
        dataObj.put("reward_definitions", definitionsArr)

        // Deterministic canonical integrity digest over the serialized data block
        val canonicalDataHash = BackupEncryptionManager.computeSha256Hex(buildCanonicalIntegrityString(dataObj))
        val totalRecords = sessions.size +
            transactions.size +
            challenges.size +
            dailyDisciplines.size +
            rewards.size +
            rewardClaims.size +
            rewardCycles.size +
            rewardReservations.size +
            rewardBenefits.size +
            rewardDefinitions.size +
            (if (wallet != null) 1 else 0)

        val root = JSONObject().apply {
            put("app_id", APP_IDENTIFIER)
            put("app_name", APP_NAME)
            put("app_version", appVersion)
            put("schema_version", CURRENT_SCHEMA_VERSION)
            put("backup_id", backupId)
            put("backup_type", backupType.storageKey)
            put("created_at", createdAtMillis)
            put("exported_at", createdAtMillis)
            put(
                "device_metadata",
                JSONObject().apply {
                    put("device_name", deviceName)
                    put("platform", "android")
                }
            )
            put(
                "integrity",
                JSONObject().apply {
                    put("algorithm", "SHA-256")
                    put("payload_sha256", canonicalDataHash)
                    put("session_count", sessions.size)
                    put("transaction_count", transactions.size)
                    put("total_record_count", totalRecords)
                }
            )
            // Keep top-level keys identical to v5 so legacy parsers/tools continue to work smoothly
            val keys = dataObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, dataObj.get(key))
            }
        }

        return root.toString(2)
    }

    fun exportToCsv(sessions: List<SessionEntity>, settings: AppSettings): String {
        val fmt = isoFormatter()
        val sb = StringBuilder()
        sb.appendLine("id,activity_type,activity_label,date,start_datetime_ms,end_datetime_ms,start_iso,end_iso,duration_minutes,concentration_level,concentration_multiplier,created_at,updated_at,active_segments")
        sessions.sortedBy { it.startDateTime }.forEach { s ->
            val act = s.activityEnum()
            val label = escapeCsv(settings.configFor(act).displayName)
            val dayIso = LocalDay.fromEpochMillis(s.startDateTime).isoString
            val startIso = fmt.format(Date(s.startDateTime))
            val endIso = fmt.format(Date(s.endDateTime))
            sb.appendLine(
                "${escapeCsv(s.id)},${s.activityType},$label,$dayIso,${s.startDateTime},${s.endDateTime},$startIso,$endIso,${s.durationMinutes},${s.concentrationLevel},${s.concentrationMultiplier},${s.createdAt},${s.updatedAt},${escapeCsv(s.activeSegments)}"
            )
        }
        return sb.toString()
    }

    fun parseBackup(rawContent: String): Result<ParsedBackup> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected backup file is empty."))
        }
        if (BackupEncryptionManager.isEncryptedEnvelope(trimmed)) {
            return Result.failure(
                IllegalStateException("This backup is encrypted. Please unlock it with your recovery passphrase first.")
            )
        }
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            parseJson(trimmed)
        } else {
            parseCsv(trimmed)
        }
    }

    private fun parseJson(json: String): Result<ParsedBackup> = runCatching {
        val sessions = mutableListOf<SessionEntity>()
        val transactions = mutableListOf<TransactionEntity>()
        val challenges = mutableListOf<StudyChallengeEntity>()
        val dailyDisciplines = mutableListOf<DailyDisciplineEntity>()
        val rewards = mutableListOf<RewardEntity>()
        val claims = mutableListOf<RewardClaimEntity>()
        val cycles = mutableListOf<RewardCycleEntity>()
        val reservations = mutableListOf<RewardReservationEntity>()
        val benefits = mutableListOf<RewardBenefitEntity>()
        val definitions = mutableListOf<RewardDefinitionEntity>()
        var parsedWallet: WalletEntity? = null
        var parsedSettings: AppSettings? = null
        var parsedProfile: UserProfile? = null
        var parsedSchedule: CloudBackupSettings? = null
        var schemaVersion = 1
        var appId = APP_IDENTIFIER
        var appVersion = "1.0"
        var backupId = ""
        var backupType = BackupTriggerType.MANUAL
        var createdAtMillis = 0L
        var deviceName: String? = null
        var integrityVerified = true

        val sessionsArray: JSONArray = if (json.startsWith("[")) {
            JSONArray(json)
        } else {
            val root = JSONObject(json)

            // Validate app_id if present (ignore unrelated JSON files)
            if (root.has("app_id") && !root.isNull("app_id")) {
                appId = root.optString("app_id", "")
                if (appId.isNotBlank() && appId != APP_IDENTIFIER && !appId.startsWith("com.aistudio.lifeprogress")) {
                    throw IllegalArgumentException("Unrecognized backup application identifier: $appId")
                }
            }

            schemaVersion = root.optInt("schema_version", 1)
            if (schemaVersion > CURRENT_SCHEMA_VERSION) {
                throw IllegalArgumentException(
                    "Backup schema v$schemaVersion is newer than supported v$CURRENT_SCHEMA_VERSION. Please update the app."
                )
            }
            if (schemaVersion < 1) {
                throw IllegalArgumentException("Invalid backup schema version: $schemaVersion")
            }

            appVersion = root.optString("app_version", "1.0")
            backupId = root.optString("backup_id", "")
            backupType = BackupTriggerType.fromKey(root.optString("backup_type", "MANUAL"))
            createdAtMillis = root.optLong("created_at", root.optLong("exported_at", 0L))
            deviceName = root.optJSONObject("device_metadata")?.optString("device_name")?.takeIf { it.isNotBlank() }

            // Verify SHA-256 integrity checksum if present (Schema v6+)
            val integrityObj = root.optJSONObject("integrity")
            if (integrityObj != null) {
                val expectedSha = integrityObj.optString("payload_sha256", "")
                if (expectedSha.isNotBlank()) {
                    val actualSha = BackupEncryptionManager.computeSha256Hex(buildCanonicalIntegrityString(root))
                    if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                        integrityVerified = false
                        throw SecurityException("Backup integrity verification failed: checksum mismatch. File may be corrupted.")
                    }
                }
            }

            // Ensure this JSON actually looks like a Life Progress backup (not random JSON)
            val hasRecognizedStructure = root.has("sessions") ||
                root.has("settings") ||
                root.has("schema_version") ||
                root.has("transactions")
            if (!hasRecognizedStructure) {
                throw IllegalArgumentException("File does not contain valid Life Progress backup data.")
            }

            if (root.has("settings") && !root.isNull("settings")) {
                val sObj = root.getJSONObject("settings")
                val activitiesObj = sObj.optJSONObject("activities")
                val configs = ActivityType.entries.associateWith { type ->
                    val aObj = activitiesObj?.optJSONObject(type.storageKey)
                    ActivityConfig(
                        type = type,
                        customName = aObj?.optString("name", type.defaultDisplayName)
                            ?.ifBlank { type.defaultDisplayName } ?: type.defaultDisplayName,
                        iconKey = ActivityIconKey.fromKey(aObj?.optString("icon"), type.defaultIconKey)
                    )
                }
                val ecoObj = sObj.optJSONObject("economy_config")
                val ecoConfig = if (ecoObj != null) {
                    EconomyConfig(
                        dailyMinStudyMinutes = ecoObj.optInt("daily_min_study_minutes", 300),
                        overdueDecayPercentPerDay = ecoObj.optDouble("overdue_decay_percent", 5.0),
                        normalSocialPenaltyPer10Min = ecoObj.optDouble("normal_social_penalty", 0.05),
                        allowNegativeBalance = ecoObj.optBoolean("allow_negative_balance", true),
                        challenge1StartDateIso = ecoObj.optString("challenge_1_start_date").takeIf { it.isNotBlank() }
                    )
                } else {
                    EconomyConfig()
                }
                parsedSettings = AppSettings(
                    theme = ThemePreference.fromKey(sObj.optString("theme")),
                    timeFormat = TimeFormatPreference.fromKey(sObj.optString("time_format")),
                    weekStartDay = WeekStartDay.fromKey(sObj.optString("week_start_day")),
                    activityConfigs = configs,
                    economyConfig = ecoConfig
                )
            }

            root.optJSONObject("user_profile")?.let { pObj ->
                parsedProfile = UserProfile(
                    name = pObj.optString("name", "").trim().take(UserProfile.MAX_NAME_LENGTH),
                    primaryAim = pObj.optString("primary_aim", "").trim().take(UserProfile.MAX_AIM_LENGTH),
                    onboardingCompleted = pObj.optBoolean("onboarding_completed", false)
                )
            }

            root.optJSONObject("backup_schedule_settings")?.let { bObj ->
                parsedSchedule = CloudBackupSettings(
                    autoBackupEnabled = bObj.optBoolean("auto_backup_enabled", false),
                    frequency = BackupFrequency.fromKey(bObj.optString("frequency", "daily")),
                    scheduledHour = bObj.optInt("scheduled_hour", 22).coerceIn(0, 23),
                    scheduledMinute = bObj.optInt("scheduled_minute", 0).coerceIn(0, 59),
                    weeklyDayOfWeek = bObj.optInt("weekly_day_of_week", 7).coerceIn(1, 7),
                    monthlyDayOfMonth = bObj.optInt("monthly_day_of_month", 1).coerceIn(1, 31),
                    wifiOnly = bObj.optBoolean("wifi_only", false),
                    retainDailyCount = bObj.optInt("retain_daily_count", 7).coerceIn(1, 30),
                    retainWeeklyCount = bObj.optInt("retain_weekly_count", 4).coerceIn(1, 12),
                    retainMonthlyCount = bObj.optInt("retain_monthly_count", 6).coerceIn(1, 24)
                )
            }

            root.optJSONObject("wallet")?.let { wObj ->
                parsedWallet = WalletEntity(
                    id = wObj.optString("id", WalletEntity.SINGLETON_ID).ifBlank { WalletEntity.SINGLETON_ID },
                    balance = wObj.optDouble("balance", 0.0),
                    totalEarned = wObj.optDouble("total_earned", 0.0),
                    totalLost = wObj.optDouble("total_lost", 0.0),
                    totalSpent = wObj.optDouble("total_spent", 0.0),
                    updatedAt = wObj.optLong("updated_at", System.currentTimeMillis())
                )
            }

            val txArr = root.optJSONArray("transactions")
            if (txArr != null) {
                for (i in 0 until txArr.length()) {
                    val o = txArr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    transactions += TransactionEntity(
                        id = id,
                        type = o.optString("type", "CORRECTION"),
                        amount = o.optDouble("amount", 0.0),
                        description = o.optString("description", ""),
                        referenceSessionIds = o.optString("reference_session_ids", ""),
                        previousBalance = o.optDouble("previous_balance", 0.0),
                        newBalance = o.optDouble("new_balance", 0.0),
                        createdAt = o.optLong("created_at", System.currentTimeMillis()),
                        activityType = o.optString("activity_type", ""),
                        dailyUsageMinutes = o.optInt("daily_usage_minutes", 0),
                        normalPenalty = o.optDouble("normal_penalty", 0.0),
                        excessPenalty = o.optDouble("excess_penalty", 0.0),
                        calculationReference = o.optString("calculation_reference", "")
                    )
                }
            }

            val cArr = root.optJSONArray("study_challenges")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val o = cArr.getJSONObject(i)
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    challenges += StudyChallengeEntity(
                        id = id,
                        challengeType = o.optString("challenge_type"),
                        targetStudyMinutes = o.optInt("target_study_minutes", 6000),
                        targetMoney = o.optDouble("target_money", 20.0),
                        startDate = o.optString("start_date"),
                        deadline = o.optString("deadline"),
                        completedMinutes = o.optInt("completed_minutes", 0),
                        status = o.optString("status", StudyChallengeEntity.STATUS_ACTIVE),
                        rewardDecayPercentage = o.optDouble("reward_decay_percentage", 5.0),
                        createdAt = o.optLong("created_at", System.currentTimeMillis())
                    )
                }
            }

            val dArr = root.optJSONArray("daily_discipline")
            if (dArr != null) {
                for (i in 0 until dArr.length()) {
                    val o = dArr.getJSONObject(i)
                    val date = o.optString("date")
                    if (date.isBlank()) continue
                    dailyDisciplines += DailyDisciplineEntity(
                        date = date,
                        actualStudyMinutes = o.optInt("actual_study_minutes", 0),
                        requiredStudyMinutes = o.optInt("required_study_minutes", 300),
                        carriedDeficitMinutes = o.optInt("carried_deficit_minutes", 0),
                        socialMediaMinutes = o.optInt("social_media_minutes", 0),
                        socialMediaPenalty = o.optDouble("social_media_penalty", 0.0),
                        dailyTargetCompleted = o.optBoolean("daily_target_completed", false),
                        socialNormalPenalty = o.optDouble("social_normal_penalty", 0.0),
                        socialExcessPenalty = o.optDouble("social_excess_penalty", 0.0),
                        gamingMinutes = o.optInt("gaming_minutes", 0),
                        gamingNormalPenalty = o.optDouble("gaming_normal_penalty", 0.0),
                        gamingExcessPenalty = o.optDouble("gaming_excess_penalty", 0.0),
                        gamingPenalty = o.optDouble("gaming_penalty", 0.0),
                        instagramMinutes = o.optInt("instagram_minutes", 0),
                        youtubeMinutes = o.optInt("youtube_minutes", 0),
                        combinedSocialMediaMinutes = o.optInt("combined_social_media_minutes", 0),
                        normalStudyRequirementMinutes = o.optInt("normal_study_requirement_minutes", 300),
                        rewardStudyRequirementMinutes = if (o.has("reward_study_requirement_minutes") && !o.isNull("reward_study_requirement_minutes")) {
                            o.optInt("reward_study_requirement_minutes")
                        } else null,
                        compensationMinutes = o.optInt("compensation_minutes", 0),
                        compensationStatus = o.optString("compensation_status", "NONE")
                    )
                }
            }

            val rArr = root.optJSONArray("rewards")
            if (rArr != null) {
                for (i in 0 until rArr.length()) {
                    val o = rArr.getJSONObject(i)
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    rewards += RewardEntity(
                        id = id,
                        name = o.optString("name", ""),
                        cost = o.optDouble("cost", 0.0),
                        unlockCondition = o.optString("unlock_condition", ""),
                        status = o.optString("status", RewardEntity.STATUS_LOCKED),
                        claimedAt = if (o.has("claimed_at") && !o.isNull("claimed_at")) o.optLong("claimed_at") else null
                    )
                }
            }

            val clArr = root.optJSONArray("reward_claims")
            if (clArr != null) {
                for (i in 0 until clArr.length()) {
                    val o = clArr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val rewardId = o.optString("reward_id")
                    if (rewardId.isBlank()) continue
                    claims += RewardClaimEntity(
                        id = id,
                        rewardId = rewardId,
                        amountSpent = o.optDouble("amount_spent", 0.0),
                        claimedAt = o.optLong("claimed_at", System.currentTimeMillis()),
                        benefitStart = if (o.has("benefit_start") && !o.isNull("benefit_start")) o.optLong("benefit_start") else null,
                        benefitEnd = if (o.has("benefit_end") && !o.isNull("benefit_end")) o.optLong("benefit_end") else null,
                        status = o.optString("status", RewardClaimEntity.STATUS_READY),
                        cycleId = o.optString("cycle_id", ""),
                        cycleNumber = o.optInt("cycle_number", 1),
                        selectedRewardDate = o.optString("selected_reward_date", ""),
                        activatedAt = if (o.has("activated_at") && !o.isNull("activated_at")) o.optLong("activated_at") else null,
                        completedAt = if (o.has("completed_at") && !o.isNull("completed_at")) o.optLong("completed_at") else null,
                        transactionId = o.optString("transaction_id", ""),
                        cycleStudyMinutes = o.optInt("cycle_study_minutes", 0),
                        cycleEarnedMoney = o.optDouble("cycle_earned_money", 0.0),
                        rewardName = o.optString("reward_name", ""),
                        unlockRequirementSummary = o.optString("unlock_requirement_summary", "")
                    )
                }
            }

            val cyArr = root.optJSONArray("reward_cycles")
            if (cyArr != null) {
                for (i in 0 until cyArr.length()) {
                    val o = cyArr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val num = o.optInt("cycle_number", i + 1)
                    val startDate = o.optString("start_date").ifBlank { LocalDay.today().isoString }
                    cycles += RewardCycleEntity(
                        id = id,
                        cycleNumber = num,
                        startTimestampMillis = o.optLong("start_timestamp_millis", 0L),
                        startDate = startDate,
                        endDate = if (o.has("end_date") && !o.isNull("end_date")) o.optString("end_date") else null,
                        studyMinutes = o.optInt("study_minutes", 0),
                        eligibleEarnedMoney = o.optDouble("eligible_earned_money", 0.0),
                        status = o.optString("status", RewardCycleEntity.STATUS_ACTIVE),
                        claimedRewardId = if (o.has("claimed_reward_id") && !o.isNull("claimed_reward_id")) o.optString("claimed_reward_id") else null
                    )
                }
            }

            val resArr = root.optJSONArray("reward_reservations")
            if (resArr != null) {
                for (i in 0 until resArr.length()) {
                    val o = resArr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val rewardId = o.optString("reward_id")
                    val selDate = o.optString("selected_date")
                    if (rewardId.isBlank() || selDate.isBlank()) continue
                    reservations += RewardReservationEntity(
                        id = id,
                        rewardId = rewardId,
                        selectedDate = selDate,
                        amountPaid = o.optDouble("amount_paid", 0.0),
                        status = o.optString("status", RewardReservationEntity.STATUS_RESERVED),
                        claimedAt = o.optLong("claimed_at", System.currentTimeMillis()),
                        activatedAt = if (o.has("activated_at") && !o.isNull("activated_at")) o.optLong("activated_at") else null,
                        completedAt = if (o.has("completed_at") && !o.isNull("completed_at")) o.optLong("completed_at") else null,
                        activationAcknowledged = o.optBoolean("activation_acknowledged", false)
                    )
                }
            }

            val benArr = root.optJSONArray("reward_benefits")
            if (benArr != null) {
                for (i in 0 until benArr.length()) {
                    val o = benArr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val resId = o.optString("reservation_id")
                    if (resId.isBlank()) continue
                    benefits += RewardBenefitEntity(
                        id = id,
                        reservationId = resId,
                        benefitType = o.optString("benefit_type"),
                        allowedDurationMinutes = o.optInt("allowed_duration_minutes", 0),
                        dailyStudyRequirementMinutes = o.optInt("daily_study_requirement_minutes", 180),
                        activationDate = o.optString("activation_date"),
                        expirationDate = o.optString("expiration_date"),
                        usedDurationMinutes = o.optInt("used_duration_minutes", 0),
                        status = o.optString("status", RewardBenefitEntity.STATUS_SCHEDULED)
                    )
                }
            }

            val defArr = root.optJSONArray("reward_definitions")
            if (defArr != null) {
                for (i in 0 until defArr.length()) {
                    val o = defArr.getJSONObject(i)
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    definitions += RewardDefinitionEntity(
                        id = id,
                        name = o.optString("name", ""),
                        cost = o.optDouble("cost", 0.0),
                        targetStudyMinutes = o.optInt("target_study_minutes", 0),
                        targetEarnedMoney = o.optDouble("target_earned_money", 0.0),
                        benefits = o.optString("benefits", "")
                    )
                }
            }

            root.optJSONArray("sessions") ?: JSONArray()
        }

        val now = System.currentTimeMillis()
        for (i in 0 until sessionsArray.length()) {
            val obj = sessionsArray.getJSONObject(i)
            val activity = ActivityType.fromKey(obj.optString("activity_type")) ?: continue
            val start = obj.optLong("start_datetime", -1L)
            val end = obj.optLong("end_datetime", -1L)
            if (start <= 0L || end <= start) continue
            val activeSegmentsRaw = obj.optString("active_segments", "").trim()
            val decodedSegs = com.example.model.SessionTimerUtils.decodeSegments(activeSegmentsRaw)
            val duration = if (decodedSegs.isNotEmpty()) {
                val activeMs = com.example.model.SessionTimerUtils.mergedActiveDurationMillis(
                    decodedSegs.map { it.startMillis to it.endMillis }
                )
                if (activeMs < 60_000L) 1 else ((activeMs + 30_000L) / 60_000L).toInt()
            } else {
                TimeCalculationEngine.calculateDurationMinutes(start, end)
            }
            if (duration <= 0 || duration > TimeCalculationEngine.MINUTES_PER_DAY) continue
            val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
            val createdAt = obj.optLong("created_at", now)
            val updatedAt = obj.optLong("updated_at", now)
            val conc = ConcentrationLevel.fromKey(obj.optString("concentration_level", "normal"))
            val normalizedSegments = if (decodedSegs.isNotEmpty()) {
                com.example.model.SessionTimerUtils.encodeSegments(decodedSegs)
            } else {
                ""
            }
            sessions += SessionEntity(
                id = id,
                activityType = activity.storageKey,
                startDateTime = start,
                endDateTime = end,
                durationMinutes = duration,
                createdAt = createdAt,
                updatedAt = updatedAt,
                concentrationLevel = conc.storageKey,
                concentrationMultiplier = conc.multiplier,
                activeSegments = normalizedSegments
            )
        }
        ParsedBackup(
            sessions = sessions,
            settings = parsedSettings,
            transactions = transactions,
            challenges = challenges,
            rewardClaims = claims,
            rewardReservations = reservations,
            rewardBenefits = benefits,
            rewardCycles = cycles,
            wallet = parsedWallet,
            dailyDisciplines = dailyDisciplines,
            rewards = rewards,
            rewardDefinitions = definitions,
            userProfile = parsedProfile,
            backupScheduleSettings = parsedSchedule,
            schemaVersion = schemaVersion,
            appId = appId,
            appVersion = appVersion,
            backupId = backupId,
            backupType = backupType,
            createdAtMillis = createdAtMillis,
            deviceName = deviceName,
            integrityVerified = integrityVerified
        )
    }

    /**
     * Builds a deterministic canonical string across the data sections for SHA-256 verification.
     * Independent of pretty-printing whitespace or key ordering in `org.json`.
     */
    private fun buildCanonicalIntegrityString(container: JSONObject): String {
        val dataKeys = listOf(
            "settings",
            "user_profile",
            "backup_schedule_settings",
            "sessions",
            "wallet",
            "transactions",
            "study_challenges",
            "daily_discipline",
            "rewards",
            "reward_claims",
            "reward_cycles",
            "reward_reservations",
            "reward_benefits",
            "reward_definitions"
        )
        val sb = StringBuilder()
        for (key in dataKeys) {
            if (container.has(key) && !container.isNull(key)) {
                sb.append(key).append('=')
                appendCanonicalValue(sb, container.get(key))
                sb.append(';')
            }
        }
        return sb.toString()
    }

    private fun appendCanonicalValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null, JSONObject.NULL -> sb.append("null")
            is JSONObject -> {
                sb.append('{')
                val sortedKeys = mutableListOf<String>()
                val it = value.keys()
                while (it.hasNext()) sortedKeys += it.next()
                sortedKeys.sort()
                for (i in sortedKeys.indices) {
                    if (i > 0) sb.append(',')
                    val k = sortedKeys[i]
                    sb.append(k).append(':')
                    appendCanonicalValue(sb, value.get(k))
                }
                sb.append('}')
            }
            is JSONArray -> {
                sb.append('[')
                for (i in 0 until value.length()) {
                    if (i > 0) sb.append(',')
                    appendCanonicalValue(sb, value.get(i))
                }
                sb.append(']')
            }
            is Number -> {
                val d = value.toDouble()
                if (d == d.toLong().toDouble()) {
                    sb.append(d.toLong())
                } else {
                    sb.append(d)
                }
            }
            else -> sb.append(value.toString())
        }
    }

    private fun parseCsv(csv: String): Result<ParsedBackup> = runCatching {
        val lines = csv.lines().filter { it.isNotBlank() }
        if (lines.size < 2) {
            throw IllegalArgumentException("CSV file does not contain any session rows.")
        }
        val headers = splitCsvLine(lines[0]).map { it.trim().lowercase(Locale.US) }
        val idxId = headers.indexOf("id")
        val idxAct = headers.indexOf("activity_type")
        val idxStartMs = headers.indexOf("start_datetime_ms").takeIf { it >= 0 }
            ?: headers.indexOf("start_datetime")
        val idxEndMs = headers.indexOf("end_datetime_ms").takeIf { it >= 0 }
            ?: headers.indexOf("end_datetime")
        val idxConc = headers.indexOf("concentration_level")
        val idxCreated = headers.indexOf("created_at")
        val idxUpdated = headers.indexOf("updated_at")
        val idxActiveSegments = headers.indexOf("active_segments")

        if (idxAct < 0 || idxStartMs < 0 || idxEndMs < 0) {
            throw IllegalArgumentException("CSV header missing required columns (activity_type, start_datetime_ms, end_datetime_ms).")
        }

        val now = System.currentTimeMillis()
        val sessions = mutableListOf<SessionEntity>()
        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i])
            if (cols.size <= maxOf(idxAct, idxStartMs, idxEndMs)) continue
            val activity = ActivityType.fromKey(cols[idxAct]) ?: continue
            val start = cols[idxStartMs].trim().toLongOrNull() ?: continue
            val end = cols[idxEndMs].trim().toLongOrNull() ?: continue
            if (end <= start) continue
            val activeSegmentsRaw = if (idxActiveSegments in cols.indices) cols[idxActiveSegments].trim() else ""
            val decodedSegs = com.example.model.SessionTimerUtils.decodeSegments(activeSegmentsRaw)
            val duration = if (decodedSegs.isNotEmpty()) {
                val activeMs = com.example.model.SessionTimerUtils.mergedActiveDurationMillis(
                    decodedSegs.map { it.startMillis to it.endMillis }
                )
                if (activeMs < 60_000L) 1 else ((activeMs + 30_000L) / 60_000L).toInt()
            } else {
                TimeCalculationEngine.calculateDurationMinutes(start, end)
            }
            if (duration <= 0 || duration > TimeCalculationEngine.MINUTES_PER_DAY) continue
            val id = if (idxId >= 0 && idxId < cols.size && cols[idxId].isNotBlank()) {
                cols[idxId].trim()
            } else {
                UUID.randomUUID().toString()
            }
            val conc = if (idxConc in cols.indices) {
                ConcentrationLevel.fromKey(cols[idxConc].trim())
            } else {
                ConcentrationLevel.NORMAL
            }
            val created = if (idxCreated in cols.indices) cols[idxCreated].trim().toLongOrNull() ?: now else now
            val updated = if (idxUpdated in cols.indices) cols[idxUpdated].trim().toLongOrNull() ?: now else now
            val normalizedSegments = if (decodedSegs.isNotEmpty()) {
                com.example.model.SessionTimerUtils.encodeSegments(decodedSegs)
            } else {
                ""
            }
            sessions += SessionEntity(
                id = id,
                activityType = activity.storageKey,
                startDateTime = start,
                endDateTime = end,
                durationMinutes = duration,
                createdAt = created,
                updatedAt = updated,
                concentrationLevel = conc.storageKey,
                concentrationMultiplier = conc.multiplier,
                activeSegments = normalizedSegments
            )
        }
        ParsedBackup(sessions = sessions, settings = null, schemaVersion = 1)
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result += current.toString()
        return result
    }
}
