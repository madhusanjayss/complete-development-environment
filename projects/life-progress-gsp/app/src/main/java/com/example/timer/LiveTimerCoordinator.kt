package com.example.timer

import android.content.Context
import com.example.data.AppDatabase
import com.example.data.LiveTimerSessionDao
import com.example.data.LiveTimerSessionEntity
import com.example.data.SettingsDataStore
import com.example.model.ActiveSessionTimer
import com.example.model.ActivityType
import com.example.model.LocalDay
import com.example.model.SessionTimerUtils
import com.example.model.TimerStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.TimeZone
import java.util.UUID

/**
 * Result of any serialized live-timer mutation.
 */
data class TimerTransitionResult(
    val activeSession: LiveTimerSessionEntity?,
    val pausedPreviousSessions: List<LiveTimerSessionEntity> = emptyList(),
    val createdNewSession: Boolean = false
)

/**
 * Single thread-safe coordinator for all live timer session lifecycle transitions.
 *
 * Uses a process-wide [Mutex] so rapid UI taps, notification Pause/Resume PendingIntents,
 * and process/boot restoration never race, overwrite sessions, or create duplicate timers.
 *
 * Room (`live_timer_sessions`) is the single source of truth for:
 * - Active session ID
 * - Active activity
 * - Timer status (RUNNING / PAUSED / COMPLETED / DISCARDED)
 * - Accumulated active duration (total & per-calendar-day for midnight accuracy)
 * - Current active segment start timestamp
 */
