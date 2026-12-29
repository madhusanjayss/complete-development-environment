package com.example.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles Pause and Resume taps directly from the persistent Flow State notification
 * without requiring the user to reopen the app.
 *
 * Updates the single Room source of truth via [LiveTimerCoordinator] (mutex-serialized)
 * and immediately refreshes the ongoing notification through [LiveTimerForegroundService] /
 * [LiveTimerNotificationHelper].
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
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = LiveTimerCoordinator.fromContext(appContext)
                val updated = when (action) {
                    LiveTimerNotificationHelper.ACTION_PAUSE ->
                        coordinator.pauseSession(sessionId = sessionId)
                    LiveTimerNotificationHelper.ACTION_RESUME ->
                        coordinator.resumeSession(sessionId = sessionId)
                    else -> null
                }

                if (updated != null) {
                    val displayName = coordinator.getDisplayName(updated.activityEnum())
                    LiveTimerNotificationHelper.postOrUpdateNotification(
                        context = appContext,
                        session = updated,
                        activityDisplayName = displayName
                    )
                } else {
                    LiveTimerNotificationHelper.cancelNotification(appContext)
                    LiveTimerForegroundService.stopService(appContext)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
