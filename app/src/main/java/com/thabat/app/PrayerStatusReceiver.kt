package com.thabat.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.thabat.app.data.defaultCity
import com.thabat.app.data.sudanStates
import com.thabat.app.data.prayer.PrayerEngine
import java.time.ZoneId
import java.time.ZonedDateTime

private const val ACTION_REFRESH = "com.thabat.app.action.REFRESH_PRAYER_STATUS"
private const val ACTION_PRAYER_ALERT = "com.thabat.app.action.PRAYER_ALERT"
private const val PRAYER_CHANNEL = "thabat_adhan_alerts"
private const val PRAYER_ALERT_ID = 5202

object PrayerStatusScheduler {
    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences("thabat_clean_preferences", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("persistent", false)) return
        val cityName = prefs.getString("city", defaultCity.name) ?: defaultCity.name
        val city = sudanStates.flatMap { it.cities }.firstOrNull { it.name == cityName } ?: defaultCity
        val zone = ZoneId.of("Africa/Khartoum")
        val next = PrayerEngine(zone).nextPrayer(ZonedDateTime.now(zone), city)
        val trigger = next.dateTime.atZone(zone).toInstant().toEpochMilli() + 1500L
        val intent = Intent(context, PrayerStatusReceiver::class.java).setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(context, 5201, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }
    fun cancel(context: Context) {
        val intent = Intent(context, PrayerStatusReceiver::class.java).setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(context, 5201, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) ?: return
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }
}

object PrayerAlertScheduler {
    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences("thabat_clean_preferences", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("prayer_alerts", false)) return
        val cityName = prefs.getString("city", defaultCity.name) ?: defaultCity.name
        val city = sudanStates.flatMap { it.cities }.firstOrNull { it.name == cityName } ?: defaultCity
        val zone = ZoneId.of("Africa/Khartoum")
        val next = PrayerEngine(zone).nextPrayer(ZonedDateTime.now(zone), city)
        val intent = Intent(context, PrayerStatusReceiver::class.java).setAction(ACTION_PRAYER_ALERT)
            .putExtra("prayer_name", next.name.arabic)
        val pending = PendingIntent.getBroadcast(context, 5202, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val trigger = next.dateTime.atZone(zone).toInstant().toEpochMilli() + 1200L
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }
    fun cancel(context: Context) {
        val intent = Intent(context, PrayerStatusReceiver::class.java).setAction(ACTION_PRAYER_ALERT)
        val pending = PendingIntent.getBroadcast(context, 5202, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) ?: return
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }
}

internal fun ensureThabatNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT < 26) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (manager.getNotificationChannel("thabat_prayer_status") == null) {
        manager.createNotificationChannel(NotificationChannel("thabat_prayer_status", "الإشعار الدائم", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "الصلاة القادمة والوقت المتبقي"
            setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
            enableVibration(false)
        })
    }
    if (manager.getNotificationChannel(PRAYER_CHANNEL) == null) {
        val sound = Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_haram_makki}")
        manager.createNotificationChannel(NotificationChannel(PRAYER_CHANNEL, "أذان الصلوات", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "أذان الحرم عند دخول وقت الصلاة"
            setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        })
    }
}

class PrayerStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("thabat_clean_preferences", Context.MODE_PRIVATE)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ensureThabatNotificationChannels(context)
                if (prefs.getBoolean("persistent", false)) {
                    refreshStatusNotification(context)
                    PrayerStatusScheduler.schedule(context)
                }
                if (prefs.getBoolean("prayer_alerts", false)) PrayerAlertScheduler.schedule(context)
            }
            ACTION_REFRESH -> {
                if (prefs.getBoolean("persistent", false)) {
                    refreshStatusNotification(context)
                    PrayerStatusScheduler.schedule(context)
                }
            }
            ACTION_PRAYER_ALERT -> {
                if (prefs.getBoolean("prayer_alerts", false)) {
                    ensureThabatNotificationChannels(context)
                    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    val contentIntent = launch?.let {
                        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    }
                    val notification = NotificationCompat.Builder(context, PRAYER_CHANNEL)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("حان وقت صلاة ${intent.getStringExtra("prayer_name") ?: "الصلاة"}")
                        .setContentText("حيّ على الصلاة")
                        .setAutoCancel(true)
                        .setContentIntent(contentIntent)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .build()
                    runCatching { NotificationManagerCompat.from(context).notify(PRAYER_ALERT_ID, notification) }
                    PrayerAlertScheduler.schedule(context)
                }
            }
        }
    }
}
