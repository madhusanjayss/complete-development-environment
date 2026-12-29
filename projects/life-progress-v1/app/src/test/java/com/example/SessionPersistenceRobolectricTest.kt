package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.SessionEntity
import com.example.domain.BackupSerializer
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.LocalDay
import com.example.model.ThemePreference
import com.example.model.TimeFormatPreference
import com.example.model.TimeOfDay
import com.example.model.WeekStartDay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SessionPersistenceRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name matches Life Progress`() {
        assertEquals("Life Progress", context.getString(R.string.app_name))
    }

    @Test
    fun `room dao inserts edits and deletes sessions reliably`() = runTest {
        val dao = database.sessionDao()
        val day = LocalDay(2026, 11, 26)
        val (s1, e1, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(3, 0), TimeOfDay(5, 0))
        val session = SessionEntity(
            id = "sess-1",
            activityType = ActivityType.STUDY.storageKey,
            startDateTime = s1,
            endDateTime = e1,
            durationMinutes = 120,
            createdAt = s1,
            updatedAt = s1
        )

        dao.insertSession(session)
        assertEquals(1, dao.observeAllSessions().first().size)

        // Edit duration to 3 hours
        val (s2, e2, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(3, 0), TimeOfDay(6, 0))
        dao.updateSession(session.copy(startDateTime = s2, endDateTime = e2, durationMinutes = 180))
        val updated = dao.observeAllSessions().first().single()
        assertEquals(180, updated.durationMinutes)

        // Delete session
        dao.deleteSessionById("sess-1")
        assertTrue(dao.observeAllSessions().first().isEmpty())
    }

    @Test
    fun `json and csv backup export and restore preserve all sessions and settings`() {
        val day = LocalDay(2026, 11, 26)
        val (s1, e1, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(9, 0), TimeOfDay(11, 30))
        val (s2, e2, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(22, 0), TimeOfDay(4, 0))

        val originalSessions = listOf(
            SessionEntity("id-a", ActivityType.STUDY.storageKey, s1, e1, 150, s1, s1),
            SessionEntity("id-b", ActivityType.SLEEP.storageKey, s2, e2, 360, s2, s2)
        )
        val originalSettings = AppSettings(
            theme = ThemePreference.DARK,
            timeFormat = TimeFormatPreference.HOUR_24,
            weekStartDay = WeekStartDay.SUNDAY
        )

        val json = BackupSerializer.exportToJson(originalSessions, originalSettings)
        val restoredJson = BackupSerializer.parseBackup(json).getOrThrow()
        assertEquals(2, restoredJson.sessions.size)
        assertEquals(150, restoredJson.sessions[0].durationMinutes)
        assertEquals(360, restoredJson.sessions[1].durationMinutes)
        assertEquals(ThemePreference.DARK, restoredJson.settings?.theme)
        assertEquals(TimeFormatPreference.HOUR_24, restoredJson.settings?.timeFormat)
        assertEquals(WeekStartDay.SUNDAY, restoredJson.settings?.weekStartDay)

        val csv = BackupSerializer.exportToCsv(originalSessions, originalSettings)
        val restoredCsv = BackupSerializer.parseBackup(csv).getOrThrow()
        assertEquals(2, restoredCsv.sessions.size)
        assertEquals("STUDY", restoredCsv.sessions[0].activityType)
        assertEquals("SLEEP", restoredCsv.sessions[1].activityType)
    }
}
