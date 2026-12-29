package com.example.backup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsDataStore
import com.example.model.TimerStatus
import com.example.timer.LiveTimerCoordinator
import com.example.timer.LiveTimerNotificationHelper
import com.example.timer.SocialMediaReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores calendar-aligned WorkManager automatic backup schedules, persistent per-activity
 * Flow State notifications, and active social media 5-minute silent warning alarms after device
 * reboot, app update, timezone change, or system clock adjustment.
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

                // Restore all visible per-activity Flow State notifications
                val coordinator = LiveTimerCoordinator.fromContext(appContext)
                coordinator.migrateLegacyTimerIfNeeded()
                val appSettings = settingsDataStore.settingsFlow.first()
                val visible = coordinator.getNotificationSessionsOnce()
                LiveTimerNotificationHelper.syncAllNotifications(
                    context = appContext,
                    visibleSessions = visible,
                    configs = appSettings.activityConfigs
                )

                // Restore silent 5-minute warning alarm if a social media activity is currently RUNNING
                val running = visible.firstOrNull { it.statusEnum() == TimerStatus.RUNNING }
                if (running != null) {
                    val cfg = appSettings.configFor(running.activityEnum())
                    if (cfg.isSocialMedia) {
                        val nowMs = System.currentTimeMillis()
                        val nextAt = running.nextReminderAtMillis?.takeIf { it > nowMs + 1_000L }
                            ?: (nowMs + SocialMediaReminderScheduler.REMINDER_INTERVAL_MS).also {
                                coordinator.updateReminderState(running.id, it, running.reminderCount)
                            }
                        SocialMediaReminderScheduler.scheduleNextWarning(appContext, running, nextAt)
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
