package com.example.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.LiveTimerSessionEntity
import com.example.data.SettingsDataStore
import com.example.model.ActivityCategory
import com.example.model.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Single Android Foreground Service backing the active RUNNING Flow State timer while keeping
 * separate ongoing status notifications synchronized for other tracked activities.
 *
 * Strictly uses ONE foreground service instance:
 * - Hosts the currently RUNNING activity under its stable per-activity notification ID.
 * - Posts/updates separate ongoing notifications for every other visible STOPPED activity.
 * - When no activity is RUNNING, detaches cleanly (`STOP_FOREGROUND_DETACH`) so STOPPED
 *   activity notifications remain visible with `Resume` controls.
 * - Ensures any active SOCIAL_MEDIA alarm is scheduled after process recreation.
 */
class LiveTimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SYNC_OR_RESTORE
        when (action) {
            ACTION_STOP -> {
                stopForegroundAndSelf(detach = false)
                return START_NOT_STICKY
            }
            ACTION_DETACH -> {
                stopForegroundAndSelf(detach = true)
                return START_NOT_STICKY
            }
            else -> {
                refreshFromPersistedState(stopId = startId)
            }
        }
        return START_STICKY
    }

    private fun refreshFromPersistedState(stopId: Int) {
        serviceScope.launch {
            val coordinator = LiveTimerCoordinator.fromContext(applicationContext)
            coordinator.migrateLegacyTimerIfNeeded()
            val settings = SettingsDataStore(applicationContext).settingsFlow.first()
            val visible = coordinator.getNotificationSessionsOnce()

            LiveTimerNotificationHelper.cancelLegacyNotification(applicationContext)

            val running = visible.firstOrNull { it.statusEnum() == TimerStatus.RUNNING }

            // Reconcile every non-running visible notification & dismiss cleared ones
            LiveTimerNotificationHelper.syncAllNotifications(
                context = applicationContext,
                visibleSessions = visible,
                configs = settings.activityConfigs
            )

            if (running == null) {
                // Keep any STOPPED activity notifications detached and visible, free the FGS
                val hasStopped = visible.any { it.notificationVisible }
                stopForegroundAndSelf(detach = hasStopped, startId = stopId)
                return@launch
            }

            // Ensure single silent 5-minute alarm exists for running social media session
            val cfg = settings.configFor(running.activityEnum())
            if (cfg.isSocialMedia) {
                val nowMs = System.currentTimeMillis()
                val scheduledAt = running.nextReminderAtMillis?.takeIf { it > nowMs + 1_000L }
                    ?: (nowMs + SocialMediaReminderScheduler.REMINDER_INTERVAL_MS).also {
                        coordinator.updateReminderState(running.id, it, running.reminderCount)
                    }
                SocialMediaReminderScheduler.scheduleNextWarning(applicationContext, running, scheduledAt)
            }

            promoteToForeground(
                session = running,
                displayName = cfg.displayName,
                category = cfg.category
            )
        }
    }

    private fun promoteToForeground(
        session: LiveTimerSessionEntity,
        displayName: String,
        category: ActivityCategory
    ) {
        val notificationId = LiveTimerNotificationHelper.notificationIdFor(session.activityEnum())
        val notification = LiveTimerNotificationHelper.buildNotification(
            context = applicationContext,
            session = session,
            activityDisplayName = displayName,
            category = category
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    notificationId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(notificationId, notification)
            }
        }.onFailure {
            LiveTimerNotificationHelper.postOrUpdateNotification(
                context = applicationContext,
                session = session,
                activityDisplayName = displayName,
                category = category
            )
        }
    }

    private fun stopForegroundAndSelf(detach: Boolean, startId: Int? = null) {
        runCatching {
            val mode = if (detach) {
                ServiceCompat.STOP_FOREGROUND_DETACH
            } else {
                ServiceCompat.STOP_FOREGROUND_REMOVE
            }
            ServiceCompat.stopForeground(this, mode)
        }
        if (startId != null) {
            stopSelf(startId)
        } else {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC_OR_RESTORE = "com.example.timer.ACTION_SYNC_OR_RESTORE"
        const val ACTION_STOP = "com.example.timer.ACTION_STOP"
        const val ACTION_DETACH = "com.example.timer.ACTION_DETACH"

        fun startOrSync(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LiveTimerForegroundService::class.java).apply {
                action = ACTION_SYNC_OR_RESTORE
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure {
                runCatching { appCtx.startService(intent) }
            }
        }

        fun detachOrStopService(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LiveTimerForegroundService::class.java).apply {
                action = ACTION_DETACH
            }
            runCatching { appCtx.startService(intent) }
                .onFailure { runCatching { appCtx.stopService(intent) } }
        }

        fun stopService(context: Context) {
            val appCtx = context.applicationContext
            SocialMediaReminderScheduler.cancelAll(appCtx)
            LiveTimerNotificationHelper.cancelAllNotifications(appCtx)
            val intent = Intent(appCtx, LiveTimerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { appCtx.stopService(intent) }
        }
    }
}
