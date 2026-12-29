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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Builds and manages the ongoing live-timer notification.
 *
 * Design guarantees:
 * - Always displays the activity name and Flow State.
 * - Never displays timer duration, elapsed time, chronometer, or start timestamp.
 * - Exposes exactly ONE dynamically changing action button: Pause while running, Resume while paused.
 * - Uses native-compatible visual differentiation (accent color and subtle status copy) rather than
 *   unsupported notification text animations or repeating Handler updates.
 */
object LiveTimerNotificationHelper {

    const val CHANNEL_ID = "life_progress_live_timer"
    const val NOTIFICATION_ID = 4102

    const val ACTION_START_OR_SYNC = "com.example.timer.ACTION_START_OR_SYNC"
    const val ACTION_PAUSE = "com.example.timer.ACTION_PAUSE"
    const val ACTION_RESUME = "com.example.timer.ACTION_RESUME"
    const val ACTION_STOP_SERVICE = "com.example.timer.ACTION_STOP_SERVICE"

    const val EXTRA_ACTIVITY_NAME = "extra_activity_name"
    const val EXTRA_IS_PAUSED = "extra_is_paused"

    const val REQUEST_CODE_CONTENT = 4101
    const val REQUEST_CODE_ACTION_TOGGLE = 4102

    private const val COLOR_RUNNING = 0xFF2D6A4F.toInt() // DeepForestGreen from app palette
    private const val COLOR_PAUSED = 0xFF737373.toInt()  // Neutral muted slate from app palette

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.timer_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.timer_notification_channel_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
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

    /**
     * Builds the ongoing live-timer notification with:
     * - Activity name as title
     * - Flow State status text (never any elapsed time or duration)
     * - Exactly ONE dynamic action: Pause (when running) or Resume (when paused)
     */
    fun buildOngoingNotification(
        context: Context,
        activityDisplayName: String,
        isPaused: Boolean,
        ongoing: Boolean = true
    ): Notification {
        createNotificationChannel(context)

        val safeTitle = activityDisplayName.trim().ifEmpty { context.getString(R.string.app_name) }
        val statusText = if (isPaused) {
            context.getString(R.string.timer_notification_flow_paused)
        } else {
            context.getString(R.string.timer_notification_flow_active)
        }
        val subText = if (isPaused) {
            context.getString(R.string.timer_notification_subtext_paused)
        } else {
            context.getString(R.string.timer_notification_subtext_active)
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_CONTENT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Exactly ONE dynamically switching Pause / Resume action
        val actionIntent = Intent(context, LiveTimerService::class.java).apply {
            action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
            putExtra(EXTRA_ACTIVITY_NAME, safeTitle)
            putExtra(EXTRA_IS_PAUSED, !isPaused)
        }
        val actionPendingIntent = buildServiceActionPendingIntent(context, actionIntent)
        val actionIcon = if (isPaused) R.drawable.ic_notif_play else R.drawable.ic_notif_pause
        val actionTitle = if (isPaused) {
            context.getString(R.string.timer_notification_action_resume)
        } else {
            context.getString(R.string.timer_notification_action_pause)
        }
        val singleAction = NotificationCompat.Action.Builder(
            actionIcon,
            actionTitle,
            actionPendingIntent
        ).build()

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(safeTitle)
            .setContentText(statusText)
            .setSubText(subText)
            .setColor(if (isPaused) COLOR_PAUSED else COLOR_RUNNING)
            .setContentIntent(contentIntent)
            .setOngoing(ongoing)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setUsesChronometer(false)
            .setShowWhen(false)
            .setWhen(0L)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(singleAction)
            .build()
    }

    /**
     * Posts a fallback ongoing-style recovery notification when Android 12+ background FGS launch
     * restrictions block immediate foreground service startup (for example, after device reboot).
     * Tapping the notification opens the app in foreground, or tapping the Pause/Resume action
     * triggers [LiveTimerService] under the notification-action exemption.
     */
    fun showRecoveryNotification(
        context: Context,
        activityDisplayName: String,
        isPaused: Boolean
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createNotificationChannel(context)
        val notification = buildOngoingNotification(
            context = context,
            activityDisplayName = activityDisplayName,
            isPaused = isPaused,
            ongoing = true
        )
        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun updateNotification(
        context: Context,
        activityDisplayName: String,
        isPaused: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildOngoingNotification(
            context = context,
            activityDisplayName = activityDisplayName,
            isPaused = isPaused,
            ongoing = true
        )
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancelNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    private fun buildServiceActionPendingIntent(
        context: Context,
        intent: Intent
    ): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, REQUEST_CODE_ACTION_TOGGLE, intent, flags)
        } else {
            PendingIntent.getService(context, REQUEST_CODE_ACTION_TOGGLE, intent, flags)
        }
    }
}
