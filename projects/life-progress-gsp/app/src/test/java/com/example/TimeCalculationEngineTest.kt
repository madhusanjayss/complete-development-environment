package com.example

import com.example.data.SessionEntity
import com.example.domain.TimeCalculationEngine
import com.example.model.ActivityType
import com.example.model.LocalDay
import com.example.model.SessionTimerUtils
import com.example.model.SessionValidationResult
import com.example.model.TimeOfDay
import com.example.model.WeekStartDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import java.util.UUID

class TimeCalculationEngineTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun makeSession(
        activity: ActivityType,
        date: LocalDay,
        start: TimeOfDay,
        end: TimeOfDay,
        id: String = UUID.randomUUID().toString()
    ): SessionEntity {
        val (s, e, _) = TimeCalculationEngine.resolveSessionTimestamps(date, start, end, utc)
        val dur = TimeCalculationEngine.calculateDurationMinutes(s, e)
        return SessionEntity(
            id = id,
            activityType = activity.storageKey,
            startDateTime = s,
            endDateTime = e,
            durationMinutes = dur,
            createdAt = s,
            updatedAt = s
        )
    }

    @Test
    fun `three study sessions on same day aggregate to 5 hours accurately`() {
        val day = LocalDay(2026, 11, 26)
        val sessions = listOf(
            makeSession(ActivityType.STUDY, day, TimeOfDay(3, 0), TimeOfDay(5, 0)),   // 2h
            makeSession(ActivityType.STUDY, day, TimeOfDay(5, 30), TimeOfDay(6, 30)), // 1h
            makeSession(ActivityType.STUDY, day, TimeOfDay(19, 0), TimeOfDay(21, 0))  // 2h
        )

        val summary = TimeCalculationEngine.computeDailySummary(day, sessions, utc)
        val studyStat = summary.activityStats[ActivityType.STUDY]!!

        assertEquals(300, studyStat.totalMinutes)
        assertEquals(3, studyStat.sessionCount)
        assertEquals(300, summary.totalStudyMinutes)
        assertEquals(300, summary.totalTrackedMinutes)
        assertEquals(1140, summary.unallocatedMinutes)
        assertEquals((300f / 1440f) * 100f, studyStat.percentageOfDay, 0.01f)
    }

    @Test
    fun `multiple youtube sessions and entertainment totals compute accurately`() {
        val day = LocalDay(2026, 11, 26)
        val sessions = listOf(
            makeSession(ActivityType.YOUTUBE, day, TimeOfDay(12, 0), TimeOfDay(12, 45)),  // 45m
            makeSession(ActivityType.YOUTUBE, day, TimeOfDay(18, 0), TimeOfDay(18, 55)),  // 55m
            makeSession(ActivityType.INSTAGRAM, day, TimeOfDay(13, 0), TimeOfDay(13, 30)),// 30m
            makeSession(ActivityType.VIDEO_GAMES, day, TimeOfDay(20, 0), TimeOfDay(21, 0))// 60m
        )

        val summary = TimeCalculationEngine.computeDailySummary(day, sessions, utc)

        assertEquals(100, summary.activityStats[ActivityType.YOUTUBE]!!.totalMinutes)
        assertEquals(2, summary.activityStats[ActivityType.YOUTUBE]!!.sessionCount)
        assertEquals(190, summary.totalEntertainmentMinutes)
        assertEquals(190, summary.totalTrackedMinutes)
    }

    @Test
    fun `session crossing midnight splits accurately across both calendar days`() {
        val day1 = LocalDay(2026, 11, 26)
        val day2 = LocalDay(2026, 11, 27)
        val sleep = makeSession(ActivityType.SLEEP, day1, TimeOfDay(21, 0), TimeOfDay(3, 0))

        assertEquals(360, sleep.durationMinutes)
        assertTrue(TimeCalculationEngine.sessionCrossesMidnight(sleep, utc))

        val summary1 = TimeCalculationEngine.computeDailySummary(day1, listOf(sleep), utc)
        val summary2 = TimeCalculationEngine.computeDailySummary(day2, listOf(sleep), utc)

        // 21:00 -> 24:00 = 180m on day 1; 00:00 -> 03:00 = 180m on day 2
        assertEquals(180, summary1.totalSleepMinutes)
        assertEquals(180, summary2.totalSleepMinutes)
        assertEquals(1260, summary1.unallocatedMinutes)
        assertEquals(1260, summary2.unallocatedMinutes)
    }

    @Test
    fun `overlapping sessions warn during validation and are never double counted`() {
        val day = LocalDay(2026, 11, 26)
        val existing = listOf(
            makeSession(ActivityType.STUDY, day, TimeOfDay(9, 0), TimeOfDay(11, 0))
        )

        // Overlapping YouTube 10:00 - 12:00
        val validation = TimeCalculationEngine.validateSession(
            activityType = ActivityType.YOUTUBE,
            date = day,
            startTime = TimeOfDay(10, 0),
            endTime = TimeOfDay(12, 0),
            existingSessions = existing,
            timeZone = utc
        )
        assertTrue(validation is SessionValidationResult.Valid)
        val valid = validation as SessionValidationResult.Valid
        assertEquals(1, valid.overlappingSessions.size)
        assertEquals(120, valid.durationMinutes)

        // Exact duplicate Study 09:00 - 11:00 must be rejected
        val duplicateCheck = TimeCalculationEngine.validateSession(
            activityType = ActivityType.STUDY,
            date = day,
            startTime = TimeOfDay(9, 0),
            endTime = TimeOfDay(11, 0),
            existingSessions = existing,
            timeZone = utc
        )
        assertTrue(duplicateCheck is SessionValidationResult.Invalid)

        // Total tracked time for 09:00-11:00 + 10:00-12:00 must be 180m (3h), NOT 240m (4h)
        val combined = existing + makeSession(ActivityType.YOUTUBE, day, TimeOfDay(10, 0), TimeOfDay(12, 0))
        val summary = TimeCalculationEngine.computeDailySummary(day, combined, utc)
        assertEquals(180, summary.totalTrackedMinutes)
        assertEquals(1440 - 180, summary.unallocatedMinutes)
    }

    @Test
    fun `weekly analytics calculates previous week percentage improvement accurately`() {
        // Week of Mon Nov 23 - Sun Nov 29, 2026: 35h study (5h each day)
        // Previous week Mon Nov 16 - Sun Nov 22, 2026: 29h study
        val sessions = mutableListOf<SessionEntity>()
        val thisWeekStart = LocalDay(2026, 11, 23)
        for (i in 0..6) {
            sessions += makeSession(ActivityType.STUDY, thisWeekStart.plusDays(i), TimeOfDay(8, 0), TimeOfDay(13, 0)) // 5h * 7 = 35h
        }
        val prevWeekStart = LocalDay(2026, 11, 16)
        for (i in 0..5) {
            sessions += makeSession(ActivityType.STUDY, prevWeekStart.plusDays(i), TimeOfDay(8, 0), TimeOfDay(12, 0)) // 4h * 6 = 24h
        }
        sessions += makeSession(ActivityType.STUDY, prevWeekStart.plusDays(6), TimeOfDay(8, 0), TimeOfDay(13, 0)) // +5h = 29h

        val weekly = TimeCalculationEngine.computeWeeklyAnalytics(
            anchorDay = LocalDay(2026, 11, 26),
            weekStartDay = WeekStartDay.MONDAY,
            allSessions = sessions,
            today = LocalDay(2026, 11, 29),
            timeZone = utc
        )

        assertEquals(LocalDay(2026, 11, 23), weekly.startDay)
        assertEquals(LocalDay(2026, 11, 29), weekly.endDay)
        assertEquals(35 * 60, weekly.minutesByActivity[ActivityType.STUDY])
        assertEquals(29 * 60, weekly.comparisonWithPreviousWeek.previousStudyMinutes)
        assertTrue(weekly.comparisonWithPreviousWeek.isImprovement)
        // (35 - 29) / 29 * 100 = +20.689%
        assertEquals(20.69f, weekly.comparisonWithPreviousWeek.deltaPercent!!, 0.05f)
    }

    @Test
    fun `monthly and yearly analytics populate heatmaps and best periods accurately`() {
        val sessions = listOf(
            makeSession(ActivityType.STUDY, LocalDay(2026, 11, 5), TimeOfDay(9, 0), TimeOfDay(12, 0)),  // 3h
            makeSession(ActivityType.STUDY, LocalDay(2026, 11, 15), TimeOfDay(9, 0), TimeOfDay(15, 0)), // 6h (best day)
            makeSession(ActivityType.SLEEP, LocalDay(2026, 11, 15), TimeOfDay(0, 0), TimeOfDay(7, 0)),  // 7h
            makeSession(ActivityType.STUDY, LocalDay(2026, 3, 10), TimeOfDay(10, 0), TimeOfDay(12, 0))  // 2h in March
        )

        val monthly = TimeCalculationEngine.computeMonthlyAnalytics(
            year = 2026,
            month = 11,
            weekStartDay = WeekStartDay.MONDAY,
            allSessions = sessions,
            today = LocalDay(2026, 11, 26),
            timeZone = utc
        )
        assertEquals(9 * 60, monthly.minutesByActivity[ActivityType.STUDY])
        assertEquals(LocalDay(2026, 11, 15), monthly.bestDay?.first)
        assertEquals(360, monthly.studyHeatmap[LocalDay(2026, 11, 15)])

        val yearly = TimeCalculationEngine.computeYearlyAnalytics(
            year = 2026,
            allSessions = sessions,
            today = LocalDay(2026, 11, 26),
            timeZone = utc
        )
        assertEquals(11 * 60, yearly.minutesByActivity[ActivityType.STUDY])
        assertEquals(11, yearly.bestStudyMonth?.first)
        assertEquals(3, yearly.lowestStudyMonth?.first)
        assertEquals(3, yearly.activeStudyDays)
        assertFalse(yearly.yearlyStudyHeatmap.isEmpty())
    }

    @Test
    fun `live timer utils format stopwatch and compute consistent duration bounds`() {
        assertEquals("00:00:00", SessionTimerUtils.formatStopwatch(0L))
        assertEquals("00:00:00", SessionTimerUtils.formatStopwatch(-5_000L))
        assertEquals("00:05:09", SessionTimerUtils.formatStopwatch((5 * 60 + 9) * 1000L))
        assertEquals("02:30:45", SessionTimerUtils.formatStopwatch((2 * 3600 + 30 * 60 + 45) * 1000L))

        val startMs = 1_700_000_000_000L

        // Short sub-minute session rounds up to minimum 1 minute
        val (shortEnd, shortDur) = SessionTimerUtils.computeTimerBounds(startMs, startMs + 22_000L)
        assertEquals(1, shortDur)
        assertEquals(startMs + 60_000L, shortEnd)
        assertEquals(shortDur, TimeCalculationEngine.calculateDurationMinutes(startMs, shortEnd))

        // 45m 32s rounds to 46m cleanly
        val (midEnd, midDur) = SessionTimerUtils.computeTimerBounds(startMs, startMs + (45 * 60 + 32) * 1000L)
        assertEquals(46, midDur)
        assertEquals(startMs + 46 * 60_000L, midEnd)
        assertEquals(midDur, TimeCalculationEngine.calculateDurationMinutes(startMs, midEnd))

        // >24h timer caps at 1440m (24h)
        val (capEnd, capDur) = SessionTimerUtils.computeTimerBounds(startMs, startMs + 30L * 3600L * 1000L)
        assertEquals(1440, capDur)
        assertEquals(startMs + 1440L * 60_000L, capEnd)
    }

    @Test
    fun `editable date window restricts adding and modifying to today and yesterday only`() {
        val today = LocalDay(2026, 11, 30)
        val yesterday = LocalDay(2026, 11, 29)
        val twoDaysAgo = LocalDay(2026, 11, 28)
        val tomorrow = LocalDay(2026, 12, 1)

        assertTrue(TimeCalculationEngine.isDateEditable(today, today))
        assertTrue(TimeCalculationEngine.isDateEditable(yesterday, today))
        assertFalse(TimeCalculationEngine.isDateEditable(twoDaysAgo, today))
        assertFalse(TimeCalculationEngine.isDateEditable(tomorrow, today))

        val todaySession = makeSession(ActivityType.STUDY, today, TimeOfDay(9, 0), TimeOfDay(11, 0), id = "s_today")
        val yesterdayOvernight = makeSession(ActivityType.SLEEP, yesterday, TimeOfDay(23, 0), TimeOfDay(6, 0), id = "s_yest")
        val oldSession = makeSession(ActivityType.INSTAGRAM, twoDaysAgo, TimeOfDay(12, 0), TimeOfDay(13, 0), id = "s_old")
        val futureSession = makeSession(ActivityType.STUDY, tomorrow, TimeOfDay(9, 0), TimeOfDay(10, 0), id = "s_future")

        assertTrue(TimeCalculationEngine.isSessionEditable(todaySession, today, utc))
        assertTrue(TimeCalculationEngine.isSessionEditable(yesterdayOvernight, today, utc))
        assertFalse(TimeCalculationEngine.isSessionEditable(oldSession, today, utc))
        assertFalse(TimeCalculationEngine.isSessionEditable(futureSession, today, utc))

        val existing = listOf(todaySession, yesterdayOvernight, oldSession)

        // Adding on today or yesterday is allowed
        val addToday = TimeCalculationEngine.validateSession(
            activityType = ActivityType.STUDY,
            date = today,
            startTime = TimeOfDay(14, 0),
            endTime = TimeOfDay(16, 0),
            existingSessions = existing,
            timeZone = utc,
            enforceEditableDateWindow = true,
            today = today
        )
        assertTrue(addToday is SessionValidationResult.Valid)

        val addYesterday = TimeCalculationEngine.validateSession(
            activityType = ActivityType.STUDY,
            date = yesterday,
            startTime = TimeOfDay(14, 0),
            endTime = TimeOfDay(16, 0),
            existingSessions = existing,
            timeZone = utc,
            enforceEditableDateWindow = true,
            today = today
        )
        assertTrue(addYesterday is SessionValidationResult.Valid)

        // Adding on 2 days ago or tomorrow is rejected
        val addOld = TimeCalculationEngine.validateSession(
            activityType = ActivityType.STUDY,
            date = twoDaysAgo,
            startTime = TimeOfDay(14, 0),
            endTime = TimeOfDay(16, 0),
            existingSessions = existing,
            timeZone = utc,
            enforceEditableDateWindow = true,
            today = today
        )
        assertTrue(addOld is SessionValidationResult.Invalid)

        val addTomorrow = TimeCalculationEngine.validateSession(
            activityType = ActivityType.STUDY,
            date = tomorrow,
            startTime = TimeOfDay(14, 0),
            endTime = TimeOfDay(16, 0),
            existingSessions = existing,
            timeZone = utc,
            enforceEditableDateWindow = true,
            today = today
        )
        assertTrue(addTomorrow is SessionValidationResult.Invalid)

        // Editing an old session (even if attempting to move its date to today) is rejected
        val editOld = TimeCalculationEngine.validateSession(
            activityType = ActivityType.INSTAGRAM,
            date = today,
            startTime = TimeOfDay(12, 0),
            endTime = TimeOfDay(13, 0),
            existingSessions = existing,
            editingSessionId = oldSession.id,
            timeZone = utc,
            enforceEditableDateWindow = true,
            today = today
        )
        assertTrue(editOld is SessionValidationResult.Invalid)
    }
}
