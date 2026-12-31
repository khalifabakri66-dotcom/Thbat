package com.thabat.app.notifications

import android.content.Context
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.thabat.app.R
import com.thabat.app.data.location.SudanCityCatalog
import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.data.settings.ThabatPreferences
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.PrayerName
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

object PersistentStatusNotification {
    const val NOTIFICATION_ID = 5200
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun show(context: Context, cityId: String, settings: ThabatPreferences) {
        if (!settings.persistentNotificationEnabled) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }

        val baseCity = SudanCityCatalog.cities.firstOrNull { it.id == cityId } ?: DefaultLocation.alHasahisa
        val city = if (settings.manualLatitude != null && settings.manualLongitude != null) {
            baseCity.copy(latitude = settings.manualLatitude, longitude = settings.manualLongitude)
        } else baseCity
        val zone = ZoneId.of(city.timeZoneId)
        val now = LocalDateTime.now(zone)
        val calculator = PrayerTimesCalculator()

        fun timesFor(date: java.time.LocalDate) = calculator.calculate(date, city, settings.asrRuleId, emptyMap())
            .times.map { item ->
                val manual = settings.manualPrayerTimes[item.prayer.name]
                val parsed = manual?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
                if (parsed == null) item else item.copy(
                    dateTime = item.dateTime.withHour(parsed.hour).withMinute(parsed.minute).withSecond(0)
                )
            }

        val todayTimes = timesFor(now.toLocalDate())
        val nextPrayer = todayTimes.firstOrNull {
            it.prayer != PrayerName.SUNRISE && it.dateTime.isAfter(now)
        } ?: timesFor(now.toLocalDate().plusDays(1)).firstOrNull { it.prayer == PrayerName.FAJR }

        val hijri = HijrahDate.from(now.toLocalDate())
        val hijriDay = hijri.get(ChronoField.DAY_OF_MONTH)
        val hijriMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
        val hijriYear = hijri.get(ChronoField.YEAR)
        val hijriLabel = "$hijriDay ${hijriMonths.getOrElse(hijriMonth - 1) { "الشهر" }} $hijriYear هـ"

        val nextLine = nextPrayer?.let {
            val remaining = Duration.between(now, it.dateTime)
            "الصلاة القادمة: ${it.prayer.arabicName} — ${it.dateTime.format(timeFormatter)} (بعد ${formatRemaining(remaining)})"
        } ?: "تعذر تحديد الصلاة القادمة"
        val prayerLines = todayTimes
            .filter { it.prayer != PrayerName.SUNRISE }
            .joinToString("  •  ") { "${it.prayer.arabicName}: ${it.dateTime.format(timeFormatter)}" }
        val details = buildString {
            append(nextLine)
            append("\nاليوم الشرعي: ")
            append(hijriLabel)
            append("\nالمدينة: ")
            append(city.cityName)
            append("، ")
            append(city.stateName)
            append("\nمواقيت اليوم: ")
            append(prayerLines)
        }

        val notification = NotificationCompat.Builder(context, ThabatNotifications.PERSISTENT_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_thabat)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.drawable.ic_thabat_brand))
            .setContentTitle(nextLine)
            .setContentText("اليوم الشرعي: $hijriLabel • ${city.cityName}")
            .setSubText("ثبات")
            .setStyle(NotificationCompat.BigTextStyle().bigText(details).setBigContentTitle("ثبات • مواقيت الصلاة"))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
    }

    private fun formatRemaining(duration: Duration): String {
        val minutes = duration.toMinutes().coerceAtLeast(0)
        val hours = minutes / 60
        val remainder = minutes % 60
        return when {
            hours > 0 && remainder > 0 -> "$hours س و$remainder د"
            hours > 0 -> "$hours ساعة"
            else -> "$remainder دقيقة"
        }
    }
}
