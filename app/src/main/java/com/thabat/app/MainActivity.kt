package com.thabat.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.thabat.app.ui.theme.ThabatTypography
import com.thabat.app.data.location.SudanCityCatalog
import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.data.calendar.HijriCalendarRepository
import com.thabat.app.data.calendar.HijriDateDisplay
import com.thabat.app.data.calendar.UpcomingIslamicEvent
import com.thabat.app.data.birthday.BirthdayCalculator
import com.thabat.app.data.settings.ThabatPreferences
import com.thabat.app.data.settings.ThabatPreferencesStore
import com.thabat.app.domain.model.CityLocation
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.PrayerName
import com.thabat.app.audio.AdhanAudioPlayer
import com.thabat.app.notifications.PrayerAlarmScheduler
import com.thabat.app.notifications.PersistentPrayerService
import com.thabat.app.notifications.ThabatNotifications
import com.thabat.app.notifications.BirthdayReminderScheduler
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Emerald = Color(0xFF123F32)
private val DeepEmerald = Color(0xFF0B2C24)
private val Gold = Color(0xFFD8B86A)
private val Cream = Color(0xFFF7F3E8)
private val Muted = Color(0xFF64756D)
private const val PREFS_NAME = "thabat_local_settings"
private const val SELECTED_CITY_KEY = "selected_city_id"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThabatNotifications.createChannels(this)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 9001)
        }
        setContent { ThabatApp() }
    }
}

