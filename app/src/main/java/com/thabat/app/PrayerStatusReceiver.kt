package com.thabat.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.thabat.app.data.City
import com.thabat.app.data.defaultCity
import com.thabat.app.data.sudanStates
import com.thabat.app.data.prayer.PrayerEngine
import java.time.ZoneId
import java.time.ZonedDateTime

private const val ACTION_REFRESH = "com.thabat.app.action.REFRESH_PRAYER_STATUS"

object PrayerStatusScheduler {
    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences("thabat_clean_preferences", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("persistent", false)) return
        val cityName = prefs.getString("city", defaultCity.name) ?: defaultCity.name
        val city = sudanStates.flatMap { it.cities }.firstOrNull { it.name == cityName } ?: defaultCity
        val now = ZonedDateTime.now(ZoneId.of("Africa/Khartoum"))
        val next = PrayerEngine().nextPrayer(now, city)
        val trigger = next.dateTime.atZone(ZoneId.of("Africa/Khartoum")).toInstant().toEpochMilli() + 1500L
        val intent = Intent(context, PrayerStatusReceiver::class.java).setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(context, 5201, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }

    fun cancel(context: Context) {
        val intent = Intent(context, PrayerStatusReceiver::class.java).setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(context, 5201, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) ?: return
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }
}

class PrayerStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            intent.action != ACTION_REFRESH) return
        val prefs = context.getSharedPreferences("thabat_clean_preferences", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("persistent", false)) return
        refreshStatusNotification(context)
        PrayerStatusScheduler.schedule(context)
    }
}
