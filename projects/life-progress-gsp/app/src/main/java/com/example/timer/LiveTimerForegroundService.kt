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
import com.example.model.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Genuine Android Foreground Service keeping the live timer's persistent "Flow State"
 * notification active while the user navigates away, locks the screen, or swipes the app
 * from Recents (subject to OS force-stop & OEM battery restrictions).
 *
 * Uses NO continuous background ticking loop or wake locks: elapsed active duration is
 * always computed mathematically from persisted Room timestamps.
 */
class LiveTimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SYNC_OR_RESTORE
        when (action) {
            ACTION_STOP -> {
                stopForegroundAndSelf()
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
            val active = coordinator.getCurrentActiveEntity()

            if (active == null || !active.statusEnum().isActive) {
                LiveTimerNotificationHelper.cancelNotification(applicationContext)
                stopForegroundAndSelf(stopId)
                return@launch
            }

            val displayName = coordinator.getDisplayName(active.activityEnum())
            promoteToForeground(active, displayName)
        }
    }

    private fun promoteToForeground(
        session: LiveTimerSessionEntity,
        displayName: String
    ) {
        val notification = LiveTimerNotificationHelper.buildNotification(
            context = applicationContext,
            session = session,
            activityDisplayName = displayName
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    LiveTimerNotificationHelper.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(LiveTimerNotificationHelper.NOTIFICATION_ID, notification)
            }
        }.onFailure {
            // Fallback to normal ongoing notification if OS denies FGS launch in a restricted state
            LiveTimerNotificationHelper.postOrUpdateNotification(
                context = applicationContext,
                session = session,
                activityDisplayName = displayName
            )
        }
    }

    private fun stopForegroundAndSelf(startId: Int? = null) {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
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

        /**
         * Ensures the foreground service matches the persisted Room active timer session.
         * Safe against duplicate service instances (re-uses the single running service instance).
         */
        fun startOrSync(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LiveTimerForegroundService::class.java).apply {
                action = ACTION_SYNC_OR_RESTORE
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure {
                // In case the process is currently background-restricted on Android 12+
                runCatching { appCtx.startService(intent) }
            }
        }

        fun syncState(context: Context, allowStartForeground: Boolean = true) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LiveTimerForegroundService::class.java).apply {
                action = ACTION_SYNC_OR_RESTORE
            }
            if (allowStartForeground) {
                startOrSync(appCtx)
            } else {
                runCatching { appCtx.startService(intent) }
            }
        }

        fun stopService(context: Context) {
            val appCtx = context.applicationContext
            LiveTimerNotificationHelper.cancelNotification(appCtx)
            val intent = Intent(appCtx, LiveTimerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { appCtx.stopService(intent) }
        }
    }
}
