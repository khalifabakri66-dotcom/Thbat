package com.thabat.app.notifications

import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.widget.RemoteViews
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.thabat.app.R
import com.thabat.app.data.location.SudanCityCatalog
import com.thabat.app.data.calendar.HijriCalendarRepository
import com.thabat.app.data.calendar.UpcomingIslamicEvent
import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.data.settings.ThabatPreferences
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.PrayerName
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object PersistentStatusNotification {
    private fun westernDigits(value: String): String = value
        .replace(Regex("[\\u0660-\\u0669]")) { (it.value[0].code - 0x0660).toString() }
        .replace(Regex("[\\u06F0-\\u06F9]")) { (it.value[0].code - 0x06F0).toString() }

    const val NOTIFICATION_ID = 5200
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    suspend fun show(context: Context, cityId: String, settings: ThabatPreferences) {
        val notificationManager = NotificationManagerCompat.from(context)
        if (!settings.persistentNotificationEnabled) {
            notificationManager.cancel(NOTIFICATION_ID)
            return
        }
        // Android 13+ requires runtime permission. Do not silently swallow a rejected post.
        if (!notificationManager.areNotificationsEnabled()) return
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        ThabatNotifications.createChannels(context)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val persistentChannel = channel.getNotificationChannel(ThabatNotifications.PERSISTENT_CHANNEL)
            if (persistentChannel == null || persistentChannel.importance == android.app.NotificationManager.IMPORTANCE_NONE) {
                Log.e("ThabatNotification", "Persistent notification channel is missing or disabled")
                return
            }
        }

        // Keep a fully designed fallback visible even if live prayer/date calculation fails.
        // It uses the exact same compact and expanded layouts as the live notification.
        val fallbackIntent = Intent(context, com.thabat.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fallbackPendingIntent = PendingIntent.getActivity(
            context, NOTIFICATION_ID, fallbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fallbackCompact = RemoteViews(context.packageName, R.layout.notification_persistent).apply {
            setTextViewText(R.id.notification_hijri, "ثبات • جارٍ تحديث التاريخ")
            setTextViewText(R.id.notification_hijri_day, "--")
            setTextViewText(R.id.notification_prayer_name, "الصلاة القادمة")
            setTextViewText(R.id.notification_prayer_value, "جارٍ تحديث بيانات الصلاة")
            setTextViewText(R.id.notification_prayer_icon, "۞")
            setTextViewText(R.id.notification_prayer_time, "--:--")
            setTextViewText(R.id.notification_remaining, "--:--:--")
            setTextViewText(R.id.notification_remaining_label, "الوقت المتبقي")
            setProgressBar(R.id.notification_progress, 1000, 0, false)
        }
        val fallbackExpanded = RemoteViews(context.packageName, R.layout.notification_persistent_expanded).apply {
            setTextViewText(R.id.notification_hijri, "ثبات • جارٍ تحديث التاريخ")
            setTextViewText(R.id.notification_prayer_name, "الصلاة القادمة")
            setTextViewText(R.id.notification_prayer_value, "جارٍ تحديث بيانات الصلاة")
            setTextViewText(R.id.notification_prayer_icon, "۞")
            setTextViewText(R.id.notification_prayer_time, "--:--")
            setTextViewText(R.id.notification_remaining, "--:--:--")
            setTextViewText(R.id.notification_remaining_label, "الوقت المتبقي")
            setProgressBar(R.id.notification_progress, 1000, 0, false)
            setTextViewText(R.id.notification_event_title, "المناسبة القادمة")
            setTextViewText(R.id.notification_event_name, "جارٍ تحديث بيانات المناسبة")
            setTextViewText(R.id.notification_event_units, "يوم • ساعة • دقيقة")
            setTextViewText(R.id.notification_event_countdown, "-- • -- • --")
            setProgressBar(R.id.notification_event_progress, 1000, 0, false)
        }
        val fallback = NotificationCompat.Builder(context, ThabatNotifications.PERSISTENT_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_thabat)
            .setContentTitle("ثبات")
            .setContentText("جارٍ تحديث مواقيت الصلاة")
            .setContentIntent(fallbackPendingIntent)
            .setCustomContentView(fallbackCompact)
            .setCustomBigContentView(fallbackExpanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager.notify(NOTIFICATION_ID, fallback)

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

        val maghribToday = todayTimes.firstOrNull { it.prayer == PrayerName.MAGHRIB }?.dateTime
        val religiousDate = if (maghribToday != null && !now.isBefore(maghribToday)) {
            now.toLocalDate().plusDays(1)
        } else now.toLocalDate()
        val hijriDate = HijriCalendarRepository.load(context, religiousDate, settings.hijriOffsetDays)
        val hijriLabel = westernDigits("${hijriDate.day} ${hijriMonths.getOrElse(hijriDate.month - 1) { "الشهر" }}")
        val weekday = religiousDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale("ar"))

        val remaining = nextPrayer?.let { Duration.between(now, it.dateTime).coerceAtLeast(Duration.ZERO) }
        val remainingLabel = remaining?.let { formatRemainingClock(it) } ?: "--:--:--"
        val previousPrayer = todayTimes.lastOrNull { it.prayer != PrayerName.SUNRISE && !it.dateTime.isAfter(now) }
        val intervalStart = previousPrayer?.dateTime ?: now
        val totalSeconds = nextPrayer?.let { Duration.between(intervalStart, it.dateTime).seconds } ?: 0L
        val elapsedSeconds = Duration.between(intervalStart, now).seconds.coerceAtLeast(0)
        val progress = if (totalSeconds > 0) ((elapsedSeconds.toDouble() / totalSeconds) * 1000).toInt().coerceIn(0, 1000) else 0

        // The upcoming Islamic event is shown only in the expanded notification.
        val upcomingEvent = if (settings.islamicEventsEnabled) {
            UpcomingIslamicEvent.next(now.toLocalDate(), settings.hijriOffsetDays)
        } else null
        val previousEvent = if (upcomingEvent != null) {
            UpcomingIslamicEvent.next(now.toLocalDate().minusDays(370), settings.hijriOffsetDays)
                ?.takeIf { !it.date.isAfter(now.toLocalDate()) && it.date.isBefore(upcomingEvent.date) }
        } else null
        val eventStart = previousEvent?.date?.atStartOfDay() ?: now
        val eventEnd = upcomingEvent?.date?.atStartOfDay()
        val eventRemaining = eventEnd?.let { Duration.between(now, it).coerceAtLeast(Duration.ZERO) }
        val eventCountdown = eventRemaining?.let { formatEventCountdown(it) } ?: "لا توجد مناسبة متاحة"
        val eventTotalSeconds = if (eventEnd != null) Duration.between(eventStart, eventEnd).seconds else 0L
        val eventElapsedSeconds = Duration.between(eventStart, now).seconds.coerceAtLeast(0)
        val eventProgress = if (eventTotalSeconds > 0L) {
            ((eventElapsedSeconds.toDouble() / eventTotalSeconds) * 1000).toInt().coerceIn(0, 1000)
        } else 0

        val compact = RemoteViews(context.packageName, R.layout.notification_persistent).apply {
            val fontStyle = when (settings.fontFamily) {
                "NASKH" -> R.style.NotificationFontNaskh
                "SCHEHERAZADE" -> R.style.NotificationFontScheherazade
                "RUQAA" -> R.style.NotificationFontRuqaa
                "KATIBEH" -> R.style.NotificationFontKatibeh
                "THOLOTH" -> R.style.NotificationFontTholoth
                else -> R.style.NotificationFontKufi
            }
            val textIds = intArrayOf(
                R.id.notification_hijri,
                R.id.notification_hijri_day,
                R.id.notification_prayer_time,
                R.id.notification_prayer_name,
                R.id.notification_prayer_value,
                R.id.notification_prayer_icon,
                R.id.notification_remaining,
                R.id.notification_remaining_label
            )
            textIds.forEach { setInt(it, "setTextAppearance", fontStyle) }
            val scale = (settings.fontSizeSp.coerceIn(12, 24) / 14f).coerceIn(0.86f, 1.36f)
            setTextViewTextSize(R.id.notification_hijri, android.util.TypedValue.COMPLEX_UNIT_SP, (12f * scale).coerceIn(11f, 16f))
            setTextViewTextSize(R.id.notification_prayer_time, android.util.TypedValue.COMPLEX_UNIT_SP, (28f * scale).coerceIn(23f, 36f))
            setTextViewTextSize(R.id.notification_prayer_name, android.util.TypedValue.COMPLEX_UNIT_SP, (12f * scale).coerceIn(11f, 16f))
            setTextViewTextSize(R.id.notification_prayer_value, android.util.TypedValue.COMPLEX_UNIT_SP, (21f * scale).coerceIn(18f, 27f))
            setTextViewTextSize(R.id.notification_remaining, android.util.TypedValue.COMPLEX_UNIT_SP, (20f * scale).coerceIn(17f, 25f))
            setTextViewTextSize(R.id.notification_remaining_label, android.util.TypedValue.COMPLEX_UNIT_SP, (12f * scale).coerceIn(11f, 16f))
            setTextViewText(R.id.notification_hijri, "$weekday • ${hijriMonths.getOrElse(hijriDate.month - 1) { "الشهر" }}")
            setTextViewText(R.id.notification_hijri_day, westernDigits(hijriDate.day.toString()))
            setTextViewText(R.id.notification_prayer_name, "الصلاة القادمة")
            setTextViewText(R.id.notification_prayer_value, nextPrayer?.prayer?.arabicName?.let { "صلاة $it" } ?: "غير متاحة")
            setTextViewText(R.id.notification_prayer_icon, when (nextPrayer?.prayer) {
                PrayerName.FAJR -> "☀"
                PrayerName.DHUHR -> "☼"
                PrayerName.ASR -> "◷"
                PrayerName.MAGHRIB -> "◒"
                PrayerName.ISHA -> "☾"
                PrayerName.SUNRISE -> "☀"
                null -> "۞"
            })
            setTextViewText(R.id.notification_prayer_time, nextPrayer?.dateTime?.format(timeFormatter) ?: "--:--")
            if (remaining != null) {
                val base = SystemClock.elapsedRealtime() + remaining.toMillis()
                setChronometer(R.id.notification_remaining, base, "%s", true)
                setChronometerCountDown(R.id.notification_remaining, true)
            } else {
                setTextViewText(R.id.notification_remaining, "--:--:--")
            }
            setProgressBar(R.id.notification_progress, 1000, progress, false)
        }

        val expanded = RemoteViews(context.packageName, R.layout.notification_persistent_expanded).apply {
            val fontStyle = when (settings.fontFamily) {
                "NASKH" -> R.style.NotificationFontNaskh
                "SCHEHERAZADE" -> R.style.NotificationFontScheherazade
                "RUQAA" -> R.style.NotificationFontRuqaa
                "KATIBEH" -> R.style.NotificationFontKatibeh
                "THOLOTH" -> R.style.NotificationFontTholoth
                else -> R.style.NotificationFontKufi
            }
            intArrayOf(
                R.id.notification_hijri,
                R.id.notification_hijri_day,
                R.id.notification_prayer_time,
                R.id.notification_prayer_name,
                R.id.notification_prayer_value,
                R.id.notification_prayer_icon,
                R.id.notification_remaining,
                R.id.notification_remaining_label,
                R.id.notification_event_title,
                R.id.notification_event_name,
                R.id.notification_event_units,
                R.id.notification_event_countdown
            ).forEach { setInt(it, "setTextAppearance", fontStyle) }
            val scale = (settings.fontSizeSp.coerceIn(12, 24) / 14f).coerceIn(0.86f, 1.36f)
            setTextViewTextSize(R.id.notification_event_title, android.util.TypedValue.COMPLEX_UNIT_SP, (12f * scale).coerceIn(11f, 16f))
            setTextViewTextSize(R.id.notification_event_name, android.util.TypedValue.COMPLEX_UNIT_SP, (18f * scale).coerceIn(16f, 23f))
            setTextViewTextSize(R.id.notification_event_countdown, android.util.TypedValue.COMPLEX_UNIT_SP, (14f * scale).coerceIn(12f, 19f))
            setTextViewText(R.id.notification_event_title, "المناسبة القادمة")
            setTextViewText(R.id.notification_event_name, upcomingEvent?.name ?: "لا توجد مناسبة متاحة")
            setTextViewText(R.id.notification_event_units, "يوم • ساعة • دقيقة")
            setTextViewText(R.id.notification_event_countdown, eventCountdown)
            setProgressBar(R.id.notification_event_progress, 1000, eventProgress, false)
            if (upcomingEvent == null) {
                setViewVisibility(R.id.notification_event_progress, android.view.View.GONE)
                setViewVisibility(R.id.notification_event_countdown, android.view.View.GONE)
            } else {
                setViewVisibility(R.id.notification_event_progress, android.view.View.VISIBLE)
                setViewVisibility(R.id.notification_event_countdown, android.view.View.VISIBLE)
            }
        }

        // The complete notification surface opens the app's home screen.
        val notification = NotificationCompat.Builder(context, ThabatNotifications.PERSISTENT_CHANNEL)
            .setContentIntent(fallbackPendingIntent)
            .setSmallIcon(R.drawable.ic_stat_thabat)
            .setContentTitle("ثبات")
            .setContentText("${nextPrayer?.prayer?.arabicName ?: "الصلاة القادمة"} • ${nextPrayer?.dateTime?.format(timeFormatter) ?: "--:--"}")
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun formatEventCountdown(duration: Duration): String {
        val totalMinutes = duration.toMinutes().coerceAtLeast(0)
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60
        return "${westernDigits(days.toString())} • " +
            String.format(Locale.ROOT, "%02d • %02d", hours, minutes)
    }

    private fun formatRemainingClock(duration: Duration): String {
        val seconds = duration.seconds.coerceAtLeast(0)
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainder = seconds % 60
        return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remainder)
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
