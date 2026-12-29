package com.example.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.LiveTimerSessionEntity
import com.example.model.ActivityCategory
import com.example.model.ActivityConfig
import com.example.model.ActivityType
import com.example.model.TimerStatus
import java.util.Locale

/**
 * Builds and manages independent per-activity Flow State notifications and silent
 * social media 5-minute warning notifications.
 *
 * Notification ID layout (zero collisions, idempotent updates):
 * - Activity Flow State notification:  `41100 + activityType.ordinal`
 * - Silent social media warning:       `42100 + activityType.ordinal`
 * - Snooze confirmation pill:          `42200 + activityType.ordinal`
 *
 * Strict UI contract for activity notifications:
 * - Shows activity name, `Flow State • RUNNING` / `Flow State • STOPPED`,
 *   red `"Wasting time"` warning for SOCIAL_MEDIA, and ONE control button on the far right (`Pause`/`Resume`).
 * - NEVER displays elapsed time, remaining time, duration, countdown, chronometer, or timestamps.
 * - Productive activities use green accents; social media uses red accents.
 */
object LiveTimerNotificationHelper {

    const val CHANNEL_ID = "live_timer_flow_state_channel"
    const val SOCIAL_WARNING_CHANNEL_ID = "social_media_silent_warning_channel"
    const val SOCIAL_WARNING_VIBRATE_CHANNEL_ID = "social_media_silent_warning_vibrate_channel"

    /** Legacy single ID retained only so stale notifications from older app builds are cleared. */
    const val LEGACY_NOTIFICATION_ID = 41001
    private const val ACTIVITY_NOTIFICATION_BASE_ID = 41100
    private const val WARNING_NOTIFICATION_BASE_ID = 42100
    private const val SNOOZE_CONFIRM_NOTIFICATION_BASE_ID = 42200

    const val ACTION_PAUSE = "com.example.timer.ACTION_PAUSE"
    const val ACTION_RESUME = "com.example.timer.ACTION_RESUME"
    const val EXTRA_SESSION_ID = "com.example.timer.EXTRA_SESSION_ID"
    const val EXTRA_ACTIVITY_TYPE = "com.example.timer.EXTRA_ACTIVITY_TYPE"

    val ROTATING_SOCIAL_WARNINGS = listOf(
        "Close it now.",
        "Stop scrolling.",
        "You are wasting your time.",
        "Get back to your priorities.",
        "Don't sacrifice your goals for scrolling."
    )

    fun notificationIdFor(activityType: ActivityType): Int =
        ACTIVITY_NOTIFICATION_BASE_ID + activityType.ordinal

    fun warningNotificationIdFor(activityType: ActivityType): Int =
        WARNING_NOTIFICATION_BASE_ID + activityType.ordinal

