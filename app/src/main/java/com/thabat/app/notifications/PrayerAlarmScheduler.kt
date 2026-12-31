package com.thabat.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.thabat.app.data.location.SudanCityCatalog
import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.data.settings.ThabatPreferences
import com.thabat.app.data.settings.ThabatPreferencesStore
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.PrayerName
import java.time.LocalDateTime
import java.time.ZoneId

object PrayerAlarmScheduler {
    const val ACTION_PRAYER_ALARM = "com.thabat.app.ACTION_PRAYER_ALARM"
    const val EXTRA_PRAYER_ID = "prayer_id"
    const val EXTRA_PRAYER_NAME = "prayer_name"
    private const val REQUEST_CODE = 4101

    fun scheduleNext(context: Context, cityId: String? = null, settings: ThabatPreferences? = null) {
        val app = context.applicationContext
        val prefs = settings ?: ThabatPreferencesStore.load(app)
        if (!prefs.prayerAlertsEnabled) {
            cancel(app)
            return
        }
        cancel(app)
        if (prefs.enabledAdhanPrayerIds.isEmpty()) return
        val selectedId = cityId ?: ThabatPreferencesStore.selectedCityId(app)
        val baseCity = SudanCityCatalog.cities.firstOrNull { it.id == selectedId } ?: DefaultLocation.alHasahisa
        val city = if (prefs.manualLatitude != null && prefs.manualLongitude != null) baseCity.copy(latitude = prefs.manualLatitude, longitude = prefs.manualLongitude) else baseCity
        val zone = ZoneId.of(city.timeZoneId)
        val now = LocalDateTime.now(zone)
        val calculator = PrayerTimesCalculator()
        val next = sequenceOf(now.toLocalDate(), now.toLocalDate().plusDays(1))
            .flatMap { date ->
                calculator.calculate(date, city, prefs.asrRuleId, emptyMap()).times.map { item ->
                    val manual = prefs.manualPrayerTimes[item.prayer.name]
                    val parsed = manual?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
                    if (parsed == null) item else item.copy(dateTime = item.dateTime.withHour(parsed.hour).withMinute(parsed.minute).withSecond(0))
                }.asSequence()
            }
            .filter { it.prayer != PrayerName.SUNRISE }
            .firstOrNull { it.dateTime.isAfter(now) && prefs.enabledAdhanPrayerIds.contains(it.prayer.name) }
            ?: return
        val triggerAt = next.dateTime.atZone(zone).toInstant().toEpochMilli()
        val intent = Intent(app, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER_ID, next.prayer.name)
            putExtra(EXTRA_PRAYER_NAME, next.prayer.arabicName)
        }
        val pending = PendingIntent.getBroadcast(app, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancel(context: Context) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_PRAYER_ALARM }
        val pending = PendingIntent.getBroadcast(context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }
}