@Composable
private fun ThabatApp() {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var selectedCityId by remember {
        mutableStateOf(preferences.getString(SELECTED_CITY_KEY, DefaultLocation.alHasahisa.id) ?: DefaultLocation.alHasahisa.id)
    }
    val selectedCity = remember(selectedCityId) {
        SudanCityCatalog.cities.firstOrNull { it.id == selectedCityId } ?: DefaultLocation.alHasahisa
    }
    var appSettings by remember { mutableStateOf(ThabatPreferencesStore.load(context)) }
    var showSettings by remember { mutableStateOf(false) }

    fun saveCity(city: CityLocation) {
        selectedCityId = city.id
        preferences.edit().putString(SELECTED_CITY_KEY, city.id).apply()
    }
    fun saveSettings(value: ThabatPreferences) {
        appSettings = value
        ThabatPreferencesStore.save(context, value)
    }

    LaunchedEffect(selectedCityId, appSettings) {
        PrayerAlarmScheduler.scheduleNext(context, selectedCityId, appSettings)
        BirthdayReminderScheduler.schedule(context)
        if (appSettings.persistentNotificationEnabled) PersistentPrayerService.start(context) else PersistentPrayerService.stop(context)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(typography = ThabatTypography) {
            Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                if (showSettings) {
                    AppSettingsScreen(
                        selectedCity = selectedCity,
                        settings = appSettings,
                        onCitySelected = ::saveCity,
                        onSettingsChanged = ::saveSettings,
                        onBack = { showSettings = false }
                    )
                } else {
                    HomeScreen(
                        selectedCity = selectedCity,
                        settings = appSettings,
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    selectedCity: CityLocation,
    settings: ThabatPreferences,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val zone = remember(selectedCity.timeZoneId) { ZoneId.of(selectedCity.timeZoneId) }
    var now by remember(selectedCity.id) { mutableStateOf(LocalDateTime.now(zone)) }
    LaunchedEffect(selectedCity.id) {
        while (true) {
            now = LocalDateTime.now(zone)
            delay(1_000)
        }
    }
    val schedule = remember(selectedCity.id, now.toLocalDate(), settings.asrRuleId, settings.prayerAdjustments) {
        runCatching {
            PrayerTimesCalculator().calculate(now.toLocalDate(), selectedCity, settings.asrRuleId, settings.prayerAdjustments)
        }.getOrNull()
    }
    val nextPrayer = schedule?.times
        ?.filter { it.prayer != PrayerName.SUNRISE }
        ?.firstOrNull { it.dateTime.isAfter(now) }
        ?: runCatching {
            PrayerTimesCalculator().calculate(now.toLocalDate().plusDays(1), selectedCity, settings.asrRuleId, settings.prayerAdjustments)
                .times.first { it.prayer == PrayerName.FAJR }
        }.getOrNull()
    var hijriDate by remember { mutableStateOf<HijriDateDisplay?>(null) }
    LaunchedEffect(now.toLocalDate(), settings.hijriOffsetDays) {
        hijriDate = HijriCalendarRepository.load(context, now.toLocalDate(), settings.hijriOffsetDays)
    }
    val nextEvent = remember(now.toLocalDate(), settings.hijriOffsetDays) {
        if (settings.islamicEventsEnabled) UpcomingIslamicEvent.next(now.toLocalDate(), settings.hijriOffsetDays) else null
    }
    val birthday = remember(now.toLocalDate(), settings.birthdayMonth, settings.birthdayDay) {
        if (settings.birthdayMonth in 1..12 && settings.birthdayDay > 0)
            BirthdayCalculator.next(settings.birthdayMonth, settings.birthdayDay, now.toLocalDate())
        else null
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale("ar")) }

    Column(
        modifier = Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ثبات", color = Emerald, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text("على طاعة الله .. دوماً", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Emerald)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("يومك عامر بذكر الله", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Text("موقعك المختار", color = Gold, fontSize = 12.sp)
                Text("${selectedCity.cityName}، ${selectedCity.stateName}", color = Color.White, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                Text("التاريخ الهجري", color = Gold, fontSize = 12.sp)
                Text(hijriDate?.formattedArabic ?: "جارٍ تحميل التاريخ الهجري…", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(hijriDate?.sourceLabel ?: "مرجع أم القرى", color = Gold, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionCard(
            title = "الصلاة القادمة",
            value = nextPrayer?.let { "${it.prayer.arabicName} — ${it.dateTime.format(timeFormatter)}" } ?: "تعذر حساب موعد الصلاة",
            detail = nextPrayer?.let { "المتبقي: ${formatCountdown(Duration.between(now, it.dateTime))}" } ?: "طريقة الحساب: رابطة العالم الإسلامي"
        )
        Spacer(Modifier.height(12.dp))
        if (schedule != null) {
            PrayerScheduleCard(schedule = schedule.times, formatter = timeFormatter)
            Spacer(Modifier.height(12.dp))
        }
        SectionCard(
            title = "المناسبة الإسلامية القادمة",
            value = nextEvent?.name ?: "عرض المناسبات متوقف",
            detail = nextEvent?.let { "التاريخ المتوقع: ${it.date} • ${it.hijriLabel} • قابل للاختلاف برؤية الهلال" } ?: "يمكن تفعيل المناسبات من الإعدادات"
        )
        Spacer(Modifier.height(12.dp))
        SectionCard(
            title = "عيد الميلاد",
            value = birthday?.let { "باقي ${it.daysRemaining} يوم" } ?: "لم يُضف تاريخ",
            detail = birthday?.let { "الموعد القادم: ${it.nextDate}" } ?: "إضافة اليوم والشهر اختيارية من الإعدادات"
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
            shape = RoundedCornerShape(14.dp)
        ) { Text("الإعدادات", color = Color.White) }
        Spacer(Modifier.height(12.dp))
        Text("المواقيت محسوبة محلياً وفق طريقة رابطة العالم الإسلامي.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PrayerScheduleCard(schedule: List<com.thabat.app.domain.model.PrayerTime>, formatter: DateTimeFormatter) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("مواقيت اليوم", color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            schedule.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(item.prayer.arabicName, color = DeepEmerald, fontSize = 13.sp)
                    Text(item.dateTime.format(formatter), color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, value: String, detail: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text(value, color = DeepEmerald, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Muted, fontSize = 11.sp)
        }
    }
}

private fun formatCountdown(duration: Duration): String {
    val seconds = duration.seconds.coerceAtLeast(0)
    val days = seconds / 86_400
    val hours = (seconds % 86_400) / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainingSeconds = seconds % 60
    return buildString {
        if (days > 0) append("$days يوم ")
        append(String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remainingSeconds))
    }
}
