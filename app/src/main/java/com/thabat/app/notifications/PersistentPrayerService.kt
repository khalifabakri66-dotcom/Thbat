package com.thabat.app.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.thabat.app.R
import com.thabat.app.data.calendar.UpcomingIslamicEvent
import com.thabat.app.data.location.SudanCityCatalog
import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.data.settings.ThabatPreferencesStore
import com.thabat.app.data.birthday.BirthdayCalculator
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.PrayerName
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class PersistentPrayerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val updateTask = object : Runnable {
        override fun run() {
            updateNotification()
            handler.postDelayed(this, 60_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ThabatNotifications.createChannels(this)
        val initial = buildNotification("جاري تجهيز بيانات الصلاة…")
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIFICATION_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIFICATION_ID, initial)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!ThabatPreferencesStore.load(this).persistentNotificationEnabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        handler.removeCallbacks(updateTask)
        handler.post(updateTask)
        return START_STICKY
    }

    private fun updateNotification() {
        val prefs = ThabatPreferencesStore.load(this)
        if (!prefs.persistentNotificationEnabled) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        val cityId = ThabatPreferencesStore.selectedCityId(this)
        val city = SudanCityCatalog.cities.firstOrNull { it.id == cityId } ?: DefaultLocation.alHasahisa
        val zone = ZoneId.of(city.timeZoneId)
        val now = LocalDateTime.now(zone)
        val calc = PrayerTimesCalculator()
        val next = sequenceOf(now.toLocalDate(), now.toLocalDate().plusDays(1))
            .flatMap { calc.calculate(it, city, prefs.asrRuleId, prefs.prayerAdjustments).times.asSequence() }
            .filter { it.prayer != PrayerName.SUNRISE }
            .firstOrNull { it.dateTime.isAfter(now) }
        val time = next?.dateTime?.format(DateTimeFormatter.ofPattern("hh:mm a", Locale("ar"))) ?: "--:--"
        val hijri = java.time.chrono.HijrahDate.from(now.toLocalDate().plusDays(prefs.hijriOffsetDays.toLong()))
        val hijriText = "${hijri.get(java.time.temporal.ChronoField.DAY_OF_MONTH)}/${hijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)}/${hijri.get(java.time.temporal.ChronoField.YEAR)} هـ"
        val event = UpcomingIslamicEvent.next(now.toLocalDate(), prefs.hijriOffsetDays)
        val birthday = if (prefs.birthdayMonth in 1..12 && prefs.birthdayDay > 0) BirthdayCalculator.next(prefs.birthdayMonth, prefs.birthdayDay, now.toLocalDate()) else null
        val weekday = now.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale("ar"))
        val remaining = next?.let { java.time.Duration.between(now, it.dateTime).seconds.coerceAtLeast(0) } ?: 0L
        val countdown = String.format(Locale.ROOT, "%02d:%02d:%02d", remaining / 3600, (remaining % 3600) / 60, remaining % 60)
        val expanded = buildString {
            append("اليوم الشرعي: ").append(weekday).append(" • التاريخ الهجري: ").append(hijriText)
            append("\nالصلاة القادمة: ").append(next?.prayer?.arabicName ?: "غير متاحة").append(" — ").append(time).append(" • ").append(countdown)
            append("\nالمناسبة: ").append(if (prefs.islamicEventsEnabled) event?.name ?: "لا توجد" else "متوقفة")
            append("\nعيد الميلاد: ").append(birthday?.let { "باقي ${it.daysRemaining} يوم" } ?: "غير محدد")
        }
        val manager = androidx.core.app.NotificationManagerCompat.from(this)
        runCatching { manager.notify(NOTIFICATION_ID, buildNotification(expanded)) }
    }

    private fun buildNotification(text: String): android.app.Notification =
        NotificationCompat.Builder(this, ThabatNotifications.PERSISTENT_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_thabat)
            .setContentTitle("ثبات • الصلاة القادمة")
            .setContentText(text.substringBefore('\n'))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

    override fun onDestroy() {
        handler.removeCallbacks(updateTask)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 7101
        fun start(context: Context) {
            val intent = Intent(context, PersistentPrayerService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            }
        }
        fun stop(context: Context) {
            context.stopService(Intent(context, PersistentPrayerService::class.java))
        }
    }
}
