package com.example

import com.example.data.SessionEntity
import com.example.domain.BackupSerializer
import com.example.domain.TimeCalculationEngine
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityType
import com.example.model.AppSettings
import com.example.model.LocalDay
import com.example.model.SessionTimerUtils
import com.example.model.TimeOfDay
import com.example.model.TimerSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class LiveTimerAndUnallocatedTimeTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val ist: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val ny: TimeZone = TimeZone.getTimeZone("America/New_York")

    private fun makeSession(
        id: String,
        activity: ActivityType,
        startMs: Long,
        endMs: Long,
        durationMinutes: Int = ((endMs - startMs) / 60_000L).toInt(),
        activeSegments: String = ""
    ): SessionEntity = SessionEntity(
        id = id,
        activityType = activity.storageKey,
        startDateTime = startMs,
        endDateTime = endMs,
        durationMinutes = durationMinutes,
        createdAt = startMs,
        updatedAt = endMs,
        activeSegments = activeSegments
    )

    @Test
    fun `pause and resume exclude paused time across multiple cycles`() {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(9, 0, utc)
        val t1 = t0 + 20 * 60_000L // pause at 09:20 (20m active)
        val t2 = t0 + 50 * 60_000L // resume at 09:50 (30m paused)
        val t3 = t0 + 75 * 60_000L // pause at 10:15 (25m active -> 45m total)
        val t4 = t0 + 95 * 60_000L // resume at 10:35 (20m paused)
        val t5 = t0 + 110 * 60_000L // check/stop at 10:50 (15m active -> 60m total)

        var timer = ActiveSessionTimer(ActivityType.STUDY, t0)
        assertFalse(timer.isPaused)
        assertEquals(20 * 60_000L, timer.elapsedActiveMillis(t1))

        timer = timer.pausedAt(t1)
        assertTrue(timer.isPaused)
        assertEquals(20 * 60_000L, timer.elapsedActiveMillis(t1))
        assertEquals(20 * 60_000L, timer.elapsedActiveMillis(t2)) // paused time excluded
        assertEquals(1, timer.completedSegments.size)

        // Idempotent pause does not duplicate segments
        assertEquals(timer, timer.pausedAt(t2))

        timer = timer.resumedAt(t2)
        assertFalse(timer.isPaused)
        assertEquals(45 * 60_000L, timer.elapsedActiveMillis(t3))

        // Idempotent resume keeps original lastResumeMillis
        assertEquals(timer, timer.resumedAt(t2 + 5_000L))

        timer = timer.pausedAt(t3).resumedAt(t4)
        assertEquals(60 * 60_000L, timer.elapsedActiveMillis(t5))

        val bounds = SessionTimerUtils.computeTimerStopBounds(timer, t5)
        assertEquals(60, bounds.durationMinutes)
        assertEquals(t0, bounds.startDateTimeMillis)
        assertEquals(t5, bounds.endDateTimeMillis)
        assertEquals(3, SessionTimerUtils.decodeSegments(bounds.activeSegments).size)
    }

    @Test
    fun `unpaused timer stop bounds leave activeSegments empty for legacy compatibility`() {
        val t0 = LocalDay(2026, 12, 27).toEpochMillis(14, 0, utc)
        val tStop = t0 + 45 * 60_000L
        val timer = ActiveSessionTimer(ActivityType.YOUTUBE, t0)

        val bounds = SessionTimerUtils.computeTimerStopBounds(timer, tStop)
        assertEquals(45, bounds.durationMinutes)
        assertEquals("", bounds.activeSegments)
        assertEquals(t0, bounds.startDateTimeMillis)
        assertEquals(tStop, bounds.endDateTimeMillis)
    }

    @Test
    fun `paused session slices exclude paused gap in daily summary`() {
        val day = LocalDay(2026, 12, 27)
        val s1Start = day.toEpochMillis(10, 0, utc)
        val s1End = day.toEpochMillis(10, 30, utc)
        val s2Start = day.toEpochMillis(11, 0, utc)
        val s2End = day.toEpochMillis(11, 30, utc)
        val encoded = SessionTimerUtils.encodeSegments(
            listOf(TimerSegment(s1Start, s1End), TimerSegment(s2Start, s2End))
        )

        val pausedSession = makeSession(
            id = "paused-1",
            activity = ActivityType.STUDY,
            startMs = s1Start,
            endMs = s2End,
            durationMinutes = 60,
            activeSegments = encoded
        )

        val summary = TimeCalculationEngine.computeDailySummary(day, listOf(pausedSession), utc)
        assertEquals(60, summary.totalStudyMinutes)
        assertEquals(60, summary.totalTrackedMinutes)
        assertEquals(2, summary.timelineSlices.size)
        // Historical full-day DailySummary remains 24h-based (1440 - 60 = 1380)
        assertEquals(1380, summary.unallocatedMinutes)
    }

    @Test
    fun `sub-minute paused segments still produce a single 1-minute slice`() {
        val day = LocalDay(2026, 12, 27)
        val seg1Start = day.toEpochMillis(10, 0, utc)
        val seg1End = seg1Start + 20_000L
        val seg2Start = day.toEpochMillis(10, 1, utc)
        val seg2End = seg2Start + 40_000L
        val encoded = SessionTimerUtils.encodeSegments(
            listOf(TimerSegment(seg1Start, seg1End), TimerSegment(seg2Start, seg2End))
        )

        val session = makeSession(
            id = "short-paused",
            activity = ActivityType.STUDY,
            startMs = seg1Start,
            endMs = seg2End,
            durationMinutes = 1,
            activeSegments = encoded
        )

        val slices = TimeCalculationEngine.projectSessionToSlices(session, utc)
        assertEquals(1, slices.size)
        assertEquals(1, slices.single().durationMinutes)
    }

    @Test
    fun `current day budget computes elapsed allocated unallocated and time left today accurately`() {
        val today = LocalDay(2026, 12, 27)
        val now = today.toEpochMillis(10, 0, utc) // 600 min elapsed, 840 min left

        val study = makeSession(
            id = "s1",
            activity = ActivityType.STUDY,
            startMs = today.toEpochMillis(7, 0, utc),
            endMs = today.toEpochMillis(9, 0, utc) // 120m completed
        )
        val future = makeSession(
            id = "future",
            activity = ActivityType.YOUTUBE,
            startMs = today.toEpochMillis(11, 0, utc),
            endMs = today.toEpochMillis(12, 0, utc) // future: must NOT count
        )
        val runningTimer = ActiveSessionTimer(
            activityType = ActivityType.STUDY,
            startDateTimeMillis = today.toEpochMillis(9, 30, utc) // 30m active so far
        )

        val budget = TimeCalculationEngine.computeCurrentDayBudget(
            nowMillis = now,
            allSessions = listOf(study, future),
            activeTimer = runningTimer,
            timeZone = utc
        )

        assertEquals(today, budget.day)
        assertEquals(600, budget.elapsedMinutes)
        assertEquals(150, budget.allocatedMinutes)
        assertEquals(450, budget.unallocatedMinutes)
        assertEquals(840, budget.timeLeftTodayMinutes)
        assertEquals(30, budget.runningSessionMinutesToday)
        assertEquals(1440, budget.totalDayMinutes)
    }

    @Test
    fun `current day budget excludes paused timer time and handles midnight crossing without double counting`() {
        val day1 = LocalDay(2026, 12, 27)
        val day2 = LocalDay(2026, 12, 28)

        // Started at 23:30 day1, paused at 23:50 (20m day1), resumed at 00:10 day2, now is 00:40 day2 (30m day2)
        val timer = ActiveSessionTimer(
            activityType = ActivityType.STUDY,
            startDateTimeMillis = day1.toEpochMillis(23, 30, utc)
        )
            .pausedAt(day1.toEpochMillis(23, 50, utc))
            .resumedAt(day2.toEpochMillis(0, 10, utc))

        // Overlapping completed session 00:00..00:20 day2 -> overlaps 00:10..00:20 with timer
        val overnightSleep = makeSession(
            id = "sleep-overnight",
            activity = ActivityType.SLEEP,
            startMs = day1.toEpochMillis(22, 0, utc),
            endMs = day2.toEpochMillis(0, 20, utc)
        )

        val nowDay2 = day2.toEpochMillis(0, 40, utc)
        val budget = TimeCalculationEngine.computeCurrentDayBudget(
            nowMillis = nowDay2,
            allSessions = listOf(overnightSleep),
            activeTimer = timer,
            timeZone = utc
        )

        // Day 2 union is [00:00..00:20] U [00:10..00:40] = [00:00..00:40] = 40m (NOT 20+30=50m, NOT including day1)
        assertEquals(40, budget.elapsedMinutes)
        assertEquals(40, budget.allocatedMinutes)
        assertEquals(0, budget.unallocatedMinutes)
        assertEquals(1400, budget.timeLeftTodayMinutes)
        assertEquals(30, budget.runningSessionMinutesToday)
    }

    @Test
    fun `current day budget recalculates cleanly across timezone change`() {
        val instant = LocalDay(2026, 12, 27).toEpochMillis(19, 0, utc) // 19:00 UTC = 00:30 next day in IST (+05:30)
        val utcBudget = TimeCalculationEngine.computeCurrentDayBudget(instant, emptyList(), null, utc)
        val istBudget = TimeCalculationEngine.computeCurrentDayBudget(instant, emptyList(), null, ist)

        assertEquals(LocalDay(2026, 12, 27), utcBudget.day)
        assertEquals(1140, utcBudget.elapsedMinutes)
        assertEquals(300, utcBudget.timeLeftTodayMinutes)

        assertEquals(LocalDay(2026, 12, 28), istBudget.day)
        assertEquals(30, istBudget.elapsedMinutes)
        assertEquals(1410, istBudget.timeLeftTodayMinutes)
    }

    @Test
    fun `current day budget handles DST spring-forward and fall-back local day lengths`() {
        // US Eastern spring-forward: March 8, 2026 (23h day = 1380 min)
        val springDay = LocalDay(2026, 3, 8)
        val springNow = springDay.toEpochMillis(4, 0, ny) // 2:00 AM skipped to 3:00 AM -> 3h elapsed
        val springBudget = TimeCalculationEngine.computeCurrentDayBudget(springNow, emptyList(), null, ny)
        assertEquals(1380, springBudget.totalDayMinutes)
        assertEquals(180, springBudget.elapsedMinutes)
        assertEquals(1200, springBudget.timeLeftTodayMinutes)

        // US Eastern fall-back: November 1, 2026 (25h day = 1500 min)
        val fallDay = LocalDay(2026, 11, 1)
        val fallNow = fallDay.toEpochMillis(4, 0, ny) // 1:00-2:00 AM repeated -> 5h elapsed
        val fallBudget = TimeCalculationEngine.computeCurrentDayBudget(fallNow, emptyList(), null, ny)
        assertEquals(1500, fallBudget.totalDayMinutes)
        assertEquals(300, fallBudget.elapsedMinutes)
        assertEquals(1200, fallBudget.timeLeftTodayMinutes)
    }

    @Test
    fun `backup json and csv round-trip preserve paused active_segments and active duration`() {
        val day = LocalDay(2026, 12, 27)
        val seg1Start = day.toEpochMillis(8, 0, utc)
        val seg1End = day.toEpochMillis(8, 30, utc)
        val seg2Start = day.toEpochMillis(9, 0, utc)
        val seg2End = day.toEpochMillis(9, 45, utc)
        val encoded = SessionTimerUtils.encodeSegments(
            listOf(TimerSegment(seg1Start, seg1End), TimerSegment(seg2Start, seg2End))
        )
        val paused = makeSession(
            id = "sess-paused",
            activity = ActivityType.STUDY,
            startMs = seg1Start,
            endMs = seg2End,
            durationMinutes = 75,
            activeSegments = encoded
        )
        val normal = makeSession(
            id = "sess-normal",
            activity = ActivityType.SLEEP,
            startMs = day.toEpochMillis(0, 0, utc),
            endMs = day.toEpochMillis(6, 0, utc)
        )

        val json = BackupSerializer.exportToJson(listOf(paused, normal), AppSettings())
        val parsedJson = BackupSerializer.parseBackup(json).getOrThrow()
        assertEquals(2, parsedJson.sessions.size)
        val restoredPausedJson = parsedJson.sessions.first { it.id == "sess-paused" }
        assertEquals(75, restoredPausedJson.durationMinutes)
        assertEquals(encoded, restoredPausedJson.activeSegments)
        val restoredNormalJson = parsedJson.sessions.first { it.id == "sess-normal" }
        assertEquals(360, restoredNormalJson.durationMinutes)
        assertEquals("", restoredNormalJson.activeSegments)

        val csv = BackupSerializer.exportToCsv(listOf(paused, normal), AppSettings())
        val parsedCsv = BackupSerializer.parseBackup(csv).getOrThrow()
        assertEquals(2, parsedCsv.sessions.size)
        val restoredPausedCsv = parsedCsv.sessions.first { it.id == "sess-paused" }
        assertEquals(75, restoredPausedCsv.durationMinutes)
        assertEquals(encoded, restoredPausedCsv.activeSegments)
    }

    @Test
    fun `unallocated time clamps at zero if logged duration exceeds elapsed day`() {
        val today = LocalDay(2026, 12, 27)
        val now = today.toEpochMillis(0, 10, utc) // 10 min elapsed
        val session = makeSession(
            id = "s-over",
            activity = ActivityType.STUDY,
            startMs = today.toEpochMillis(0, 0, utc),
            endMs = today.toEpochMillis(0, 10, utc)
        )
        val budget = TimeCalculationEngine.computeCurrentDayBudget(now, listOf(session), null, utc)
        assertEquals(0, budget.unallocatedMinutes)
        assertEquals(1430, budget.timeLeftTodayMinutes)
    }

    @Test
    fun `historical daily summary calculation remains unchanged`() {
        val day = LocalDay(2026, 11, 10)
        val (s, e, _) = TimeCalculationEngine.resolveSessionTimestamps(day, TimeOfDay(9, 0), TimeOfDay(12, 0), utc)
        val session = makeSession("hist-1", ActivityType.STUDY, s, e, 180)
        val summary = TimeCalculationEngine.computeDailySummary(day, listOf(session), utc)
        assertEquals(180, summary.totalTrackedMinutes)
        assertEquals(1260, summary.unallocatedMinutes)
    }
}