class LiveTimerCoordinator(
    private val dao: LiveTimerSessionDao,
    private val settingsDataStore: SettingsDataStore,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) {
    val activeTimerFlow: Flow<ActiveSessionTimer?> =
        dao.observeCurrentActiveSession().map { it?.toActiveSessionTimer() }

    val openLiveSessionsFlow: Flow<List<LiveTimerSessionEntity>> =
        dao.observeOpenLiveTimerSessions()

    val allLiveSessionsFlow: Flow<List<LiveTimerSessionEntity>> =
        dao.observeAllLiveTimerSessions()

    val readyConfirmedDateFlow: Flow<String?> =
        settingsDataStore.readyConfirmedDateFlow

    /**
     * One-time seamless migration of any legacy DataStore active timer from older app versions
     * into Room `live_timer_sessions`, preserving its exact start timestamp.
     */
    suspend fun migrateLegacyTimerIfNeeded(nowMillis: Long = System.currentTimeMillis()) = timerMutex.withLock {
        val legacy = settingsDataStore.getLegacyActiveTimer() ?: return@withLock
        val existingOpen = dao.getOpenLiveTimerSessionsOnce()
        if (existingOpen.isEmpty()) {
            val (activityType, startMs) = legacy
            val safeStart = startMs.coerceAtMost(nowMillis)
            val entity = LiveTimerSessionEntity(
                id = UUID.randomUUID().toString(),
                activityType = activityType.storageKey,
                sessionStartTimestamp = safeStart,
                activeSegmentStartTimestamp = safeStart,
                pauseTimestamp = null,
                accumulatedActiveMillis = 0L,
                status = TimerStatus.RUNNING.storageKey,
                completionTimestamp = null,
                completedSessionId = null,
                accumulatedByDaySerialized = "",
                updatedAt = nowMillis
            )
            dao.insert(entity)
        }
        settingsDataStore.clearActiveTimer()
    }

    suspend fun getCurrentActiveEntity(): LiveTimerSessionEntity? = timerMutex.withLock {
        dao.getCurrentActiveSessionOnce()
    }

    suspend fun getOpenSessionsOnce(): List<LiveTimerSessionEntity> = timerMutex.withLock {
        dao.getOpenLiveTimerSessionsOnce()
    }

    suspend fun markReadyForToday(today: LocalDay = LocalDay.today(timeZoneProvider())) {
        settingsDataStore.markReadyForDay(today.isoString)
    }

    suspend fun isReadyForToday(today: LocalDay = LocalDay.today(timeZoneProvider())): Boolean {
        return settingsDataStore.isReadyForDay(today.isoString)
    }

    /**
     * Creates a BRAND NEW live timer session for [activityType].
     *
     * Rules enforced:
     * - Prevents accidental duplicate creation if a session for the same activity was just started
     *   within [DUPLICATE_START_GUARD_MS] (rapid double-tap guard).
     * - If another session is currently RUNNING, safely pauses it first (saving its accumulated
     *   active duration and per-day segments) before creating the new session.
     * - Existing PAUSED sessions are NEVER overwritten or deleted.
     */
    suspend fun startNewSession(
        activityType: ActivityType,
        nowMillis: Long = System.currentTimeMillis()
    ): TimerTransitionResult = timerMutex.withLock {
        val tz = timeZoneProvider()
        val runningSessions = dao.getRunningSessionsOnce()

        // Guard against rapid repeated Start taps creating duplicate sessions
        val justStartedSame = runningSessions.firstOrNull {
            it.activityEnum() == activityType &&
                it.accumulatedActiveMillis == 0L &&
                (nowMillis - it.sessionStartTimestamp) in 0L until DUPLICATE_START_GUARD_MS
        }
        if (justStartedSame != null) {
            return@withLock TimerTransitionResult(
                activeSession = justStartedSame,
                pausedPreviousSessions = emptyList(),
                createdNewSession = false
            )
        }

        // Safely pause any currently running session(s) before starting the new session
        val pausedList = mutableListOf<LiveTimerSessionEntity>()
        for (running in runningSessions) {
            val paused = computePausedCopy(running, nowMillis, tz)
            dao.update(paused)
            pausedList += paused
        }

        val newSession = LiveTimerSessionEntity(
            id = UUID.randomUUID().toString(),
            activityType = activityType.storageKey,
            sessionStartTimestamp = nowMillis,
            activeSegmentStartTimestamp = nowMillis,
            pauseTimestamp = null,
            accumulatedActiveMillis = 0L,
            status = TimerStatus.RUNNING.storageKey,
            completionTimestamp = null,
            completedSessionId = null,
            accumulatedByDaySerialized = "",
            updatedAt = maxOf(nowMillis, (pausedList.maxOfOrNull { it.updatedAt } ?: 0L) + 1L)
        )
        dao.insert(newSession)
        TimerTransitionResult(
            activeSession = newSession,
            pausedPreviousSessions = pausedList,
            createdNewSession = true
        )
    }

    /**
     * Pauses the target session (or currently RUNNING session if [sessionId] is null),
     * saving its accumulated active duration and midnight-split day buckets.
     * Idempotent if already paused.
     */
    suspend fun pauseSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): LiveTimerSessionEntity? = timerMutex.withLock {
        val tz = timeZoneProvider()
        val target = if (sessionId != null) {
            dao.getById(sessionId)
        } else {
            dao.getRunningSessionsOnce().firstOrNull() ?: dao.getCurrentActiveSessionOnce()
        } ?: return@withLock null

        if (target.statusEnum() == TimerStatus.PAUSED) return@withLock target
        if (target.statusEnum() != TimerStatus.RUNNING) return@withLock null

        val paused = computePausedCopy(target, nowMillis, tz)
        dao.update(paused)
        paused
    }

    /**
     * Resumes the exact existing paused session ([sessionId] or current active paused session)
     * without creating a duplicate session or losing accumulated duration.
     * If another session happens to be RUNNING, safely pauses it first.
     */
    suspend fun resumeSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): LiveTimerSessionEntity? = timerMutex.withLock {
        val tz = timeZoneProvider()
        val target = if (sessionId != null) {
            dao.getById(sessionId)
        } else {
            dao.getCurrentActiveSessionOnce()
        } ?: return@withLock null

        val status = target.statusEnum()
        if (status == TimerStatus.RUNNING) return@withLock target
        if (status != TimerStatus.PAUSED) return@withLock null

        // Never allow two sessions to run simultaneously
        val otherRunning = dao.getRunningSessionsOnce().filter { it.id != target.id }
        for (running in otherRunning) {
            dao.update(computePausedCopy(running, nowMillis, tz))
        }

        val resumed = target.copy(
            activeSegmentStartTimestamp = nowMillis,
            pauseTimestamp = null,
            status = TimerStatus.RUNNING.storageKey,
            updatedAt = maxOf(nowMillis, target.updatedAt + 1L)
        )
        dao.update(resumed)
        resumed
    }

    /**
     * Toggles RUNNING <-> PAUSED for the given [sessionId] (or current active session).
     */
    suspend fun togglePauseResume(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): LiveTimerSessionEntity? = timerMutex.withLock {
        val tz = timeZoneProvider()
        val target = if (sessionId != null) {
            dao.getById(sessionId)
        } else {
            dao.getCurrentActiveSessionOnce()
        } ?: return@withLock null

        when (target.statusEnum()) {
            TimerStatus.RUNNING -> {
                val paused = computePausedCopy(target, nowMillis, tz)
                dao.update(paused)
                paused
            }
            TimerStatus.PAUSED -> {
                val otherRunning = dao.getRunningSessionsOnce().filter { it.id != target.id }
                for (running in otherRunning) {
                    dao.update(computePausedCopy(running, nowMillis, tz))
                }
                val resumed = target.copy(
                    activeSegmentStartTimestamp = nowMillis,
                    pauseTimestamp = null,
                    status = TimerStatus.RUNNING.storageKey,
                    updatedAt = maxOf(nowMillis, target.updatedAt + 1L)
                )
                dao.update(resumed)
                resumed
            }
            else -> null
        }
    }

    /**
     * Freezes and computes final accumulated active milliseconds for a session being stopped.
     * Does not mutate the row yet (used so Study can prompt for Concentration Level safely).
     */
    suspend fun snapshotSessionForCompletion(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<LiveTimerSessionEntity, Long>? = timerMutex.withLock {
        val target = if (sessionId != null) {
            dao.getById(sessionId)
        } else {
            dao.getCurrentActiveSessionOnce()
        } ?: return@withLock null
        if (!target.statusEnum().isActive) return@withLock null

        val activeTimer = target.toActiveSessionTimer()
        val totalActiveMs = activeTimer.elapsedActiveMillis(nowMillis)
        target to totalActiveMs
    }

    /**
     * Marks the session as COMPLETED with final accumulated active duration and links the
     * saved `sessions.id` row. Returns the next open session (if a paused session remains).
     */
    suspend fun markSessionCompleted(
        sessionId: String,
        completedSessionId: String,
        finalAccumulatedMillis: Long,
        completionMillis: Long = System.currentTimeMillis()
    ): LiveTimerSessionEntity? = timerMutex.withLock {
        val tz = timeZoneProvider()
        val target = dao.getById(sessionId) ?: return@withLock dao.getCurrentActiveSessionOnce()
        val updatedDayMap = if (target.statusEnum() == TimerStatus.RUNNING && target.activeSegmentStartTimestamp != null) {
            val segEnd = completionMillis.coerceAtLeast(target.activeSegmentStartTimestamp)
            val segSplit = SessionTimerUtils.splitSegmentMillisByLocalDay(
                segmentStartMillis = target.activeSegmentStartTimestamp,
                segmentEndMillis = segEnd,
                timeZone = tz
            )
            SessionTimerUtils.mergeDayMillisMaps(target.parsedAccumulatedByDay(), segSplit)
        } else {
            target.parsedAccumulatedByDay()
        }

        val completed = target.copy(
            activeSegmentStartTimestamp = null,
            pauseTimestamp = null,
            accumulatedActiveMillis = finalAccumulatedMillis.coerceAtLeast(0L),
            accumulatedByDaySerialized = LiveTimerSessionEntity.serializeDayMillisMap(updatedDayMap),
            status = TimerStatus.COMPLETED.storageKey,
            completionTimestamp = completionMillis,
            completedSessionId = completedSessionId,
            updatedAt = completionMillis
        )
        dao.update(completed)
        dao.getCurrentActiveSessionOnce()
    }

    /**
     * Marks the target active/paused session as DISCARDED without creating a recorded `SessionEntity`.
     * Returns the next remaining open session (e.g., an earlier paused session), if any.
     */
    suspend fun discardSession(
        sessionId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): LiveTimerSessionEntity? = timerMutex.withLock {
        val target = if (sessionId != null) {
            dao.getById(sessionId)
        } else {
            dao.getCurrentActiveSessionOnce()
        } ?: return@withLock dao.getCurrentActiveSessionOnce()

        val discarded = target.copy(
            activeSegmentStartTimestamp = null,
            pauseTimestamp = null,
            status = TimerStatus.DISCARDED.storageKey,
            completionTimestamp = nowMillis,
            updatedAt = nowMillis
        )
        dao.update(discarded)
        dao.getCurrentActiveSessionOnce()
    }

    suspend fun clearAllLiveSessions() = timerMutex.withLock {
        dao.deleteAll()
        settingsDataStore.clearActiveTimer()
    }

    suspend fun getDisplayName(activityType: ActivityType): String {
        return settingsDataStore.settingsFlow.first().configFor(activityType).displayName
    }

    private fun computePausedCopy(
        running: LiveTimerSessionEntity,
        nowMillis: Long,
        timeZone: TimeZone
    ): LiveTimerSessionEntity {
        val segStart = running.activeSegmentStartTimestamp ?: nowMillis
        val segEnd = nowMillis.coerceAtLeast(segStart)
        val segDelta = segEnd - segStart
        val newAccumulated = running.accumulatedActiveMillis + segDelta
        val segSplit = SessionTimerUtils.splitSegmentMillisByLocalDay(
            segmentStartMillis = segStart,
            segmentEndMillis = segEnd,
            timeZone = timeZone
        )
        val mergedDayMap = SessionTimerUtils.mergeDayMillisMaps(
            base = running.parsedAccumulatedByDay(),
            addition = segSplit
        )
        return running.copy(
            activeSegmentStartTimestamp = null,
            pauseTimestamp = segEnd,
            accumulatedActiveMillis = newAccumulated,
            accumulatedByDaySerialized = LiveTimerSessionEntity.serializeDayMillisMap(mergedDayMap),
            status = TimerStatus.PAUSED.storageKey,
            updatedAt = maxOf(segEnd, running.updatedAt + 1L)
        )
    }

    companion object {
        private val timerMutex = Mutex()
        const val DUPLICATE_START_GUARD_MS = 1_500L

        fun fromContext(context: Context): LiveTimerCoordinator {
            val appCtx = context.applicationContext
            val db = AppDatabase.getInstance(appCtx)
            return LiveTimerCoordinator(
                dao = db.liveTimerSessionDao(),
                settingsDataStore = SettingsDataStore(appCtx)
            )
        }
    }
}
