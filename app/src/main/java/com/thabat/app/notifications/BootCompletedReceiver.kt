package com.thabat.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.thabat.app.data.settings.ThabatPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val appContext = context.applicationContext
        ThabatNotifications.createChannels(appContext)

        // Restore alarms independently: a scheduling failure must not prevent notification recovery.
        runCatching { PrayerAlarmScheduler.scheduleNext(appContext) }
            .onFailure { Log.e("ThabatBoot", "Unable to restore prayer alarm", it) }
        runCatching { BirthdayReminderScheduler.schedule(appContext) }
            .onFailure { Log.e("ThabatBoot", "Unable to restore birthday reminder", it) }

        val settings = ThabatPreferencesStore.load(appContext)
        if (!settings.persistentNotificationEnabled) return

        // show() performs suspendable calendar work. Keep the broadcast alive until it has posted.
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                PersistentStatusNotification.show(
                    appContext,
                    ThabatPreferencesStore.selectedCityId(appContext),
                    settings
                )
            } catch (error: Exception) {
                Log.e("ThabatBoot", "Unable to restore persistent status notification", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
