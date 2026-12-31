package com.thabat.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.thabat.app.R
import com.thabat.app.data.settings.ThabatPreferencesStore
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object BirthdayReminderScheduler {
    const val ACTION_BIRTHDAY = "com.thabat.app.ACTION_BIRTHDAY_REMINDER"
    private const val REQUEST_CODE = 4201

    fun schedule(context: Context) {
        val prefs = ThabatPreferencesStore.load(context)
        cancel(context)
        if (!prefs.birthdayReminderEnabled || prefs.birthdayMonth !in 1..12 || prefs.birthdayDay !in 1..31) return
        val now = LocalDateTime.now()
        val target = (0..8).asSequence()
            .mapNotNull { offset -> runCatching { LocalDate.of(now.year + offset, prefs.birthdayMonth, prefs.birthdayDay) }.getOrNull() }
            .map { it.atTime(LocalTime.of(9, 0)) }
            .firstOrNull { it.isAfter(now) } ?: return
        val intent = Intent(context, BirthdayReminderReceiver::class.java).apply { action = ACTION_BIRTHDAY }
        val pending = PendingIntent.getBroadcast(context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }

    fun cancel(context: Context) {
        val intent = Intent(context, BirthdayReminderReceiver::class.java).apply { action = ACTION_BIRTHDAY }
        val pending = PendingIntent.getBroadcast(context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }
}

class BirthdayReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = ThabatPreferencesStore.load(context)
        if (prefs.birthdayReminderEnabled) {
            ThabatNotifications.createChannels(context)
            val notification = NotificationCompat.Builder(context, ThabatNotifications.SHORT_ALERT_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_thabat)
                .setContentTitle("ثبات • عيد ميلاد سعيد")
                .setContentText("نسأل الله لك عاماً مباركاً في طاعته.")
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            runCatching { NotificationManagerCompat.from(context).notify(5201, notification) }
        }
        BirthdayReminderScheduler.schedule(context)
    }
}
