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
import com.example.model.TimerStatus

/**
 * Builds and manages the minimal, ongoing "Flow State" live timer notification.
 *
 * Strict UI contract:
 * - Displays ONLY the activity name, the text "Flow State", and ONE control button on the far right.
 * - The single button dynamically toggles between "Pause" (when RUNNING) and "Resume" (when PAUSED).
 * - NEVER displays elapsed time, remaining time, duration, countdown, chronometer, or timestamps.
 * - Uses a lightweight SystemUI ViewFlipper cross-fade on "Flow State" when RUNNING, and immediately
 *   swaps to a static TextView (hiding the ViewFlipper) when PAUSED so the animation stops cleanly.
 */
object LiveTimerNotificationHelper {

    const val CHANNEL_ID = "live_timer_flow_state_channel"
    const val NOTIFICATION_ID = 41001

    const val ACTION_PAUSE = "com.example.timer.ACTION_PAUSE"
    const val ACTION_RESUME = "com.example.timer.ACTION_RESUME"
    const val EXTRA_SESSION_ID = "com.example.timer.EXTRA_SESSION_ID"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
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
        activityDisplayName: String
    ): Notification {
        ensureChannel(context)
        val isRunning = session.statusEnum() == TimerStatus.RUNNING
        val safeTitle = activityDisplayName.ifBlank { session.activityEnum().defaultDisplayName }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_SESSION_ID, session.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actionAction = if (isRunning) ACTION_PAUSE else ACTION_RESUME
        val actionRequestCode = if (isRunning) 101 else 102
        val actionIntent = Intent(context, LiveTimerActionReceiver::class.java).apply {
            action = actionAction
            putExtra(EXTRA_SESSION_ID, session.id)
        }
        val actionPendingIntent = PendingIntent.getBroadcast(
            context,
            actionRequestCode,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val customViews = RemoteViews(context.packageName, R.layout.notification_live_timer).apply {
            setTextViewText(R.id.timer_activity_name, safeTitle)
            if (isRunning) {
                setViewVisibility(R.id.flow_state_flipper, View.VISIBLE)
                setViewVisibility(R.id.flow_state_static, View.GONE)
                setTextViewText(R.id.timer_action_button, context.getString(R.string.timer_action_pause))
                setTextColor(
                    R.id.timer_action_button,
                    ContextCompat.getColor(context, R.color.notif_pause_btn_text)
                )
                setInt(R.id.timer_action_button, "setBackgroundResource", R.drawable.bg_notif_pause_pill)
                setContentDescription(
                    R.id.timer_action_button,
                    context.getString(R.string.timer_action_pause)
                )
            } else {
                setViewVisibility(R.id.flow_state_flipper, View.GONE)
                setViewVisibility(R.id.flow_state_static, View.VISIBLE)
                setTextViewText(R.id.timer_action_button, context.getString(R.string.timer_action_resume))
                setTextColor(
                    R.id.timer_action_button,
                    ContextCompat.getColor(context, R.color.notif_resume_btn_text)
                )
                setInt(R.id.timer_action_button, "setBackgroundResource", R.drawable.bg_notif_resume_pill)
                setContentDescription(
                    R.id.timer_action_button,
                    context.getString(R.string.timer_action_resume)
                )
            }
            setOnClickPendingIntent(R.id.timer_action_button, actionPendingIntent)
        }

        // Strict privacy & minimalism: no chronometer, no when timestamp, no duration, no extra buttons.
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_flow_timer)
            .setContentTitle(safeTitle)
            .setContentText(context.getString(R.string.flow_state_label))
            .setCustomContentView(customViews)
            .setCustomBigContentView(customViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setUsesChronometer(false)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun postOrUpdateNotification(
        context: Context,
        session: LiveTimerSessionEntity,
        activityDisplayName: String
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildNotification(context, session, activityDisplayName)
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancelNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
