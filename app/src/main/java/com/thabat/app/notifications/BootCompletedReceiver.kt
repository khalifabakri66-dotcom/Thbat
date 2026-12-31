package com.thabat.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.thabat.app.data.settings.ThabatPreferencesStore

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ThabatNotifications.createChannels(context)
            PrayerAlarmScheduler.scheduleNext(context)
            if (ThabatPreferencesStore.load(context).persistentNotificationEnabled) {
                PersistentPrayerService.start(context)
            }
        }
    }
}
