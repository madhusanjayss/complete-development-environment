package com.example

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.ViewFlipper
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.LiveTimerSessionEntity
import com.example.data.SessionEntity
import com.example.data.SettingsDataStore
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityCategory
import com.example.model.ActivityType
import com.example.model.ConcentrationLevel
import com.example.model.LocalDay
import com.example.model.TimeOfDay
import com.example.model.TimerStatus
import com.example.timer.LiveTimerActionReceiver
import com.example.timer.LiveTimerCoordinator
import com.example.timer.LiveTimerNotificationHelper
import com.example.timer.SocialMediaReminderReceiver
import com.example.timer.SocialMediaReminderScheduler
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveTimerAndUnallocatedTimeTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsDataStore: SettingsDataStore
    private lateinit var coordinator: LiveTimerCoordinator
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsDataStore = SettingsDataStore(context)
        coordinator = LiveTimerCoordinator(
            dao = database.liveTimerSessionDao(),
            settingsDataStore = settingsDataStore,
            sessionDao = database.sessionDao(),
            database = database,
            timeZoneProvider = { utcZone }
        )
    }

    @After
    fun tearDown() {
        SocialMediaReminderScheduler.cancelAll(context)
        database.close()
    }

    @Test
    fun `migration 5 to 7 preserves sessions and upgrades live_timer_sessions schema`() {
        val dbName = "migration_5_7_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `sessions` (
                                `id` TEXT NOT NULL,
                                `activity_type` TEXT NOT NULL,
                                `start_date_time` INTEGER NOT NULL,
                                `end_date_time` INTEGER NOT NULL,
                                `duration_minutes` INTEGER NOT NULL,
                                `created_at` INTEGER NOT NULL,
                                `updated_at` INTEGER NOT NULL,
                                `concentration_level` TEXT NOT NULL DEFAULT 'normal',
                                `concentration_multiplier` REAL NOT NULL DEFAULT 1.0,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val sqlDb = helper.writableDatabase
        sqlDb.execSQL(
            """
            INSERT INTO `sessions` (
                `id`, `activity_type`, `start_date_time`, `end_date_time`,
                `duration_minutes`, `created_at`, `updated_at`,
                `concentration_level`, `concentration_multiplier`
            ) VALUES ('legacy-1', 'study', 1000, 3601000, 60, 1000, 1000, 'high', 1.2)
            """.trimIndent()
        )

        AppDatabase.MIGRATION_5_6.migrate(sqlDb)

        // Insert a v6 PAUSED row before upgrading to v7
        sqlDb.execSQL(
            """
            INSERT INTO `live_timer_sessions` (
                `id`, `activity_type`, `session_start_timestamp`, `active_segment_start_timestamp`,
                `pause_timestamp`, `accumulated_active_millis`, `status`, `completion_timestamp`,
                `completed_session_id`, `accumulated_by_day`, `updated_at`
            ) VALUES ('v6-paused', 'STUDY', 2000, NULL, 5000, 3000, 'PAUSED', NULL, NULL, '', 5000)
            """.trimIndent()
        )

        AppDatabase.MIGRATION_6_7.migrate(sqlDb)

        // Historical session preserved
        sqlDb.query("SELECT id, duration_minutes, concentration_level FROM sessions WHERE id = 'legacy-1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("legacy-1", c.getString(0))
            assertEquals(60, c.getInt(1))
            assertEquals("high", c.getString(2))
        }

        // v6 PAUSED row upgraded with notification_visible=1 and stop_reason='PAUSED'
        sqlDb.query("SELECT stop_reason, notification_visible, reminder_count FROM live_timer_sessions WHERE id = 'v6-paused'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("PAUSED", c.getString(0))
            assertEquals(1, c.getInt(1))
            assertEquals(0, c.getInt(2))
        }

        // Required unique index on completed_session_id exists
        val indexNames = mutableSetOf<String>()
        sqlDb.query("PRAGMA index_list('live_timer_sessions')").use { c ->
            while (c.moveToNext()) {
                indexNames += c.getString(1)
            }
        }
        assertTrue(indexNames.contains("index_live_timer_sessions_status"))
        assertTrue(indexNames.contains("index_live_timer_sessions_session_start_timestamp"))
        assertTrue(indexNames.contains("index_live_timer_sessions_completed_session_id"))

        sqlDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `pause and resume creates separate session records totaling exact active time`() = runTest {
        val day = LocalDay(2026, 12, 27)
        val t900 = day.toEpochMillis(9, 0, utcZone)
        val t925 = day.toEpochMillis(9, 25, utcZone)
        val t940 = day.toEpochMillis(9, 40, utcZone)
        val t1010 = day.toEpochMillis(10, 10, utcZone)
        val t1030 = day.toEpochMillis(10, 30, utcZone)
        val t1100 = day.toEpochMillis(11, 0, utcZone)

        // Session 1: 9:00 - 9:25 (25 min)
        val s1 = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t900).activeSession!!
        val p1 = coordinator.pauseSession(s1.id, nowMillis = t925)
        assertEquals(1, p1.finalizedSessions.size)
        assertEquals(25, p1.finalizedSessions.single().durationMinutes)
        assertTrue(p1.activeSession!!.notificationVisible)
        assertEquals(LiveTimerSessionEntity.STOP_REASON_PAUSED, p1.activeSession!!.stopReason)

        // Duplicate Pause tap must be idempotent (zero duplicate session rows)
        val p1Dup = coordinator.pauseSession(s1.id, nowMillis = t925 + 5000L)
        assertTrue(p1Dup.finalizedSessions.isEmpty())

        // Session 2: Resume at 9:40 -> new UUID, pause at 10:10 (30 min)
        val s2 = coordinator.resumeAsNewSession(ActivityType.STUDY, nowMillis = t940).activeSession!!
        assertNotEquals(s1.id, s2.id)
        assertEquals(0L, s2.accumulatedActiveMillis)
        assertEquals(TimerStatus.RUNNING, s2.statusEnum())
        val p2 = coordinator.pauseSession(s2.id, nowMillis = t1010)
        assertEquals(30, p2.finalizedSessions.single().durationMinutes)

        // Session 3: Resume at 10:30 -> new UUID, stop at 11:00 (30 min)
        val s3 = coordinator.resumeAsNewSession(ActivityType.STUDY, nowMillis = t1030).activeSession!!
        assertNotEquals(s1.id, s3.id)
        assertNotEquals(s2.id, s3.id)
        val stop3 = coordinator.stopAndSaveSession(s3.id, concentrationLevel = ConcentrationLevel.HIGH, nowMillis = t1100)
        assertEquals(30, stop3.finalizedSessions.single().durationMinutes)
        assertFalse(stop3.activeSession!!.notificationVisible)
        assertEquals(LiveTimerSessionEntity.STOP_REASON_STOPPED, stop3.activeSession!!.stopReason)

        // Verify 3 distinct records totaling 85 minutes (paused gaps never counted!)
        val saved = database.sessionDao().getAllSessionsOnce()
        assertEquals(3, saved.size)
        assertEquals(listOf(25, 30, 30), saved.map { it.durationMinutes })
        assertEquals(85, saved.sumOf { it.durationMinutes })
        assertEquals(3, saved.map { it.id }.toSet().size)
        assertNull(coordinator.getRunningEntity())
    }

    @Test
    fun `five pause resume cycles produce five independent session records`() = runTest {
        val base = LocalDay(2026, 12, 27).toEpochMillis(8, 0, utcZone)
        val ids = mutableSetOf<String>()

        var cursor = base
        for (i in 0 until 5) {
            val started = coordinator.startNewSession(ActivityType.STUDY, nowMillis = cursor).activeSession!!
            ids += started.id
            val end = cursor + 10L * 60_000L
            val res = if (i == 4) {
                coordinator.stopAndSaveSession(started.id, nowMillis = end)
            } else {
                coordinator.pauseSession(started.id, nowMillis = end)
            }
            assertEquals(1, res.finalizedSessions.size)
            assertEquals(10, res.finalizedSessions.single().durationMinutes)
            cursor = end + 5L * 60_000L // 5 min pause excluded
        }

        assertEquals(5, ids.size)
        val allSaved = database.sessionDao().getAllSessionsOnce()
        assertEquals(5, allSaved.size)
        assertEquals(50, allSaved.sumOf { it.durationMinutes })
    }

    @Test
    fun `starting or resuming another activity atomically saves and stops previous running activity`() = runTest {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(10, 0, utcZone)
        val study = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t0).activeSession!!

        // Switch to Instagram after 15 minutes
        val t1 = t0 + 15L * 60_000L
        val instaRes = coordinator.startNewSession(ActivityType.INSTAGRAM, nowMillis = t1)
        assertTrue(instaRes.createdNewSession)
        assertEquals(1, instaRes.finalizedSessions.size)
        assertEquals(ActivityType.STUDY.storageKey, instaRes.finalizedSessions.single().activityType)
        assertEquals(15, instaRes.finalizedSessions.single().durationMinutes)

        // Only Instagram is RUNNING; Study keeps its STOPPED notification
        val visibleAfterSwitch = coordinator.getNotificationSessionsOnce()
        assertEquals(2, visibleAfterSwitch.size)
        val studyNotif = visibleAfterSwitch.first { it.activityEnum() == ActivityType.STUDY }
        val instaNotif = visibleAfterSwitch.first { it.activityEnum() == ActivityType.INSTAGRAM }
        assertEquals(TimerStatus.COMPLETED, studyNotif.statusEnum())
        assertEquals(LiveTimerSessionEntity.STOP_REASON_SWITCHED, studyNotif.stopReason)
        assertTrue(studyNotif.notificationVisible)
        assertEquals(TimerStatus.RUNNING, instaNotif.statusEnum())
        assertTrue(instaNotif.notificationVisible)

        // Resume Study after 10 minutes of Instagram -> Instagram auto-saved & stopped, new Study UUID starts
        val t2 = t1 + 10L * 60_000L
        val studyResumeRes = coordinator.resumeAsNewSession(ActivityType.STUDY, nowMillis = t2)
        assertNotEquals(study.id, studyResumeRes.activeSession!!.id)
        assertEquals(1, studyResumeRes.finalizedSessions.size)
        assertEquals(ActivityType.INSTAGRAM.storageKey, studyResumeRes.finalizedSessions.single().activityType)
        assertEquals(10, studyResumeRes.finalizedSessions.single().durationMinutes)

        val runningNow = coordinator.getNotificationSessionsOnce().filter { it.statusEnum() == TimerStatus.RUNNING }
        assertEquals(1, runningNow.size)
        assertEquals(ActivityType.STUDY, runningNow.single().activityEnum())

        val totalSessions = database.sessionDao().getAllSessionsOnce()
        assertEquals(2, totalSessions.size)
    }

    @Test
    fun `rapid duplicate start tap is ignored within guard window`() = runTest {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(11, 0, utcZone)
        val first = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t0)
        val second = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t0 + 800L)

        assertTrue(first.createdNewSession)
        assertFalse(second.createdNewSession)
        assertEquals(first.activeSession!!.id, second.activeSession!!.id)
        assertEquals(1, coordinator.getOpenSessionsOnce().size)
    }

    @Test
    fun `daily ready state persists for current day and resets on next day`() = runTest {
        val today = LocalDay(2026, 12, 27)
        val tomorrow = LocalDay(2026, 12, 28)

        assertFalse(coordinator.isReadyForToday(today))
        coordinator.markReadyForToday(today)
        assertTrue(coordinator.isReadyForToday(today))
        assertFalse(coordinator.isReadyForToday(tomorrow))
    }

    @Test
    fun `distinct notification ids colors Wasting time and RUNNING STOPPED states`() {
        val studyId = LiveTimerNotificationHelper.notificationIdFor(ActivityType.STUDY)
        val instaId = LiveTimerNotificationHelper.notificationIdFor(ActivityType.INSTAGRAM)
        val ytId = LiveTimerNotificationHelper.notificationIdFor(ActivityType.YOUTUBE)
        assertNotEquals(studyId, instaId)
        assertNotEquals(instaId, ytId)
        assertNotEquals(studyId, ytId)

        // Productive Study RUNNING (green accent, NO Wasting time)
        val studyEntity = LiveTimerSessionEntity(
            id = "n-study",
            activityType = ActivityType.STUDY.storageKey,
            sessionStartTimestamp = 1_000_000L,
            activeSegmentStartTimestamp = 1_000_000L,
            pauseTimestamp = null,
            accumulatedActiveMillis = 0L,
            status = TimerStatus.RUNNING.storageKey,
            updatedAt = 1_000_000L,
            notificationVisible = true
        )
        val studyNotif = LiveTimerNotificationHelper.buildNotification(
            context = context,
            session = studyEntity,
            activityDisplayName = "Study",
            category = ActivityCategory.PRODUCTIVE
        )
        assertEquals(ContextCompat.getColor(context, R.color.notif_productive_accent), studyNotif.color)
        assertFalse(studyNotif.extras.getBoolean(Notification.EXTRA_SHOW_WHEN, true))
        assertFalse(studyNotif.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, true))
        val studyRoot = inflateCustomNotification(studyNotif)
        assertEquals("STUDY", studyRoot.findViewById<TextView>(R.id.timer_activity_name).text.toString())
        assertEquals(View.VISIBLE, studyRoot.findViewById<ViewFlipper>(R.id.flow_state_flipper).visibility)
        assertEquals(View.GONE, studyRoot.findViewById<TextView>(R.id.flow_state_static).visibility)
        assertEquals(View.GONE, studyRoot.findViewById<TextView>(R.id.timer_warning_message).visibility)
        assertEquals("Flow State • RUNNING", studyRoot.findViewById<TextView>(R.id.flow_flip_0).text.toString())
        assertEquals("Pause", studyRoot.findViewById<TextView>(R.id.timer_action_button).text.toString())
        assertNoTimeOrDurationText(studyRoot)

        // Social media Instagram RUNNING (red accent + "Wasting time")
        val instaEntity = studyEntity.copy(id = "n-insta", activityType = ActivityType.INSTAGRAM.storageKey)
        val instaNotif = LiveTimerNotificationHelper.buildNotification(
            context = context,
            session = instaEntity,
            activityDisplayName = "Instagram",
            category = ActivityCategory.SOCIAL_MEDIA
        )
        assertEquals(ContextCompat.getColor(context, R.color.notif_social_accent), instaNotif.color)
        val instaRoot = inflateCustomNotification(instaNotif)
        assertEquals("INSTAGRAM", instaRoot.findViewById<TextView>(R.id.timer_activity_name).text.toString())
        assertEquals(View.VISIBLE, instaRoot.findViewById<TextView>(R.id.timer_warning_message).visibility)
        assertEquals("Wasting time", instaRoot.findViewById<TextView>(R.id.timer_warning_message).text.toString())
        assertEquals("Pause", instaRoot.findViewById<TextView>(R.id.timer_action_button).text.toString())
        assertNoTimeOrDurationText(instaRoot)

        // Social media Instagram STOPPED (animation hidden, STOPPED label, Resume button)
        val instaStopped = instaEntity.copy(
            activeSegmentStartTimestamp = null,
            pauseTimestamp = 1_120_000L,
            status = TimerStatus.COMPLETED.storageKey,
            stopReason = LiveTimerSessionEntity.STOP_REASON_PAUSED
        )
        val instaStoppedNotif = LiveTimerNotificationHelper.buildNotification(
            context = context,
            session = instaStopped,
            activityDisplayName = "Instagram",
            category = ActivityCategory.SOCIAL_MEDIA
        )
        val instaStoppedRoot = inflateCustomNotification(instaStoppedNotif)
        assertEquals(View.GONE, instaStoppedRoot.findViewById<ViewFlipper>(R.id.flow_state_flipper).visibility)
        assertEquals(View.VISIBLE, instaStoppedRoot.findViewById<TextView>(R.id.flow_state_static).visibility)
        assertEquals("Flow State • STOPPED", instaStoppedRoot.findViewById<TextView>(R.id.flow_state_static).text.toString())
        assertEquals("Resume", instaStoppedRoot.findViewById<TextView>(R.id.timer_action_button).text.toString())
        assertNoTimeOrDurationText(instaStoppedRoot)
    }

    @Test
    fun `social media warning notification is silent and snooze displays exact quote`() {
        val instaEntity = LiveTimerSessionEntity(
            id = "warn-1",
            activityType = ActivityType.INSTAGRAM.storageKey,
            sessionStartTimestamp = 1_000_000L,
            activeSegmentStartTimestamp = 1_000_000L,
            pauseTimestamp = null,
            accumulatedActiveMillis = 0L,
            status = TimerStatus.RUNNING.storageKey,
            updatedAt = 1_000_000L,
            notificationVisible = true
        )

        val warningNotif = LiveTimerNotificationHelper.buildSocialWarningNotification(
            context = context,
            session = instaEntity,
            activityDisplayName = "Instagram",
            warningIndex = 0,
            vibrateEnabled = false
        )
        assertNull(warningNotif.sound)
        assertEquals(LiveTimerNotificationHelper.SOCIAL_WARNING_CHANNEL_ID, warningNotif.channelId)
        assertTrue(warningNotif.extras.getString(Notification.EXTRA_TEXT).orEmpty().isNotBlank())
        assertEquals(1, warningNotif.actions?.size)
        assertEquals("Snooze 5 min", warningNotif.actions?.first()?.title?.toString())

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = nm.getNotificationChannel(LiveTimerNotificationHelper.SOCIAL_WARNING_CHANNEL_ID)
        assertNotNull(channel)
        assertNull(channel.sound)

        val snoozeConfirm = LiveTimerNotificationHelper.buildSnoozeConfirmationNotification(
            context = context,
            activityType = ActivityType.INSTAGRAM,
            activityDisplayName = "Instagram"
        )
        assertNull(snoozeConfirm.sound)
        assertEquals(
            "Wait, I want to waste more 5 minutes",
            snoozeConfirm.extras.getString(Notification.EXTRA_TITLE)
        )
        assertTrue(
            snoozeConfirm.extras.getString(Notification.EXTRA_TEXT).orEmpty()
                .contains("Snoozed for 5 minutes")
        )
    }

    @Test
    fun `social media reminder scheduler creates single alarm and cancels on stop`() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)

        val insta = LiveTimerSessionEntity(
            id = "alarm-1",
            activityType = ActivityType.INSTAGRAM.storageKey,
            sessionStartTimestamp = 1_000_000L,
            activeSegmentStartTimestamp = 1_000_000L,
            pauseTimestamp = null,
            accumulatedActiveMillis = 0L,
            status = TimerStatus.RUNNING.storageKey,
            updatedAt = 1_000_000L,
            notificationVisible = true
        )

        SocialMediaReminderScheduler.scheduleNextWarning(context, insta)
        assertEquals(1, shadowAlarm.scheduledAlarms.size)

        // Scheduling again replaces the existing alarm (no duplicate alarm)
        SocialMediaReminderScheduler.scheduleNextWarning(context, insta)
        assertEquals(1, shadowAlarm.scheduledAlarms.size)

        // Cancelling removes the alarm completely
        SocialMediaReminderScheduler.cancelForActivity(context, ActivityType.INSTAGRAM)
        assertEquals(0, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun `snooze receiver keeps timer running and reschedules next alarm`() = runBlocking {
        val singletonDb = AppDatabase.getInstance(context)
        val singletonCoordinator = LiveTimerCoordinator.fromContext(context)
        singletonCoordinator.clearAllLiveSessions()
        SocialMediaReminderScheduler.cancelAll(context)

        val insta = singletonCoordinator.startNewSession(
            activityType = ActivityType.INSTAGRAM,
            nowMillis = System.currentTimeMillis() - 300_000L
        ).activeSession!!

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)

        SocialMediaReminderReceiver().onReceive(
            context,
            Intent(context, SocialMediaReminderReceiver::class.java).apply {
                action = SocialMediaReminderScheduler.ACTION_SNOOZE_5_MIN
                putExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID, insta.id)
                putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_TYPE, ActivityType.INSTAGRAM.storageKey)
            }
        )

        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline && shadowAlarm.scheduledAlarms.isEmpty()) {
            kotlinx.coroutines.delay(40L)
        }

        // Timer stays RUNNING unchanged and one fresh 5-minute alarm is scheduled
        val afterSnooze = singletonDb.liveTimerSessionDao().getById(insta.id)!!
        assertEquals(TimerStatus.RUNNING, afterSnooze.statusEnum())
        assertNotNull(afterSnooze.nextReminderAtMillis)
        assertEquals(1, shadowAlarm.scheduledAlarms.size)

        SocialMediaReminderScheduler.cancelAll(context)
        singletonCoordinator.clearAllLiveSessions()
    }

    @Test
    fun `notification action receiver pauses to saved session and resumes as new session`() = runBlocking {
        val singletonDb = AppDatabase.getInstance(context)
        val singletonCoordinator = LiveTimerCoordinator.fromContext(context)
        singletonCoordinator.clearAllLiveSessions()
        singletonDb.sessionDao().deleteAllSessions()

        val created = singletonCoordinator.startNewSession(
            activityType = ActivityType.STUDY,
            nowMillis = System.currentTimeMillis() - 120_000L
        ).activeSession!!

        val receiver = LiveTimerActionReceiver()
        receiver.onReceive(
            context,
            Intent(context, LiveTimerActionReceiver::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_PAUSE
                putExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID, created.id)
                putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_TYPE, ActivityType.STUDY.storageKey)
            }
        )
        waitForStatus(singletonDb, created.id, TimerStatus.COMPLETED)

        val savedAfterPause = singletonDb.sessionDao().getAllSessionsOnce()
        assertEquals(1, savedAfterPause.size)
        assertTrue(savedAfterPause.single().durationMinutes >= 2)

        receiver.onReceive(
            context,
            Intent(context, LiveTimerActionReceiver::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_RESUME
                putExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID, created.id)
                putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_TYPE, ActivityType.STUDY.storageKey)
            }
        )

        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline && singletonDb.liveTimerSessionDao().getRunningSessionsOnce().isEmpty()) {
            kotlinx.coroutines.delay(40L)
        }
        val resumed = singletonDb.liveTimerSessionDao().getRunningSessionsOnce().single()
        assertNotEquals(created.id, resumed.id)
        assertEquals(ActivityType.STUDY, resumed.activityEnum())
        assertEquals(0L, resumed.accumulatedActiveMillis)

        SocialMediaReminderScheduler.cancelAll(context)
        singletonCoordinator.clearAllLiveSessions()
        singletonDb.sessionDao().deleteAllSessions()
    }

    @Test
    fun `dynamic unallocated time matches 18-00 example with 12h allocated`() {
        val day = LocalDay(2026, 12, 27)
        val nowMs = day.toEpochMillis(18, 0, utcZone)
        val (s1, e1, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(0, 0), TimeOfDay(7, 0), utcZone)
        val (s2, e2, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(8, 0), TimeOfDay(13, 0), utcZone)
        val (sFuture, eFuture, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(19, 0), TimeOfDay(21, 0), utcZone)

        val sessions = listOf(
            SessionEntity("sleep", ActivityType.SLEEP.storageKey, s1, e1, 420, s1, s1),
            SessionEntity("study", ActivityType.STUDY.storageKey, s2, e2, 300, s2, s2),
            SessionEntity("future", ActivityType.VIDEO_GAMES.storageKey, sFuture, eFuture, 120, sFuture, sFuture)
        )

        val summary = TimeCalculationEngine.computeDailySummary(
            day = day,
            allSessions = sessions,
            openLiveSessions = emptyList(),
            nowMillis = nowMs,
            timeZone = utcZone
        )

        assertTrue(summary.isCurrentDay)
        assertEquals(1080, summary.elapsedMinutesToday)
        assertEquals(720, summary.allocatedMinutesTillNow)
        assertEquals(360, summary.unallocatedMinutes)
        assertEquals(360, summary.timeLeftTodayMinutes)
        assertEquals("6h 00m", TimeCalculationEngine.formatHoursMinutesPadded(summary.unallocatedMinutes))
        assertEquals("6h 00m", TimeCalculationEngine.formatHoursMinutesPadded(summary.timeLeftTodayMinutes))
    }

    @Test
    fun `dynamic unallocated time counts active live timer and excludes paused time`() {
        val day = LocalDay(2026, 12, 27)
        val nowMs = day.toEpochMillis(10, 0, utcZone)

        val runningLive = LiveTimerSessionEntity(
            id = "live-run",
            activityType = ActivityType.STUDY.storageKey,
            sessionStartTimestamp = day.toEpochMillis(8, 0, utcZone),
            activeSegmentStartTimestamp = day.toEpochMillis(9, 30, utcZone),
            pauseTimestamp = null,
            accumulatedActiveMillis = 45L * 60_000L,
            status = TimerStatus.RUNNING.storageKey,
            accumulatedByDaySerialized = "${day.isoString}:${45L * 60_000L}",
            updatedAt = nowMs
        )
        val completedLive = LiveTimerSessionEntity(
            id = "live-done",
            activityType = ActivityType.YOUTUBE.storageKey,
            sessionStartTimestamp = day.toEpochMillis(6, 0, utcZone),
            activeSegmentStartTimestamp = null,
            pauseTimestamp = day.toEpochMillis(6, 20, utcZone),
            accumulatedActiveMillis = 20L * 60_000L,
            status = TimerStatus.COMPLETED.storageKey,
            stopReason = LiveTimerSessionEntity.STOP_REASON_PAUSED,
            updatedAt = day.toEpochMillis(6, 20, utcZone)
        )

        val summary = TimeCalculationEngine.computeDailySummary(
            day = day,
            allSessions = emptyList(),
            openLiveSessions = listOf(runningLive, completedLive),
            nowMillis = nowMs,
            timeZone = utcZone
        )

        // Completed live record is already saved into `sessions` so it returns 0L here (zero double count)
        assertEquals(75, summary.liveActiveMinutesToday) // 45 + 30
        assertEquals(75, summary.allocatedMinutesTillNow)
        assertEquals(525, summary.unallocatedMinutes)
        assertEquals(840, summary.timeLeftTodayMinutes)
    }

    @Test
    fun `midnight crossing splits live active time across days without double counting`() {
        val day1 = LocalDay(2026, 12, 26)
        val day2 = LocalDay(2026, 12, 27)
        val startMs = day1.toEpochMillis(23, 30, utcZone)
        val nowMs = day2.toEpochMillis(1, 0, utcZone)

        val crossMidnightLive = LiveTimerSessionEntity(
            id = "live-midnight",
            activityType = ActivityType.STUDY.storageKey,
            sessionStartTimestamp = startMs,
            activeSegmentStartTimestamp = startMs,
            pauseTimestamp = null,
            accumulatedActiveMillis = 0L,
            status = TimerStatus.RUNNING.storageKey,
            accumulatedByDaySerialized = "",
            updatedAt = startMs
        )

        assertEquals(30L * 60_000L, crossMidnightLive.activeMillisForDay(day1, nowMs, utcZone))
        assertEquals(60L * 60_000L, crossMidnightLive.activeMillisForDay(day2, nowMs, utcZone))

        val day2Summary = TimeCalculationEngine.computeDailySummary(
            day = day2,
            allSessions = emptyList(),
            openLiveSessions = listOf(crossMidnightLive),
            nowMillis = nowMs,
            timeZone = utcZone
        )
        assertTrue(day2Summary.isCurrentDay)
        assertEquals(60, day2Summary.elapsedMinutesToday)
        assertEquals(60, day2Summary.liveActiveMinutesToday)
        assertEquals(0, day2Summary.unallocatedMinutes)
        assertEquals(1380, day2Summary.timeLeftTodayMinutes)
    }

    private fun inflateCustomNotification(notification: Notification): ViewGroup {
        @Suppress("DEPRECATION")
        val rv = notification.contentView
        assertNotNull("Expected custom contentView RemoteViews", rv)
        val parent = FrameLayout(context)
        return rv!!.apply(context, parent) as ViewGroup
    }

    private fun assertNoTimeOrDurationText(root: View) {
        val texts = mutableListOf<String>()
        collectVisibleTexts(root, texts)
        val digitsRegex = Regex("""\d+:\d+|\d+[hms]""")
        for (text in texts) {
            assertFalse(
                "Notification must NOT contain time/duration text, found: '$text'",
                digitsRegex.containsMatchIn(text)
            )
        }
    }

    private fun collectVisibleTexts(view: View, out: MutableList<String>) {
        if (view.visibility != View.VISIBLE) return
        if (view is TextView && view.text.isNotBlank()) {
            out += view.text.toString()
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                collectVisibleTexts(view.getChildAt(i), out)
            }
        }
    }

    private suspend fun waitForStatus(db: AppDatabase, id: String, expected: TimerStatus) {
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            val current = db.liveTimerSessionDao().getById(id)?.statusEnum()
            if (current == expected) return
            kotlinx.coroutines.delay(50L)
        }
        val finalStatus = db.liveTimerSessionDao().getById(id)?.statusEnum()
        assertEquals("Timed out waiting for status $expected", expected, finalStatus)
    }
}
