package com.example

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.SettingsDataStore
import com.example.model.ActivityType
import com.example.timer.LiveTimerNotificationHelper
import com.example.timer.LiveTimerService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveTimerServiceAndMigrationRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LiveTimerService.isRunning = false
    }

    @Test
    fun `notification displays activity name and Flow State with single dynamic Pause-Resume action and NO duration`() {
        val running = LiveTimerNotificationHelper.buildOngoingNotification(
            context = context,
            activityDisplayName = "Study",
            isPaused = false
        )

        val runningExtras = running.extras
        val runningTitle = runningExtras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val runningText = runningExtras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val runningSubText = runningExtras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        assertEquals("Study", runningTitle)
        assertTrue(runningText.contains("Flow State"))
        assertFalse(runningExtras.getBoolean(NotificationCompat.EXTRA_SHOW_CHRONOMETER, false))
        assertFalse(runningExtras.getBoolean(Notification.EXTRA_SHOW_WHEN, true))
        assertEquals(0, running.flags and Notification.FLAG_AUTO_CANCEL)
        assertTrue((running.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertEquals(1, running.actions.size)
        assertEquals("Pause", running.actions[0].title.toString())

        // Verify NO elapsed duration / timestamp digits appear anywhere in visible notification copy
        val runningCombined = "$runningTitle | $runningText | $runningSubText | ${running.actions[0].title}"
        assertFalse("Notification must not contain digits/duration: $runningCombined", runningCombined.any { it.isDigit() })

        // Verify channel configuration
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = nm.getNotificationChannel(LiveTimerNotificationHelper.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)

        // Now verify PAUSED state swaps the single action to Resume while preserving activity name & Flow State
        val paused = LiveTimerNotificationHelper.buildOngoingNotification(
            context = context,
            activityDisplayName = "Study",
            isPaused = true
        )
        val pausedExtras = paused.extras
        val pausedTitle = pausedExtras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val pausedText = pausedExtras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val pausedSubText = pausedExtras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        assertEquals("Study", pausedTitle)
        assertTrue(pausedText.contains("Flow State"))
        assertEquals(1, paused.actions.size)
        assertEquals("Resume", paused.actions[0].title.toString())
        val pausedCombined = "$pausedTitle | $pausedText | $pausedSubText | ${paused.actions[0].title}"
        assertFalse("Notification must not contain digits/duration: $pausedCombined", pausedCombined.any { it.isDigit() })
    }

    @Test
    fun `settings data store persists timer pause resume state across instances`() = runTest {
        val ds1 = SettingsDataStore(context)
        ds1.clearActiveTimer()

        val startMs = 1_760_000_000_000L
        ds1.startActiveTimer(ActivityType.STUDY, startMs)
        val started = ds1.getActiveTimerOnce()
        assertNotNull(started)
        assertEquals(ActivityType.STUDY, started!!.activityType)
        assertFalse(started.isPaused)

        val paused = ds1.pauseActiveTimer(startMs + 15 * 60_000L)
        assertNotNull(paused)
        assertTrue(paused!!.isPaused)
        assertEquals(15 * 60_000L, paused.accumulatedActiveMillis)

        // Simulate process death recovery via a fresh SettingsDataStore wrapper
        val ds2 = SettingsDataStore(context)
        val recoveredPaused = ds2.activeTimerFlow.first()
        assertNotNull(recoveredPaused)
        assertTrue(recoveredPaused!!.isPaused)
        assertEquals(15 * 60_000L, recoveredPaused.elapsedActiveMillis(startMs + 45 * 60_000L))

        val resumed = ds2.resumeActiveTimer(startMs + 45 * 60_000L)
        assertNotNull(resumed)
        assertFalse(resumed!!.isPaused)
        assertEquals(25 * 60_000L, resumed.elapsedActiveMillis(startMs + 55 * 60_000L))

        ds2.clearActiveTimer()
        assertNull(ds2.getActiveTimerOnce())
    }

    private suspend fun waitUntil(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            Thread.sleep(25L)
        }
        assertTrue("Condition was not met within ${timeoutMs}ms", predicate())
    }

    @Test
    fun `live timer service handles start pause resume task removal and duplicate sync`() = runTest {
        val store = SettingsDataStore(context)
        store.clearActiveTimer()
        val startMs = System.currentTimeMillis() - 60_000L
        store.startActiveTimer(ActivityType.STUDY, startMs)

        val controller = Robolectric.buildService(
            LiveTimerService::class.java,
            Intent(context, LiveTimerService::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_START_OR_SYNC
                putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_NAME, "Study")
                putExtra(LiveTimerNotificationHelper.EXTRA_IS_PAUSED, false)
            }
        ).create().startCommand(0, 1)

        val service = controller.get()
        assertTrue(LiveTimerService.isRunning)

        val fgNotification = requireNotNull(shadowOf(service).lastForegroundNotification)
        val initialActions = requireNotNull(fgNotification.actions)
        assertEquals(1, initialActions.size)
        assertEquals("Pause", initialActions[0].title.toString())

        // Duplicate sync call while running must succeed without spawning a second service
        assertTrue(LiveTimerService.syncWithTimerState(context, store.getActiveTimerOnce(), "Study"))

        // Swiping app away from Recents must NOT stop the running foreground service
        service.onTaskRemoved(Intent(context, MainActivity::class.java))
        assertFalse(shadowOf(service).isStoppedBySelf)

        // Dispatch ACTION_PAUSE and verify persisted timer pauses
        service.onStartCommand(
            Intent(context, LiveTimerService::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_PAUSE
                putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_NAME, "Study")
                putExtra(LiveTimerNotificationHelper.EXTRA_IS_PAUSED, true)
            },
            0,
            2
        )
        waitUntil { store.getActiveTimerOnce()?.isPaused == true }

        // Dispatch ACTION_RESUME and verify persisted timer resumes
        service.onStartCommand(
            Intent(context, LiveTimerService::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_RESUME
                putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_NAME, "Study")
                putExtra(LiveTimerNotificationHelper.EXTRA_IS_PAUSED, false)
            },
            0,
            3
        )
        waitUntil { store.getActiveTimerOnce()?.isPaused == false }

        // Stop service cleanly
        LiveTimerService.stop(context)
        assertFalse(LiveTimerService.isRunning)
        controller.destroy()
        store.clearActiveTimer()
    }

    @Test
    fun `live timer service START_STICKY null intent stops cleanly when no timer persisted`() = runTest {
        val store = SettingsDataStore(context)
        store.clearActiveTimer()

        val controller = Robolectric.buildService(LiveTimerService::class.java).create()
        val service = controller.get()
        service.onStartCommand(null, 0, 1)

        waitUntil { shadowOf(service).isStoppedBySelf }
        assertFalse(LiveTimerService.isRunning)
        controller.destroy()
    }

    @Test
    fun `room migration 5 to 6 preserves historical sessions and defaults active_segments`() {
        val dbName = "migration_5_6_test.db"
        context.deleteDatabase(dbName)

        // Build a v5 SQLite database with one historical session row (no active_segments column)
        val callback = object : SupportSQLiteOpenHelper.Callback(5) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sessions` (
                        `id` TEXT NOT NULL,
                        `activity_type` TEXT NOT NULL,
                        `start_datetime` INTEGER NOT NULL,
                        `end_datetime` INTEGER NOT NULL,
                        `duration_minutes` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        `concentration_level` TEXT NOT NULL DEFAULT 'normal',
                        `concentration_multiplier` REAL NOT NULL DEFAULT 1.0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sessions_start_datetime` ON `sessions` (`start_datetime`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sessions_activity_type` ON `sessions` (`activity_type`)")
                db.execSQL(
                    """
                    INSERT INTO `sessions`
                    (`id`, `activity_type`, `start_datetime`, `end_datetime`, `duration_minutes`, `created_at`, `updated_at`, `concentration_level`, `concentration_multiplier`)
                    VALUES ('legacy-1', 'STUDY', 1760000000000, 1760003600000, 60, 1760000000000, 1760003600000, 'high', 1.25)
                    """.trimIndent()
                )
                // Create remaining v5 tables by applying migrations 1->2, 2->3, 3->4, 4->5 cleanly
                AppDatabase.MIGRATION_1_2.migrate(db)
                // Add only the non-session columns from 2->3, 3->4, 4->5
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
                AppDatabase.MIGRATION_3_4.migrate(db)
                AppDatabase.MIGRATION_4_5.migrate(db)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()

        // Re-open using Room with MIGRATION_5_6 (validates schema & preserves data!)
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6
            )
            .allowMainThreadQueries()
            .build()

        runTest {
            val rows = migratedDb.sessionDao().getAllSessionsOnce()
            assertEquals(1, rows.size)
            val legacy = rows.single()
            assertEquals("legacy-1", legacy.id)
            assertEquals("STUDY", legacy.activityType)
            assertEquals(60, legacy.durationMinutes)
            assertEquals("high", legacy.concentrationLevel)
            assertEquals(1.25, legacy.concentrationMultiplier, 0.001)
            assertEquals("", legacy.activeSegments)
            assertEquals(
                listOf(1760000000000L to 1760003600000L),
                legacy.activeIntervalsMillis()
            )
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `room migrations 1 through 6 execute sequentially without data loss`() {
        val dbName = "migration_1_6_test.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sessions` (
                        `id` TEXT NOT NULL,
                        `activity_type` TEXT NOT NULL,
                        `start_datetime` INTEGER NOT NULL,
                        `end_datetime` INTEGER NOT NULL,
                        `duration_minutes` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sessions_start_datetime` ON `sessions` (`start_datetime`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sessions_activity_type` ON `sessions` (`activity_type`)")
                db.execSQL(
                    """
                    INSERT INTO `sessions`
                    (`id`, `activity_type`, `start_datetime`, `end_datetime`, `duration_minutes`, `created_at`, `updated_at`)
                    VALUES ('v1-row', 'SLEEP', 1759990000000, 1760011600000, 360, 1759990000000, 1760011600000)
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6
            )
            .allowMainThreadQueries()
            .build()

        runTest {
            val rows = migratedDb.sessionDao().getAllSessionsOnce()
            assertEquals(1, rows.size)
            assertEquals("v1-row", rows.single().id)
            assertEquals("normal", rows.single().concentrationLevel)
            assertEquals("", rows.single().activeSegments)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
