package com.example

import com.example.backup.BackupEncryptionManager
import com.example.backup.BackupRestoreManager
import com.example.backup.BackupRetentionPolicy
import com.example.backup.BackupScheduleCalculator
import com.example.backup.BackupValidationResult
import com.example.backup.BackupValidator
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
import com.example.domain.BackupSerializer
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.BackupConflictDirection
import com.example.model.BackupFrequency
import com.example.model.BackupTriggerType
import com.example.model.CloudBackupFile
import com.example.model.CloudBackupSettings
import com.example.model.CloudBackupStatus
import com.example.model.ConcentrationLevel
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.UserProfile
import com.example.model.WeekStartDay
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class BackupSystemUnitTest {

    private fun sampleSession(id: String, startMs: Long, durationMin: Int): SessionEntity {
        val endMs = startMs + durationMin * 60_000L
        return SessionEntity(
            id = id,
            activityType = ActivityType.STUDY.storageKey,
            startDateTime = startMs,
            endDateTime = endMs,
            durationMinutes = durationMin,
            createdAt = startMs,
            updatedAt = endMs,
            concentrationLevel = ConcentrationLevel.HIGH.storageKey,
            concentrationMultiplier = ConcentrationLevel.HIGH.multiplier
        )
    }

    @Test
    fun schemaV6_roundTripsAllElevenTablesProfileAndSettings() {
        val now = 1_760_000_000_000L
        val sessions = listOf(sampleSession("s1", now - 7_200_000L, 90))
        val wallet = WalletEntity(
            id = WalletEntity.SINGLETON_ID,
            balance = 14.75,
            totalEarned = 20.0,
            totalLost = 5.25,
            totalSpent = 0.0,
            updatedAt = now
        )
        val transactions = listOf(
            TransactionEntity(
                id = "tx1",
                type = "STUDY_EARNING",
                amount = 0.33,
                description = "High focus study",
                referenceSessionIds = "s1",
                previousBalance = 14.42,
                newBalance = 14.75,
                createdAt = now,
                activityType = "STUDY",
                dailyUsageMinutes = 90
            )
        )
        val challenges = listOf(
            StudyChallengeEntity(
                id = StudyChallengeEntity.ID_MILESTONE_1,
                challengeType = StudyChallengeEntity.TYPE_MILESTONE_1,
                targetStudyMinutes = 6000,
                targetMoney = 20.0,
                startDate = "2026-10-01",
                deadline = "2026-10-21",
                completedMinutes = 90,
                status = StudyChallengeEntity.STATUS_ACTIVE,
                rewardDecayPercentage = 5.0,
                createdAt = now
            )
        )
        val dailyDisciplines = listOf(
            DailyDisciplineEntity(
                date = "2026-10-10",
                actualStudyMinutes = 300,
                requiredStudyMinutes = 300,
                carriedDeficitMinutes = 0,
                socialMediaMinutes = 60,
                socialMediaPenalty = 0.30,
                dailyTargetCompleted = true,
                instagramMinutes = 30,
                youtubeMinutes = 30,
                combinedSocialMediaMinutes = 60
            )
        )
        val rewards = listOf(
            RewardEntity(
                id = RewardEntity.ID_CHEAT_DAY_LITE,
                name = "Cheat Day Lite",
                cost = 20.0,
                unlockCondition = "100h + 20 Money",
                status = RewardEntity.STATUS_IN_PROGRESS
            )
        )
        val claims = listOf(
            RewardClaimEntity(
                id = "cl1",
                rewardId = RewardEntity.ID_CHEAT_DAY_LITE,
                amountSpent = 20.0,
                claimedAt = now,
                status = RewardClaimEntity.STATUS_RESERVED,
                cycleId = "c1",
                cycleNumber = 1,
                selectedRewardDate = "2026-10-20",
                rewardName = "Cheat Day Lite"
            )
        )
        val cycles = listOf(
            RewardCycleEntity(
                id = "c1",
                cycleNumber = 1,
                startTimestampMillis = now - 86_400_000L,
                startDate = "2026-10-09",
                studyMinutes = 90,
                eligibleEarnedMoney = 0.33,
                status = RewardCycleEntity.STATUS_ACTIVE
            )
        )
        val reservations = listOf(
            RewardReservationEntity(
                id = "res1",
                rewardId = RewardEntity.ID_CHEAT_DAY_LITE,
                selectedDate = "2026-10-20",
                amountPaid = 20.0,
                status = RewardReservationEntity.STATUS_RESERVED,
                claimedAt = now
            )
        )
        val benefits = listOf(
            RewardBenefitEntity(
                id = "ben1",
                reservationId = "res1",
                benefitType = RewardBenefitEntity.TYPE_SOCIAL_EXEMPTION_2H,
                allowedDurationMinutes = 120,
                dailyStudyRequirementMinutes = 180,
                activationDate = "2026-10-20",
                expirationDate = "2026-10-20",
                usedDurationMinutes = 0,
                status = RewardBenefitEntity.STATUS_SCHEDULED
            )
        )
        val definitions = listOf(
            RewardDefinitionEntity(
                id = RewardEntity.ID_CHEAT_DAY_LITE,
                name = "Cheat Day Lite",
                cost = 20.0,
                targetStudyMinutes = 6000,
                targetEarnedMoney = 20.0,
                benefits = "2h Social Media Exemption"
            )
        )
        val profile = UserProfile(name = "Priya", primaryAim = "Improve focus & consistency", onboardingCompleted = true)
        val settings = AppSettings(
            theme = ThemePreference.DARK,
            timeFormat = TimeFormatPreference.HOUR_24,
            weekStartDay = WeekStartDay.SUNDAY
        )
        val schedule = CloudBackupSettings(
            autoBackupEnabled = true,
            frequency = BackupFrequency.WEEKLY,
            scheduledHour = 21,
            scheduledMinute = 30,
            weeklyDayOfWeek = 5,
            wifiOnly = true,
            retainDailyCount = 10,
            retainWeeklyCount = 5,
            retainMonthlyCount = 8
        )

        val json = BackupSerializer.exportToJson(
            sessions = sessions,
            settings = settings,
            transactions = transactions,
            challenges = challenges,
            rewardClaims = claims,
            rewardReservations = reservations,
            rewardBenefits = benefits,
            rewardCycles = cycles,
            wallet = wallet,
            dailyDisciplines = dailyDisciplines,
            rewards = rewards,
            rewardDefinitions = definitions,
            userProfile = profile,
            backupScheduleSettings = schedule,
            appVersion = "1.2.0",
            backupType = BackupTriggerType.AUTOMATIC,
            backupId = "bk-101",
            deviceName = "Pixel Tablet",
            createdAtMillis = now
        )

        val validation = BackupValidator.inspectRawBackup(json)
        assertTrue(validation is BackupValidationResult.Valid)
        val parsed = (validation as BackupValidationResult.Valid).parsed

        assertFalse(validation.isLegacy)
        assertEquals(6, parsed.schemaVersion)
        assertEquals("1.2.0", parsed.appVersion)
        assertEquals(BackupTriggerType.AUTOMATIC, parsed.backupType)
        assertEquals("Pixel Tablet", parsed.deviceName)
        assertTrue(parsed.integrityVerified)
        assertEquals(1, parsed.sessions.size)
        assertEquals(14.75, parsed.wallet?.balance ?: 0.0, 0.001)
        assertEquals(1, parsed.transactions.size)
        assertEquals(1, parsed.challenges.size)
        assertEquals(1, parsed.dailyDisciplines.size)
        assertEquals(1, parsed.rewards.size)
        assertEquals(1, parsed.rewardClaims.size)
        assertEquals(1, parsed.rewardCycles.size)
        assertEquals(1, parsed.rewardReservations.size)
        assertEquals(1, parsed.rewardBenefits.size)
        assertEquals(1, parsed.rewardDefinitions.size)
        assertEquals("Priya", parsed.userProfile?.name)
        assertEquals("Improve focus & consistency", parsed.userProfile?.primaryAim)
        assertEquals(ThemePreference.DARK, parsed.settings?.theme)
        assertEquals(BackupFrequency.WEEKLY, parsed.backupScheduleSettings?.frequency)
        assertEquals(5, parsed.backupScheduleSettings?.weeklyDayOfWeek)
        assertEquals(10, parsed.backupScheduleSettings?.retainDailyCount)
    }

    @Test
    fun backupValidator_rejectsTamperedChecksumAndFutureSchemaAndSupportsLegacyV5() {
        val now = 1_760_000_000_000L
        val validJson = BackupSerializer.exportToJson(
            sessions = listOf(sampleSession("s1", now - 3_600_000L, 60)),
            settings = AppSettings(),
            createdAtMillis = now
        )

        // Tamper with a session duration without updating SHA-256 integrity hash
        val tamperedObj = JSONObject(validJson)
        tamperedObj.getJSONArray("sessions").getJSONObject(0).put("duration_minutes", 999)
        val tamperedResult = BackupValidator.inspectRawBackup(tamperedObj.toString())
        assertTrue(tamperedResult is BackupValidationResult.Corrupted)

        // Future schema version should be rejected cleanly
        val futureObj = JSONObject().put("schema_version", 99).put("sessions", org.json.JSONArray())
        val futureResult = BackupValidator.inspectRawBackup(futureObj.toString())
        assertTrue(futureResult is BackupValidationResult.UnsupportedVersion)

        // Legacy v5 backup (without integrity block or app_id) should still parse as valid legacy
        val legacyV5 = JSONObject().apply {
            put("schema_version", 5)
            put("exported_at", now)
            put("sessions", JSONObject(validJson).getJSONArray("sessions"))
        }.toString()
        val legacyResult = BackupValidator.inspectRawBackup(legacyV5)
        assertTrue(legacyResult is BackupValidationResult.Valid)
        assertTrue((legacyResult as BackupValidationResult.Valid).isLegacy)
        assertEquals(1, legacyResult.parsed.sessions.size)
    }

    @Test
    fun aes256GcmEncryption_roundTripsDetectsTamperingAndRejectsWrongPassphrase() {
        val now = 1_760_000_000_000L
        val plain = BackupSerializer.exportToJson(
            sessions = listOf(sampleSession("s1", now - 3_600_000L, 60)),
            settings = AppSettings(),
            userProfile = UserProfile(name = "Alex", primaryAim = "Build better habits", onboardingCompleted = true),
            createdAtMillis = now
        )

        val enc1 = BackupEncryptionManager.encryptBackupJson(
            plainJson = plain,
            passphrase = "correct-horse-battery",
            appId = BackupSerializer.APP_IDENTIFIER,
            appVersion = "1.0",
            schemaVersion = 6,
            backupId = "bk-1",
            backupType = BackupTriggerType.MANUAL,
            createdAtMillis = now,
            sessionCount = 1,
            totalRecordCount = 1,
            deviceName = "TestPhone"
        )
        val enc2 = BackupEncryptionManager.encryptBackupJson(
            plainJson = plain,
            passphrase = "correct-horse-battery",
            appId = BackupSerializer.APP_IDENTIFIER,
            appVersion = "1.0",
            schemaVersion = 6,
            backupId = "bk-1",
            backupType = BackupTriggerType.MANUAL,
            createdAtMillis = now,
            sessionCount = 1,
            totalRecordCount = 1,
            deviceName = "TestPhone"
        )

        // Random salt & IV guarantee different ciphertext every time
        assertNotEquals(enc1, enc2)
        assertTrue(BackupEncryptionManager.isEncryptedEnvelope(enc1))

        // Unencrypted metadata can be inspected without passphrase
        val meta = BackupEncryptionManager.peekEnvelopeMetadata(enc1)
        assertNotNull(meta)
        assertEquals(1, meta?.sessionCount)
        assertEquals("TestPhone", meta?.deviceName)

        // Without passphrase, validator requests passphrase
        val promptRes = BackupValidator.inspectRawBackup(enc1, passphrase = null)
        assertTrue(promptRes is BackupValidationResult.EncryptedRequiresPassphrase)

        // Wrong passphrase fails cleanly
        val wrongRes = BackupEncryptionManager.decryptBackupEnvelope(enc1, "wrong-passphrase")
        assertTrue(wrongRes.isFailure)

        // Tampered header AAD fails GCM tag verification
        val tamperedHeader = JSONObject(enc1).put("created_at", now + 12345L).toString()
        val aadTamperedRes = BackupEncryptionManager.decryptBackupEnvelope(tamperedHeader, "correct-horse-battery")
        assertTrue(aadTamperedRes.isFailure)

        // Correct passphrase decrypts & validates cleanly
        val okRes = BackupValidator.inspectRawBackup(enc1, passphrase = "correct-horse-battery")
        assertTrue(okRes is BackupValidationResult.Valid)
        assertEquals("Alex", (okRes as BackupValidationResult.Valid).parsed.userProfile?.name)
    }

    @Test
    fun scheduleCalculator_handlesDailyWeeklyAndMonthlyShortMonthClamping() {
        val utc = TimeZone.getTimeZone("UTC")

        // Daily: 2026-01-15 22:30 UTC, schedule 22:00 -> next day 2026-01-16 22:00 UTC
        val jan15Late = utcMillis(2026, Calendar.JANUARY, 15, 22, 30)
        val nextDaily = BackupScheduleCalculator.computeNextScheduledMillis(
            nowMillis = jan15Late,
            frequency = BackupFrequency.DAILY,
            hour = 22,
            minute = 0,
            timeZone = utc
        )
        assertEquals(utcMillis(2026, Calendar.JANUARY, 16, 22, 0), nextDaily)

        // Monthly on the 31st from Jan 31 23:00 (non-leap year 2026) -> clamps to Feb 28 22:00
        val jan31Late = utcMillis(2026, Calendar.JANUARY, 31, 23, 0)
        val nextMonthlyNonLeap = BackupScheduleCalculator.computeNextScheduledMillis(
            nowMillis = jan31Late,
            frequency = BackupFrequency.MONTHLY,
            hour = 22,
            minute = 0,
            monthlyDayOfMonth = 31,
            timeZone = utc
        )
        assertEquals(utcMillis(2026, Calendar.FEBRUARY, 28, 22, 0), nextMonthlyNonLeap)

        // Monthly on the 31st from Jan 31 23:00 (leap year 2028) -> clamps to Feb 29 22:00
        val jan31LeapLate = utcMillis(2028, Calendar.JANUARY, 31, 23, 0)
        val nextMonthlyLeap = BackupScheduleCalculator.computeNextScheduledMillis(
            nowMillis = jan31LeapLate,
            frequency = BackupFrequency.MONTHLY,
            hour = 22,
            minute = 0,
            monthlyDayOfMonth = 31,
            timeZone = utc
        )
        assertEquals(utcMillis(2028, Calendar.FEBRUARY, 29, 22, 0), nextMonthlyLeap)

        // Weekly: Thursday 2026-01-15 10:00 UTC, target Sunday (ISO 7) at 20:00 -> Sunday 2026-01-18 20:00
        val thuMorning = utcMillis(2026, Calendar.JANUARY, 15, 10, 0)
        val nextWeekly = BackupScheduleCalculator.computeNextScheduledMillis(
            nowMillis = thuMorning,
            frequency = BackupFrequency.WEEKLY,
            hour = 20,
            minute = 0,
            weeklyIsoDayOfWeek = 7,
            timeZone = utc
        )
        assertEquals(utcMillis(2026, Calendar.JANUARY, 18, 20, 0), nextWeekly)
    }

    @Test
    fun retentionPolicy_neverDeletesOnlyValidBackupAndPrunesExcessDaily() {
        val utc = TimeZone.getTimeZone("UTC")
        val dayMs = 86_400_000L
        val base = utcMillis(2026, Calendar.MAY, 1, 12, 0)

        // Single valid backup must never be deleted
        val single = listOf(fakeCloudFile("only", base))
        assertTrue(BackupRetentionPolicy.selectFilesToDelete(single, 1, 1, 1, utc).isEmpty())

        // 5 snapshots on the same day -> keep only the latest 1, delete 4 older duplicates
        val sameDay = (0 until 5).map { idx ->
            fakeCloudFile("f$idx", base + idx * 3_600_000L)
        }
        val toDelete = BackupRetentionPolicy.selectFilesToDelete(
            backups = sameDay,
            retainDaily = 7,
            retainWeekly = 4,
            retainMonthly = 6,
            timeZone = utc
        )
        assertEquals(4, toDelete.size)
        assertFalse(toDelete.any { it.fileId == "f4" }) // newest kept
        assertTrue(toDelete.any { it.fileId == "f0" })

        // Distinct days across 10 days with retainDaily=3, retainWeekly=1, retainMonthly=1
        val tenDays = (0 until 10).map { d -> fakeCloudFile("d$d", base + d * dayMs) }
        val prunedTen = BackupRetentionPolicy.selectFilesToDelete(
            backups = tenDays,
            retainDaily = 3,
            retainWeekly = 1,
            retainMonthly = 1,
            timeZone = utc
        )
        // Newest 3 days (d9, d8, d7) must all be retained
        assertFalse(prunedTen.any { it.fileId in setOf("d9", "d8", "d7") })
        assertEquals(7, prunedTen.size)
    }

    @Test
    fun conflictDetection_andUserProfileValidationWorkAccurately() {
        val t1 = 1_760_000_000_000L
        val cloudFile = fakeCloudFile("c1", t1 + 300_000L)

        val cloudNewer = BackupRestoreManager.detectConflict(cloudFile, t1, localSessionCount = 5)
        assertEquals(BackupConflictDirection.CLOUD_NEWER_THAN_LOCAL, cloudNewer.direction)

        val localNewer = BackupRestoreManager.detectConflict(cloudFile, t1 + 900_000L, localSessionCount = 5)
        assertEquals(BackupConflictDirection.LOCAL_NEWER_THAN_CLOUD, localNewer.direction)

        val inSync = BackupRestoreManager.detectConflict(cloudFile, t1 + 310_000L, localSessionCount = 5)
        assertEquals(BackupConflictDirection.IN_SYNC, inSync.direction)

        // UserProfile validation
        assertNotNull(UserProfile.validateName(""))
        assertNotNull(UserProfile.validateName("A"))
        assertNull(UserProfile.validateName("Alex Rivera"))
        assertNull(UserProfile.validateAim(""))
        assertNull(UserProfile.validateAim("Build better study habits"))
        assertNotNull(UserProfile.validateAim("x".repeat(UserProfile.MAX_AIM_LENGTH + 1)))
    }

    private fun fakeCloudFile(id: String, createdAtMillis: Long): CloudBackupFile = CloudBackupFile(
        fileId = id,
        fileName = "life_progress_backup_$id.lpbak",
        createdAtMillis = createdAtMillis,
        modifiedAtMillis = createdAtMillis,
        sizeBytes = 4096L,
        appVersion = "1.0",
        schemaVersion = 6,
        backupType = BackupTriggerType.MANUAL,
        encrypted = true,
        sessionCount = 10,
        deviceName = "Pixel",
        status = CloudBackupStatus.ENCRYPTED
    )

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
