package com.example.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.LiveTimerSessionEntity
import com.example.model.ActivityType

/**
 * Schedules and cancels silent 5-minute social media warning alarms using [AlarmManager]
 * so warnings fire reliably while the app is backgrounded or the display is off (Doze-aware).
 *
 * Strictly enforces:
 * - At most ONE pending alarm per activity type (`requestCode = 5000 + activityType.ordinal`).
 * - Exact alarms via `setExactAndAllowWhileIdle` on API 31+ when permitted; graceful fallback
 *   to `setAndAllowWhileIdle` otherwise (no crash, no Play-restricted `USE_EXACT_ALARM`).
 * - Alarms are always tied to the active [session.id] so stale alarms can never fire after
 *   pausing, stopping, or switching activities.
 */
object SocialMediaReminderScheduler {

    const val REMINDER_INTERVAL_MS = 5L * 60_000L
    const val ACTION_SOCIAL_REMINDER_TICK = "com.example.timer.ACTION_SOCIAL_REMINDER_TICK"
    const val ACTION_SNOOZE_5_MIN = "com.example.timer.ACTION_SNOOZE_5_MIN"

    private const val ALARM_REQUEST_BASE = 5000

    fun scheduleNextWarning(
        context: Context,
        session: LiveTimerSessionEntity,
        triggerAtMillis: Long = System.currentTimeMillis() + REMINDER_INTERVAL_MS
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val activityType = session.activityEnum()
        // Always cancel any prior alarm for this activity first so duplicates can never exist
        cancelForActivity(context, activityType)

        val pendingIntent = buildAlarmPendingIntent(
            context = context,
            activityType = activityType,
            sessionId = session.id,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        val safeTriggerAt = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        scheduleDozeAware(alarmManager, safeTriggerAt, pendingIntent)
    }

    fun cancelForActivity(context: Context, activityType: ActivityType) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(
            context = context,
            activityType = activityType,
            sessionId = null,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            runCatching { alarmManager.cancel(pendingIntent) }
            runCatching { pendingIntent.cancel() }
        }
    }

    fun cancelAll(context: Context) {
        for (type in ActivityType.entries) {
            cancelForActivity(context, type)
        }
    }

    private fun scheduleDozeAware(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }

        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        activityType: ActivityType,
        sessionId: String?,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, SocialMediaReminderReceiver::class.java).apply {
            action = ACTION_SOCIAL_REMINDER_TICK
            putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_TYPE, activityType.storageKey)
            if (sessionId != null) {
                putExtra(LiveTimerNotificationHelper.EXTRA_SESSION_ID, sessionId)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_BASE + activityType.ordinal,
            intent,
            flags
        )
    }
}
