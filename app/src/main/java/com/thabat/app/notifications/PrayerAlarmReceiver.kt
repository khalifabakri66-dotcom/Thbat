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
                putExtra("play_adhan", settings.fullAdhanEnabled)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val fullScreen = PendingIntent.getActivity(context, 5101, screenIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val channel = if (settings.fullAdhanEnabled) ThabatNotifications.PRAYER_CHANNEL else ThabatNotifications.SHORT_ALERT_CHANNEL
            val notificationBuilder = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_thabat)
                .setContentTitle("حان الآن وقت صلاة $prayerName")
                .setContentText("ثبات • على طاعة الله دوماً")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(fullScreen)
                .addAction(0, "فتح شاشة الأذان", fullScreen)
            if (settings.fullScreenAdhanEnabled) notificationBuilder.setFullScreenIntent(fullScreen, true)
            val notification = notificationBuilder.build()
            runCatching { NotificationManagerCompat.from(context).notify(5101, notification) }
        }
        PrayerAlarmScheduler.scheduleNext(context)
    }
}
