package com.example.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsDataStore
import com.example.model.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles silent 5-minute social media warning alarm ticks and `Snooze 5 min` actions.
 *
 * Always validates against the single Room source of truth (`live_timer_sessions`) so stale
 * alarms never trigger after an activity is paused, stopped, or switched to another activity.
 */
class SocialMediaReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != SocialMediaReminderScheduler.ACTION_SOCIAL_REMINDER_TICK &&
            action != SocialMediaReminderScheduler.ACTION_SNOOZE_5_MIN
        ) {
            return
        }

        val sessionId = intent.getStringExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = LiveTimerCoordinator.fromContext(appContext)
                val session = coordinator.getById(sessionId)

                // Guard against stale alarms after pause/stop/activity-switch
                if (session == null || session.statusEnum() != TimerStatus.RUNNING) {
                    session?.activityEnum()?.let {
                        SocialMediaReminderScheduler.cancelForActivity(appContext, it)
                        LiveTimerNotificationHelper.cancelWarningForActivity(appContext, it)
                    }
                    return@launch
                }

                val config = coordinator.getActivityConfig(session.activityEnum())
                if (!config.isSocialMedia) {
                    SocialMediaReminderScheduler.cancelForActivity(appContext, session.activityEnum())
                    LiveTimerNotificationHelper.cancelWarningForActivity(appContext, session.activityEnum())
                    return@launch
                }

                val nowMs = System.currentTimeMillis()
                val nextAtMs = nowMs + SocialMediaReminderScheduler.REMINDER_INTERVAL_MS

                when (action) {
                    SocialMediaReminderScheduler.ACTION_SOCIAL_REMINDER_TICK -> {
                        val settingsDataStore = SettingsDataStore(appContext)
                        val vibrate = settingsDataStore.isSocialReminderVibrateEnabled()
                        val warningIndex = session.reminderCount
                        val nextCount = warningIndex + 1

                        LiveTimerNotificationHelper.postSocialWarningNotification(
                            context = appContext,
                            session = session,
                            activityDisplayName = config.displayName,
                            warningIndex = warningIndex,
                            vibrateEnabled = vibrate
                        )
                        coordinator.updateReminderState(
                            sessionId = session.id,
                            nextReminderAtMillis = nextAtMs,
                            reminderCount = nextCount
                        )
                        SocialMediaReminderScheduler.scheduleNextWarning(
                            context = appContext,
                            session = session,
                            triggerAtMillis = nextAtMs
                        )
                    }

                    SocialMediaReminderScheduler.ACTION_SNOOZE_5_MIN -> {
                        // Dismiss current warning ONLY; keep the live timer running unchanged
                        LiveTimerNotificationHelper.cancelWarningForActivity(appContext, session.activityEnum())
                        LiveTimerNotificationHelper.postSnoozeConfirmation(
                            context = appContext,
                            activityType = session.activityEnum(),
                            activityDisplayName = config.displayName
                        )
                        coordinator.updateReminderState(
                            sessionId = session.id,
                            nextReminderAtMillis = nextAtMs,
                            reminderCount = session.reminderCount
                        )
                        SocialMediaReminderScheduler.scheduleNextWarning(
                            context = appContext,
                            session = session,
                            triggerAtMillis = nextAtMs
                        )
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
