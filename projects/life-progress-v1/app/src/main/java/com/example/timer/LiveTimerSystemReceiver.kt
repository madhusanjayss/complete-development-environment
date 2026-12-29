package com.example.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles system lifecycle events relevant to the live timer and current-day time budget:
 * - On `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`, restores the ongoing timer foreground service
 *   where Android permits, or posts a safe fallback notification if background FGS launch is
 *   restricted on Android 12+.
 * - On `TIME_SET`, `TIMEZONE_CHANGED`, and `DATE_CHANGED`, notifies [LocalClockSignal] so
 *   unallocated time and midnight boundaries recalculate immediately.
 */
class LiveTimerSystemReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext

        when (action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                LocalClockSignal.notifyClockChanged()
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                LocalClockSignal.notifyClockChanged()
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val settingsDataStore = SettingsDataStore(appContext)
                        val timer = settingsDataStore.getActiveTimerOnce() ?: return@launch
                        val settings = settingsDataStore.settingsFlow.first()
                        val displayName = settings.configFor(timer.activityType).displayName
                        val started = LiveTimerService.syncWithTimerState(
                            context = appContext,
                            timer = timer,
                            activityDisplayName = displayName
                        )
                        if (!started) {
                            // Android 12+ background FGS restriction prevented auto-starting; surface
                            // a compliant notification whose Pause/Resume action or tap resumes FGS.
                            LiveTimerNotificationHelper.showRecoveryNotification(
                                context = appContext,
                                activityDisplayName = displayName,
                                isPaused = timer.isPaused
                            )
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
