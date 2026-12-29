package com.example.timer

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.SettingsDataStore
import com.example.model.ActiveSessionTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Genuine Android Foreground Service for live activity timer tracking.
 *
 * Architecture & reliability:
 * - Reads and writes the exact same DataStore-backed [ActiveSessionTimer] used by MainViewModel
 *   (single source of truth; no duplicate timer state).
 * - Uses timestamp-based persistence, never a repeating Handler or Compose coroutine loop.
 * - Immediately promotes itself to foreground with an ongoing notification displaying the activity
 *   name, Flow State, and ONE dynamic Pause/Resume action (never elapsed time or duration).
 * - Returns [START_STICKY] so the OS can restore it after low-memory process kill when permitted,
 *   and does not stop in [onTaskRemoved] so swiping away from Recents preserves active tracking.
 * - Gracefully handles Android 12+ foreground service launch restrictions.
 */
class LiveTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val actionMutex = Mutex()

    private lateinit var settingsDataStore: SettingsDataStore
    private var stateObserverJob: Job? = null
    private var isForegroundPromoted = false

    @Volatile
    private var lastActivityName: String? = null

    @Volatile
    private var lastIsPaused: Boolean = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        settingsDataStore = SettingsDataStore(applicationContext)
        LiveTimerNotificationHelper.createNotificationChannel(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isRunning = true
        val action = intent?.action

        if (action == LiveTimerNotificationHelper.ACTION_STOP_SERVICE) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        // Promote to foreground immediately to satisfy Android 8+ startForegroundService() timing.
        val extraName = intent?.getStringExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_NAME)
        val extraPaused = intent?.getBooleanExtra(LiveTimerNotificationHelper.EXTRA_IS_PAUSED, lastIsPaused)
            ?: lastIsPaused
        val initialTitle = extraName?.takeIf { it.isNotBlank() }
            ?: lastActivityName
            ?: getString(com.example.R.string.app_name)
        val initialNotification = LiveTimerNotificationHelper.buildOngoingNotification(
            context = applicationContext,
            activityDisplayName = initialTitle,
            isPaused = extraPaused,
            ongoing = true
        )
        val promoted = promoteToForeground(initialNotification)
        if (!promoted) {
            // System denied foreground promotion (e.g., strict background restriction).
            stopSelf()
            return START_NOT_STICKY
        }

        lastActivityName = initialTitle
        lastIsPaused = extraPaused

        when (action) {
            LiveTimerNotificationHelper.ACTION_PAUSE -> {
                serviceScope.launch {
                    handlePauseAction()
                    ensureObservingTimerState()
                }
            }
            LiveTimerNotificationHelper.ACTION_RESUME -> {
                serviceScope.launch {
                    handleResumeAction()
                    ensureObservingTimerState()
                }
            }
            else -> {
                // ACTION_START_OR_SYNC or null (START_STICKY restart after process death)
                ensureObservingTimerState()
            }
        }

        return START_STICKY
    }

    private suspend fun handlePauseAction() = actionMutex.withLock {
        val updated = settingsDataStore.pauseActiveTimer(System.currentTimeMillis())
        if (updated == null) {
            stopForegroundAndSelf()
            return@withLock
        }
        val settings = settingsDataStore.settingsFlow.first()
        val displayName = settings.configFor(updated.activityType).displayName
        applyNotificationState(displayName, updated.isPaused)
        LocalClockSignal.notifyClockChanged()
    }

    private suspend fun handleResumeAction() = actionMutex.withLock {
        val updated = settingsDataStore.resumeActiveTimer(System.currentTimeMillis())
        if (updated == null) {
            stopForegroundAndSelf()
            return@withLock
        }
        val settings = settingsDataStore.settingsFlow.first()
        val displayName = settings.configFor(updated.activityType).displayName
        applyNotificationState(displayName, updated.isPaused)
        LocalClockSignal.notifyClockChanged()
    }

    /**
     * Singleton reactive observer keeping the ongoing notification strictly synchronized with the
     * single persisted [ActiveSessionTimer] and activity display names.
     */
    private fun ensureObservingTimerState() {
        if (stateObserverJob?.isActive == true) return
        stateObserverJob = serviceScope.launch {
            combine(
                settingsDataStore.activeTimerFlow,
                settingsDataStore.settingsFlow
            ) { timer, settings ->
                timer to settings
            }.collect { (timer, settings) ->
                if (timer == null) {
                    stopForegroundAndSelf()
                    return@collect
                }
                val displayName = settings.configFor(timer.activityType).displayName
                applyNotificationState(displayName, timer.isPaused)
            }
        }
    }

    private fun applyNotificationState(displayName: String, isPaused: Boolean) {
        lastActivityName = displayName
        lastIsPaused = isPaused
        val notification = LiveTimerNotificationHelper.buildOngoingNotification(
            context = applicationContext,
            activityDisplayName = displayName,
            isPaused = isPaused,
            ongoing = true
        )
        if (!isForegroundPromoted) {
            promoteToForeground(notification)
        } else {
            LiveTimerNotificationHelper.updateNotification(
                context = applicationContext,
                activityDisplayName = displayName,
                isPaused = isPaused
            )
        }
    }

    private fun promoteToForeground(notification: Notification): Boolean {
        return try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                LiveTimerNotificationHelper.NOTIFICATION_ID,
                notification,
                fgsType
            )
            isForegroundPromoted = true
            true
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e is ForegroundServiceStartNotAllowedException
            ) {
                false
            } else if (e is SecurityException || e is IllegalStateException) {
                false
            } else {
                throw e
            }
        }
    }

    private fun stopForegroundAndSelf() {
        isRunning = false
        isForegroundPromoted = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        LiveTimerNotificationHelper.cancelNotification(applicationContext)
        stopSelf()
    }

    /**
     * Explicitly preserves the running foreground service when the user swipes the app away from
     * Recents. Note: Android Force Stop and OEM aggressive battery killers can still terminate the
     * process outside an app's control.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Intentionally do NOT call stopSelf() here.
    }

    override fun onDestroy() {
        isRunning = false
        isForegroundPromoted = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
            internal set

        /**
         * Synchronizes the foreground service with [timer], preventing duplicate service launches.
         * Returns `true` if the service is running or was started successfully; returns `false`
         * when Android background FGS launch restrictions prevent starting right now.
         */
        fun syncWithTimerState(
            context: Context,
            timer: ActiveSessionTimer?,
            activityDisplayName: String? = null
        ): Boolean {
            val appContext = context.applicationContext
            if (timer == null) {
                stop(appContext)
                return false
            }

            if (isRunning) {
                // Already active: its DataStore Flow observer will update the notification.
                // Sending an explicit refresh intent is skipped to avoid duplicate start requests.
                return true
            }

            val intent = Intent(appContext, LiveTimerService::class.java).apply {
                action = LiveTimerNotificationHelper.ACTION_START_OR_SYNC
                if (!activityDisplayName.isNullOrBlank()) {
                    putExtra(LiveTimerNotificationHelper.EXTRA_ACTIVITY_NAME, activityDisplayName)
                }
                putExtra(LiveTimerNotificationHelper.EXTRA_IS_PAUSED, timer.isPaused)
            }
            return try {
                ContextCompat.startForegroundService(appContext, intent)
                true
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    e is ForegroundServiceStartNotAllowedException
                ) {
                    false
                } else if (e is SecurityException || e is IllegalStateException) {
                    false
                } else {
                    throw e
                }
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            isRunning = false
            runCatching {
                appContext.stopService(Intent(appContext, LiveTimerService::class.java))
            }
            LiveTimerNotificationHelper.cancelNotification(appContext)
        }
    }
}