    fun snoozeConfirmNotificationIdFor(activityType: ActivityType): Int =
        SNOOZE_CONFIRM_NOTIFICATION_BASE_ID + activityType.ordinal

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_timer_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_timer_channel_desc)
                    setShowBadge(false)
                    enableVibration(false)
                    enableLights(false)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }

            if (manager.getNotificationChannel(SOCIAL_WARNING_CHANNEL_ID) == null) {
                val warningChannel = NotificationChannel(
                    SOCIAL_WARNING_CHANNEL_ID,
                    context.getString(R.string.notification_social_warning_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_social_warning_channel_desc)
                    setShowBadge(false)
                    enableVibration(false)
                    enableLights(true)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(warningChannel)
            }

            if (manager.getNotificationChannel(SOCIAL_WARNING_VIBRATE_CHANNEL_ID) == null) {
                val vibrateChannel = NotificationChannel(
                    SOCIAL_WARNING_VIBRATE_CHANNEL_ID,
                    context.getString(R.string.notification_social_warning_vibrate_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_social_warning_vibrate_channel_desc)
                    setShowBadge(false)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 180L, 90L, 180L)
                    enableLights(true)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(vibrateChannel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildNotification(
        context: Context,
        session: LiveTimerSessionEntity,
        activityDisplayName: String,
        category: ActivityCategory = session.activityEnum().defaultCategory
    ): Notification {
        ensureChannels(context)
        val activityType = session.activityEnum()
        val isRunning = session.statusEnum() == TimerStatus.RUNNING
        val safeTitle = activityDisplayName.ifBlank { activityType.defaultDisplayName }.uppercase(Locale.US)

        val contentIntent = PendingIntent.getActivity(
            context,
            activityType.ordinal + 100,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_SESSION_ID, session.id)
                putExtra(EXTRA_ACTIVITY_TYPE, activityType.storageKey)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actionAction = if (isRunning) ACTION_PAUSE else ACTION_RESUME
        val actionRequestCode = 1000 + activityType.ordinal * 2 + (if (isRunning) 0 else 1)
        val actionIntent = Intent(context, LiveTimerActionReceiver::class.java).apply {
            action = actionAction
            putExtra(EXTRA_SESSION_ID, session.id)
            putExtra(EXTRA_ACTIVITY_TYPE, activityType.storageKey)
        }
        val actionPendingIntent = PendingIntent.getBroadcast(
            context,
            actionRequestCode,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColorRes = when (category) {
            ActivityCategory.PRODUCTIVE -> R.color.notif_productive_accent
            ActivityCategory.SOCIAL_MEDIA -> R.color.notif_social_accent
            else -> R.color.notif_flow_running_high
        }
        val highColorRes = when (category) {
            ActivityCategory.PRODUCTIVE -> R.color.notif_productive_high
            ActivityCategory.SOCIAL_MEDIA -> R.color.notif_social_high
            else -> R.color.notif_flow_running_high
        }
        val midColorRes = when (category) {
            ActivityCategory.PRODUCTIVE -> R.color.notif_productive_mid
            ActivityCategory.SOCIAL_MEDIA -> R.color.notif_social_mid
            else -> R.color.notif_flow_running_mid
        }
        val lowColorRes = when (category) {
            ActivityCategory.PRODUCTIVE -> R.color.notif_productive_low
            ActivityCategory.SOCIAL_MEDIA -> R.color.notif_social_low
            else -> R.color.notif_flow_running_low
        }
        val pauseBgRes = when (category) {
            ActivityCategory.PRODUCTIVE -> R.drawable.bg_notif_pause_productive_pill
            ActivityCategory.SOCIAL_MEDIA -> R.drawable.bg_notif_pause_social_pill
            else -> R.drawable.bg_notif_pause_pill
        }
        val pauseTextColorRes = when (category) {
            ActivityCategory.PRODUCTIVE -> R.color.notif_pause_productive_text
            ActivityCategory.SOCIAL_MEDIA -> R.color.notif_pause_social_text
            else -> R.color.notif_pause_btn_text
        }

        val statusLineText = if (isRunning) {
            context.getString(R.string.flow_state_running)
        } else {
            context.getString(R.string.flow_state_stopped)
        }
        val accentColor = ContextCompat.getColor(context, accentColorRes)
        val isSocialMedia = category == ActivityCategory.SOCIAL_MEDIA

        val customViews = RemoteViews(context.packageName, R.layout.notification_live_timer).apply {
            setTextViewText(R.id.timer_activity_name, safeTitle)
            setInt(
                R.id.notification_accent_bar,
                "setBackgroundColor",
                if (isRunning) accentColor else ContextCompat.getColor(context, R.color.notif_flow_paused)
            )
            setViewVisibility(R.id.timer_warning_message, if (isSocialMedia) View.VISIBLE else View.GONE)
            setTextColor(R.id.timer_warning_message, ContextCompat.getColor(context, R.color.notif_social_high))

            if (isRunning) {
                setViewVisibility(R.id.flow_state_flipper, View.VISIBLE)
                setViewVisibility(R.id.flow_state_static, View.GONE)
                val high = ContextCompat.getColor(context, highColorRes)
                val mid = ContextCompat.getColor(context, midColorRes)
                val low = ContextCompat.getColor(context, lowColorRes)
                setTextViewText(R.id.flow_flip_0, statusLineText)
                setTextViewText(R.id.flow_flip_1, statusLineText)
                setTextViewText(R.id.flow_flip_2, statusLineText)
                setTextViewText(R.id.flow_flip_3, statusLineText)
                setTextColor(R.id.flow_flip_0, high)
                setTextColor(R.id.flow_flip_1, mid)
                setTextColor(R.id.flow_flip_2, low)
                setTextColor(R.id.flow_flip_3, mid)

                setTextViewText(R.id.timer_action_button, context.getString(R.string.timer_action_pause))
                setTextColor(R.id.timer_action_button, ContextCompat.getColor(context, pauseTextColorRes))
                setInt(R.id.timer_action_button, "setBackgroundResource", pauseBgRes)
                setContentDescription(
                    R.id.timer_action_button,
                    "${context.getString(R.string.timer_action_pause)} $safeTitle"
                )
            } else {
                setViewVisibility(R.id.flow_state_flipper, View.GONE)
                setViewVisibility(R.id.flow_state_static, View.VISIBLE)
                setTextViewText(R.id.flow_state_static, statusLineText)
                setTextColor(
                    R.id.flow_state_static,
                    ContextCompat.getColor(
                        context,
                        if (isSocialMedia) R.color.notif_social_mid else R.color.notif_flow_paused
                    )
                )

                setTextViewText(R.id.timer_action_button, context.getString(R.string.timer_action_resume))
                setTextColor(
                    R.id.timer_action_button,
                    ContextCompat.getColor(context, R.color.notif_resume_btn_text)
                )
                setInt(R.id.timer_action_button, "setBackgroundResource", R.drawable.bg_notif_resume_pill)
                setContentDescription(
                    R.id.timer_action_button,
                    "${context.getString(R.string.timer_action_resume)} $safeTitle"
                )
            }
            setOnClickPendingIntent(R.id.timer_action_button, actionPendingIntent)
        }

        val fallbackBody = if (isSocialMedia) {
            "$statusLineText • ${context.getString(R.string.notification_wasting_time)}"
        } else {
            statusLineText
        }

        // Strict minimalism: no chronometer, no when timestamp, no duration, no extra buttons.
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_flow_timer)
            .setContentTitle(safeTitle)
            .setContentText(fallbackBody)
            .setColor(accentColor)
            .setCustomContentView(customViews)
            .setCustomBigContentView(customViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setUsesChronometer(false)
            .setAutoCancel(false)
            .setGroup("flow_state_timers")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * Builds a separate SILENT social media warning notification with a rotating direct message
     * and a single `Snooze 5 min` action button. Sound is always strictly null/disabled.
     */
    fun buildSocialWarningNotification(
        context: Context,
        session: LiveTimerSessionEntity,
        activityDisplayName: String,
        warningIndex: Int,
        vibrateEnabled: Boolean
    ): Notification {
        ensureChannels(context)
        val activityType = session.activityEnum()
        val channelId = if (vibrateEnabled) SOCIAL_WARNING_VIBRATE_CHANNEL_ID else SOCIAL_WARNING_CHANNEL_ID
        val message = ROTATING_SOCIAL_WARNINGS[warningIndex.mod(ROTATING_SOCIAL_WARNINGS.size)]
        val safeTitle = "${activityDisplayName.ifBlank { activityType.defaultDisplayName }.uppercase(Locale.US)} • ${context.getString(R.string.notification_wasting_time)}"

        val contentIntent = PendingIntent.getActivity(
            context,
            2000 + activityType.ordinal,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_SESSION_ID, session.id)
                putExtra(EXTRA_ACTIVITY_TYPE, activityType.storageKey)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, SocialMediaReminderReceiver::class.java).apply {
            action = SocialMediaReminderScheduler.ACTION_SNOOZE_5_MIN
            putExtra(EXTRA_SESSION_ID, session.id)
            putExtra(EXTRA_ACTIVITY_TYPE, activityType.storageKey)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            3000 + activityType.ordinal,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_flow_timer)
            .setContentTitle(safeTitle)
            .setContentText(message)
            .setColor(ContextCompat.getColor(context, R.color.notif_social_accent))
            .setSound(null)
            .setSilent(!vibrateEnabled)
            .setShowWhen(false)
            .setUsesChronometer(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .addAction(0, context.getString(R.string.snooze_five_min), snoozePendingIntent)
            .build()
    }

    /**
     * Brief silent confirmation notification shown when user taps `Snooze 5 min`.
     * Displays the exact requested quote without disturbing the persistent activity notification.
     */
    fun buildSnoozeConfirmationNotification(
        context: Context,
        activityType: ActivityType,
        activityDisplayName: String
    ): Notification {
        ensureChannels(context)
        val safeName = activityDisplayName.ifBlank { activityType.defaultDisplayName }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_flow_timer)
            .setContentTitle(context.getString(R.string.snooze_confirmation_quote))
            .setContentText("${context.getString(R.string.snooze_confirmation_subtitle)} • $safeName")
            .setColor(ContextCompat.getColor(context, R.color.notif_social_accent))
            .setSound(null)
            .setSilent(true)
            .setShowWhen(false)
            .setAutoCancel(true)
            .setTimeoutAfter(8_000L)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun postOrUpdateNotification(
        context: Context,
        session: LiveTimerSessionEntity,
        activityDisplayName: String,
        category: ActivityCategory = session.activityEnum().defaultCategory
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildNotification(context, session, activityDisplayName, category)
        runCatching {
            NotificationManagerCompat.from(context).notify(
                notificationIdFor(session.activityEnum()),
                notification
            )
        }
    }

    fun postSocialWarningNotification(
        context: Context,
        session: LiveTimerSessionEntity,
        activityDisplayName: String,
        warningIndex: Int,
        vibrateEnabled: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildSocialWarningNotification(
            context = context,
            session = session,
            activityDisplayName = activityDisplayName,
            warningIndex = warningIndex,
            vibrateEnabled = vibrateEnabled
        )
        runCatching {
            NotificationManagerCompat.from(context).notify(
                warningNotificationIdFor(session.activityEnum()),
                notification
            )
        }
    }

    fun postSnoozeConfirmation(
        context: Context,
        activityType: ActivityType,
        activityDisplayName: String
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildSnoozeConfirmationNotification(context, activityType, activityDisplayName)
        runCatching {
            NotificationManagerCompat.from(context).notify(
                snoozeConfirmNotificationIdFor(activityType),
                notification
            )
        }
    }

    fun cancelNotificationForActivity(context: Context, activityType: ActivityType) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(notificationIdFor(activityType))
            nm.cancel(warningNotificationIdFor(activityType))
            nm.cancel(snoozeConfirmNotificationIdFor(activityType))
        }
    }

    fun cancelWarningForActivity(context: Context, activityType: ActivityType) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(warningNotificationIdFor(activityType))
        }
    }

    fun cancelLegacyNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(LEGACY_NOTIFICATION_ID)
        }
    }

    /**
     * Cancels all activity Flow State notifications and warnings.
     */
    fun cancelAllNotifications(context: Context) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(LEGACY_NOTIFICATION_ID)
            for (type in ActivityType.entries) {
                nm.cancel(notificationIdFor(type))
                nm.cancel(warningNotificationIdFor(type))
                nm.cancel(snoozeConfirmNotificationIdFor(type))
            }
        }
    }

    /**
     * Idempotently reconciles every activity's notification against Room's persisted state.
     */
    fun syncAllNotifications(
        context: Context,
        visibleSessions: List<LiveTimerSessionEntity>,
        configs: Map<ActivityType, ActivityConfig>
    ) {
        cancelLegacyNotification(context)
        val byActivity = LinkedHashMap<ActivityType, LiveTimerSessionEntity>()
        for (session in visibleSessions) {
            val type = session.activityEnum()
            val existing = byActivity[type]
            if (existing == null || session.statusEnum() == TimerStatus.RUNNING || session.updatedAt > existing.updatedAt) {
                byActivity[type] = session
            }
        }

        for (type in ActivityType.entries) {
            val session = byActivity[type]
            if (session == null) {
                cancelNotificationForActivity(context, type)
            } else {
                val cfg = configs[type]
                postOrUpdateNotification(
                    context = context,
                    session = session,
                    activityDisplayName = cfg?.displayName ?: type.defaultDisplayName,
                    category = cfg?.category ?: type.defaultCategory
                )
            }
        }
    }
}
