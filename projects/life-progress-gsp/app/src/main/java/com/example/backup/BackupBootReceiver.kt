package com.example.backup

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
 * Restores calendar-aligned WorkManager automatic backup schedules after device reboot,
 * timezone change, or system clock adjustment.
 */
class BackupBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settingsDataStore = SettingsDataStore(appContext)
                val cloudSettings = settingsDataStore.cloudBackupSettingsFlow.first()
                val account = settingsDataStore.googleAccountFlow.first()
                if (cloudSettings.autoBackupEnabled && account.isConnected) {
                    val nextMillis = BackupScheduler(appContext).scheduleFromSettings(cloudSettings)
                    settingsDataStore.updateNextScheduledBackup(nextMillis)
                }

                // Restore persistent live timer notification safely if a session is open
                val coordinator = com.example.timer.LiveTimerCoordinator.fromContext(appContext)
                coordinator.migrateLegacyTimerIfNeeded()
                val activeTimer = coordinator.getCurrentActiveEntity()
                if (activeTimer != null && activeTimer.statusEnum().isActive) {
                    val displayName = coordinator.getDisplayName(activeTimer.activityEnum())
                    com.example.timer.LiveTimerNotificationHelper.postOrUpdateNotification(
                        context = appContext,
                        session = activeTimer,
                        activityDisplayName = displayName
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
