package com.example.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.data.SessionRepository
import com.example.data.SettingsDataStore
import com.example.model.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles Pause and Resume taps directly from any per-activity Flow State notification
 * without requiring the user to reopen the app.
 *
 * Strictly guarantees:
 * - Pause immediately commits the running interval into `sessions` and marks that activity's
 *   notification as `Flow State • STOPPED` with `Resume`.
 * - Resume atomically saves/stops any other running activity, creates a brand-new UUID session,
 *   updates all affected notifications, and manages silent 5-minute social media alarms.
 */
class LiveTimerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != LiveTimerNotificationHelper.ACTION_PAUSE &&
            action != LiveTimerNotificationHelper.ACTION_RESUME
        ) {
            return
        }

        val sessionId = intent.getStringExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID)
        val activityKey = intent.getStringExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_TYPE)
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(appContext)
                val settingsDataStore = SettingsDataStore(appContext)
                val coordinator = LiveTimerCoordinator.fromContext(appContext)
                val repository = SessionRepository(
                    sessionDao = db.sessionDao(),
                    economyDao = db.economyDao(),
                    settingsDataStore = settingsDataStore,
                    liveTimerCoordinator = coordinator
                )

                val transition = when (action) {
                    LiveTimerNotificationHelper.ACTION_PAUSE -> {
                        coordinator.pauseSession(sessionId = sessionId)
                    }
                    LiveTimerNotificationHelper.ACTION_RESUME -> {
                        val activityType = activityKey?.let { com.example.model.ActivityType.fromKey(it) }
                        if (activityType != null) {
                            coordinator.resumeAsNewSession(activityType = activityType)
                        } else {
                            coordinator.resumeSession(sessionId = sessionId)
                        }
                    }
                    else -> TimerTransitionResult(activeSession = null)
                }

                // Cancel alarms & warnings for every finalized (paused/switched) activity
                for (finalized in transition.finalizedLiveRecords) {
                    val finalizedType = finalized.activityEnum()
                    SocialMediaReminderScheduler.cancelForActivity(appContext, finalizedType)
                    LiveTimerNotificationHelper.cancelWarningForActivity(appContext, finalizedType)
                }

                // Reconcile Discipline Economy whenever a running interval was saved
                if (transition.finalizedSessions.isNotEmpty()) {
                    settingsDataStore.touchLocalDataModified()
                    repository.reconcileEconomy(
                        emitAnimations = false,
                        triggeredSession = transition.finalizedSessions.last()
                    )
                }

                // Schedule fresh 5-minute silent warning if a new social media session started
                val appSettings = settingsDataStore.settingsFlow.first()
                val newRunning = transition.activeSession?.takeIf { it.statusEnum() == TimerStatus.RUNNING }
                if (newRunning != null) {
                    val cfg = appSettings.configFor(newRunning.activityEnum())
                    if (cfg.isSocialMedia) {
                        val nextAt = System.currentTimeMillis() + SocialMediaReminderScheduler.REMINDER_INTERVAL_MS
                        coordinator.updateReminderState(newRunning.id, nextAt, 0)
                        SocialMediaReminderScheduler.scheduleNextWarning(appContext, newRunning, nextAt)
                    }
                }

                // Idempotently sync every visible activity notification
                val visible = coordinator.getNotificationSessionsOnce()
                LiveTimerNotificationHelper.syncAllNotifications(
                    context = appContext,
                    visibleSessions = visible,
                    configs = appSettings.activityConfigs
                )

                // Keep foreground service aligned with current running activity
                if (visible.any { it.statusEnum() == TimerStatus.RUNNING }) {
                    LiveTimerForegroundService.startOrSync(appContext)
                } else {
                    LiveTimerForegroundService.detachOrStopService(appContext)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
