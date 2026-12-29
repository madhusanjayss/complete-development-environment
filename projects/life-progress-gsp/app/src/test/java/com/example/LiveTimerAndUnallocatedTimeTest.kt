package com.example

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.ViewFlipper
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
import com.example.model.ActivityType
import com.example.model.LocalDay
import com.example.model.TimeOfDay
import com.example.model.TimerStatus
import com.example.timer.LiveTimerActionReceiver
import com.example.timer.LiveTimerCoordinator
import com.example.timer.LiveTimerNotificationHelper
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
            timeZoneProvider = { utcZone }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `migration 5 to 6 creates live_timer_sessions and preserves existing sessions`() {
        val dbName = "migration_5_6_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Minimal v5 sessions table matching existing schema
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

        // Apply MIGRATION_5_6
        AppDatabase.MIGRATION_5_6.migrate(sqlDb)

        // Existing session row preserved
        sqlDb.query("SELECT id, duration_minutes, concentration_level FROM sessions WHERE id = 'legacy-1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("legacy-1", c.getString(0))
            assertEquals(60, c.getInt(1))
            assertEquals("high", c.getString(2))
        }

        // New live_timer_sessions table exists and accepts inserts
        sqlDb.execSQL(
            """
            INSERT INTO `live_timer_sessions` (
                `id`, `activity_type`, `session_start_timestamp`, `active_segment_start_timestamp`,
                `pause_timestamp`, `accumulated_active_millis`, `status`, `completion_timestamp`,
                `completed_session_id`, `accumulated_by_day`, `updated_at`
            ) VALUES ('live-1', 'study', 2000, 2000, NULL, 0, 'running', NULL, NULL, '', 2000)
            """.trimIndent()
        )
        sqlDb.query("SELECT COUNT(*) FROM live_timer_sessions").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }

        // Required indices exist
        val indexNames = mutableSetOf<String>()
        sqlDb.query("PRAGMA index_list('live_timer_sessions')").use { c ->
            while (c.moveToNext()) {
                indexNames += c.getString(1)
            }
        }
        assertTrue(indexNames.contains("index_live_timer_sessions_status"))
        assertTrue(indexNames.contains("index_live_timer_sessions_session_start_timestamp"))

        sqlDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `start pause resume preserves exact session id and accumulated duration`() = runTest {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(9, 0, utcZone)
        val started = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t0)
        assertTrue(started.createdNewSession)
        val studyId = started.activeSession!!.id

        // Pause after 25 minutes
        val t1 = t0 + 25L * 60_000L
        val paused = coordinator.pauseSession(studyId, nowMillis = t1)!!
        assertEquals(studyId, paused.id)
        assertEquals(TimerStatus.PAUSED, paused.statusEnum())
        assertEquals(25L * 60_000L, paused.accumulatedActiveMillis)
        assertNull(paused.activeSegmentStartTimestamp)
        assertEquals(t1, paused.pauseTimestamp)

        // Stay paused for 40 minutes (must NOT be counted)
        val t2 = t1 + 40L * 60_000L
        val resumed = coordinator.resumeSession(studyId, nowMillis = t2)!!
        assertEquals(studyId, resumed.id)
        assertEquals(TimerStatus.RUNNING, resumed.statusEnum())
        assertEquals(25L * 60_000L, resumed.accumulatedActiveMillis)
        assertEquals(t2, resumed.activeSegmentStartTimestamp)
        assertNull(resumed.pauseTimestamp)

        // Check elapsed after another 10 minutes = 35 minutes total (not 75!)
        val t3 = t2 + 10L * 60_000L
        assertEquals(35L * 60_000L, resumed.toActiveSessionTimer().elapsedActiveMillis(t3))
    }

    @Test
    fun `starting another activity pauses running session and preserves paused sessions`() = runTest {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(10, 0, utcZone)
        val study = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t0).activeSession!!

        // Pause Study after 15 minutes
        val t1 = t0 + 15L * 60_000L
        coordinator.pauseSession(study.id, nowMillis = t1)

        // Start Instagram (new session UUID; Study preserved as PAUSED)
        val t2 = t1 + 5L * 60_000L
        val instaRes = coordinator.startNewSession(ActivityType.INSTAGRAM, nowMillis = t2)
        assertTrue(instaRes.createdNewSession)
        val insta = instaRes.activeSession!!
        assertNotEquals(study.id, insta.id)
        assertEquals(TimerStatus.RUNNING, insta.statusEnum())

        val openAfterInsta = coordinator.getOpenSessionsOnce()
        assertEquals(2, openAfterInsta.size)
        val storedStudy = database.liveTimerSessionDao().getById(study.id)!!
        assertEquals(TimerStatus.PAUSED, storedStudy.statusEnum())
        assertEquals(15L * 60_000L, storedStudy.accumulatedActiveMillis)

        // Start YouTube while Instagram is still RUNNING -> Instagram safely auto-paused
        val t3 = t2 + 20L * 60_000L
        val youtubeRes = coordinator.startNewSession(ActivityType.YOUTUBE, nowMillis = t3)
        assertTrue(youtubeRes.createdNewSession)
        assertEquals(1, youtubeRes.pausedPreviousSessions.size)
        assertEquals(insta.id, youtubeRes.pausedPreviousSessions.single().id)

        val runningCount = coordinator.getOpenSessionsOnce().count { it.statusEnum() == TimerStatus.RUNNING }
        assertEquals(1, runningCount)

        val storedInsta = database.liveTimerSessionDao().getById(insta.id)!!
        assertEquals(TimerStatus.PAUSED, storedInsta.statusEnum())
        assertEquals(20L * 60_000L, storedInsta.accumulatedActiveMillis)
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
    fun `completing live session links recorded session id and timestamp`() = runTest {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(12, 0, utcZone)
        val live = coordinator.startNewSession(ActivityType.STUDY, nowMillis = t0).activeSession!!
        val t1 = t0 + 45L * 60_000L
        val (_, elapsed) = coordinator.snapshotSessionForCompletion(live.id, nowMillis = t1)!!
        assertEquals(45L * 60_000L, elapsed)

        coordinator.markSessionCompleted(
            sessionId = live.id,
            completedSessionId = "recorded-session-99",
            finalAccumulatedMillis = elapsed,
            completionMillis = t1
        )

        val completed = database.liveTimerSessionDao().getById(live.id)!!
        assertEquals(TimerStatus.COMPLETED, completed.statusEnum())
        assertEquals(t1, completed.completionTimestamp)
        assertEquals("recorded-session-99", completed.completedSessionId)
        assertEquals(45L * 60_000L, completed.accumulatedActiveMillis)
        assertNull(coordinator.getCurrentActiveEntity())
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
    fun `notification displays only activity name Flow State and single Pause or Resume button`() {
        val runningEntity = LiveTimerSessionEntity(
            id = "notif-1",
            activityType = ActivityType.STUDY.storageKey,
            sessionStartTimestamp = 1_000_000L,
            activeSegmentStartTimestamp = 1_000_000L,
            pauseTimestamp = null,
            accumulatedActiveMillis = 120_000L,
            status = TimerStatus.RUNNING.storageKey,
            completionTimestamp = null,
            completedSessionId = null,
            accumulatedByDaySerialized = "",
            updatedAt = 1_000_000L
        )

        val runningNotif = LiveTimerNotificationHelper.buildNotification(
            context = context,
            session = runningEntity,
            activityDisplayName = "Study"
        )
        assertTrue((runningNotif.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertFalse(runningNotif.extras.getBoolean(Notification.EXTRA_SHOW_WHEN, true))
        assertFalse(runningNotif.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, true))
        assertTrue(runningNotif.actions.isNullOrEmpty())

        val runningRoot = inflateCustomNotification(runningNotif)
        assertEquals("Study", runningRoot.findViewById<TextView>(R.id.timer_activity_name).text.toString())
        assertEquals(View.VISIBLE, runningRoot.findViewById<ViewFlipper>(R.id.flow_state_flipper).visibility)
        assertEquals(View.GONE, runningRoot.findViewById<TextView>(R.id.flow_state_static).visibility)
        assertEquals("Pause", runningRoot.findViewById<TextView>(R.id.timer_action_button).text.toString())
        assertNoTimeOrDurationText(runningRoot)

        // Paused state stops animation immediately (hides ViewFlipper, shows static label, switches to Resume)
        val pausedEntity = runningEntity.copy(
            activeSegmentStartTimestamp = null,
            pauseTimestamp = 1_120_000L,
            status = TimerStatus.PAUSED.storageKey
        )
        val pausedNotif = LiveTimerNotificationHelper.buildNotification(
            context = context,
            session = pausedEntity,
            activityDisplayName = "Study"
        )
        val pausedRoot = inflateCustomNotification(pausedNotif)
        assertEquals("Study", pausedRoot.findViewById<TextView>(R.id.timer_activity_name).text.toString())
        assertEquals(View.GONE, pausedRoot.findViewById<ViewFlipper>(R.id.flow_state_flipper).visibility)
        assertEquals(View.VISIBLE, pausedRoot.findViewById<TextView>(R.id.flow_state_static).visibility)
        assertEquals("Flow State", pausedRoot.findViewById<TextView>(R.id.flow_state_static).text.toString())
        assertEquals("Resume", pausedRoot.findViewById<TextView>(R.id.timer_action_button).text.toString())
        assertNoTimeOrDurationText(pausedRoot)
    }

    @Test
    fun `notification action receiver toggles running and paused state in database`() = runBlocking {
        val singletonDb = AppDatabase.getInstance(context)
        val singletonCoordinator = LiveTimerCoordinator.fromContext(context)
        singletonCoordinator.clearAllLiveSessions()

        val created = singletonCoordinator.startNewSession(
            activityType = ActivityType.STUDY,
            nowMillis = System.currentTimeMillis() - 60_000L
        ).activeSession!!
        assertEquals(TimerStatus.RUNNING, created.statusEnum())

        val receiver = LiveTimerActionReceiver()
        receiver.onReceive(
            context,
            Intent(context, LiveTimerActionReceiver::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_PAUSE
                putExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID, created.id)
            }
        )
        waitForStatus(singletonDb, created.id, TimerStatus.PAUSED)

        val afterPause = singletonDb.liveTimerSessionDao().getById(created.id)!!
        assertEquals(TimerStatus.PAUSED, afterPause.statusEnum())
        assertTrue(afterPause.accumulatedActiveMillis >= 59_000L)

        receiver.onReceive(
            context,
            Intent(context, LiveTimerActionReceiver::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_RESUME
                putExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID, created.id)
            }
        )
        waitForStatus(singletonDb, created.id, TimerStatus.RUNNING)

        val afterResume = singletonDb.liveTimerSessionDao().getById(created.id)!!
        assertEquals(TimerStatus.RUNNING, afterResume.statusEnum())
        assertNotNull(afterResume.activeSegmentStartTimestamp)

        singletonCoordinator.clearAllLiveSessions()
    }

    @Test
    fun `dynamic unallocated time matches 18-00 example with 12h allocated`() {
        val day = LocalDay(2026, 12, 27)
        val nowMs = day.toEpochMillis(18, 0, utcZone) // 18:00 -> 1080 elapsed, 360 left
        val (s1, e1, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(0, 0), TimeOfDay(7, 0), utcZone)
        val (s2, e2, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(8, 0), TimeOfDay(13, 0), utcZone)
        // Future session (must NOT count toward allocated till now)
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
        val nowMs = day.toEpochMillis(10, 0, utcZone) // 600 min elapsed

        val runningLive = LiveTimerSessionEntity(
            id = "live-run",
            activityType = ActivityType.STUDY.storageKey,
            sessionStartTimestamp = day.toEpochMillis(8, 0, utcZone),
            activeSegmentStartTimestamp = day.toEpochMillis(9, 30, utcZone), // 30m running now
            pauseTimestamp = null,
            accumulatedActiveMillis = 45L * 60_000L, // 45m prior active
            status = TimerStatus.RUNNING.storageKey,
            completionTimestamp = null,
            completedSessionId = null,
            accumulatedByDaySerialized = "${day.isoString}=${45L * 60_000L}",
            updatedAt = nowMs
        )
        val pausedLive = LiveTimerSessionEntity(
            id = "live-pause",
            activityType = ActivityType.YOUTUBE.storageKey,
            sessionStartTimestamp = day.toEpochMillis(6, 0, utcZone),
            activeSegmentStartTimestamp = null,
            pauseTimestamp = day.toEpochMillis(6, 20, utcZone),
            accumulatedActiveMillis = 20L * 60_000L, // paused for hours; only 20m counts
            status = TimerStatus.PAUSED.storageKey,
            completionTimestamp = null,
            completedSessionId = null,
            accumulatedByDaySerialized = "${day.isoString}=${20L * 60_000L}",
            updatedAt = day.toEpochMillis(6, 20, utcZone)
        )

        val summary = TimeCalculationEngine.computeDailySummary(
            day = day,
            allSessions = emptyList(),
            openLiveSessions = listOf(runningLive, pausedLive),
            nowMillis = nowMs,
            timeZone = utcZone
        )

        assertEquals(95, summary.liveActiveMinutesToday) // 45 + 30 + 20
        assertEquals(95, summary.allocatedMinutesTillNow)
        assertEquals(505, summary.unallocatedMinutes) // 600 - 95
        assertEquals(840, summary.timeLeftTodayMinutes) // 1440 - 600
    }

    @Test
    fun `midnight crossing splits live active time across days without double counting`() {
        val day1 = LocalDay(2026, 12, 26)
        val day2 = LocalDay(2026, 12, 27)
        val startMs = day1.toEpochMillis(23, 30, utcZone) // 30m on day1
        val nowMs = day2.toEpochMillis(1, 0, utcZone)    // 60m on day2

        val crossMidnightLive = LiveTimerSessionEntity(
            id = "live-midnight",
            activityType = ActivityType.STUDY.storageKey,
            sessionStartTimestamp = startMs,
            activeSegmentStartTimestamp = startMs,
            pauseTimestamp = null,
            accumulatedActiveMillis = 0L,
            status = TimerStatus.RUNNING.storageKey,
            completionTimestamp = null,
            completedSessionId = null,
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

        // Historical day keeps original 1440 - totalTracked behavior untouched
        val day1Summary = TimeCalculationEngine.computeDailySummary(
            day = day1,
            allSessions = emptyList(),
            openLiveSessions = listOf(crossMidnightLive),
            nowMillis = nowMs,
            timeZone = utcZone
        )
        assertFalse(day1Summary.isCurrentDay)
        assertEquals(1440, day1Summary.unallocatedMinutes)
        assertEquals(0, day1Summary.timeLeftTodayMinutes)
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
