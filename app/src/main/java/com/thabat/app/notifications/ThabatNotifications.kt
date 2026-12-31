package com.thabat.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build

object ThabatNotifications {
    const val PRAYER_CHANNEL = "thabat_prayer_alerts"
    const val SHORT_ALERT_CHANNEL = "thabat_short_alerts"
    const val PERSISTENT_CHANNEL = "thabat_persistent_status_v2"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val prayer = NotificationChannel(PRAYER_CHANNEL, "تنبيهات الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "تنبيه عند دخول وقت الصلاة"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            val sound = Uri.parse("android.resource://${context.packageName}/raw/adhan_haram_makki")
            val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            setSound(sound, attributes)
        }
        val shortAlert = NotificationChannel(SHORT_ALERT_CHANNEL, "تنبيه صوتي مختصر للصلاة", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "تنبيه مختصر عند دخول وقت الصلاة"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(prayer)
        manager.createNotificationChannel(shortAlert)
        val persistent = NotificationChannel(PERSISTENT_CHANNEL, "إشعار ثبات الثابت", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "معلومات مختصرة عن تطبيق ثبات مع تنبيه صوتي عند ظهوره"
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, attributes)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(persistent)
    }
}
