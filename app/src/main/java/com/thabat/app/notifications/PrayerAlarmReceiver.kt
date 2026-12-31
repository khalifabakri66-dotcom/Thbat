package com.thabat.app.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.thabat.app.AdhanFullScreenActivity
import com.thabat.app.R
import com.thabat.app.data.settings.ThabatPreferencesStore

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = ThabatPreferencesStore.load(context)
        val prayerId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID) ?: return
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        if (settings.prayerAlertsEnabled && settings.enabledAdhanPrayerIds.contains(prayerId)) {
            ThabatNotifications.createChannels(context)
            val screenIntent = Intent(context, AdhanFullScreenActivity::class.java).apply {
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val fullScreen = PendingIntent.getActivity(context, 5101, screenIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(context, ThabatNotifications.PRAYER_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_thabat)
                .setContentTitle("حان الآن وقت صلاة $prayerName")
                .setContentText("ثبات • على طاعة الله دوماً")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(fullScreen)
                .setFullScreenIntent(fullScreen, true)
                .addAction(0, "فتح شاشة الأذان", fullScreen)
                .build()
            runCatching { NotificationManagerCompat.from(context).notify(5101, notification) }
        }
        PrayerAlarmScheduler.scheduleNext(context)
    }
}
