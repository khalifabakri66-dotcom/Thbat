package com.thabat.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.thabat.app.ui.theme.ThabatTypography
import com.thabat.app.ui.theme.ThabatNaskh
import com.thabat.app.ui.theme.ThabatKufi
import com.thabat.app.ui.theme.ThabatScheherazade
import com.thabat.app.ui.theme.ThabatRuqaa
import com.thabat.app.ui.theme.ThabatKatibeh
import com.thabat.app.ui.theme.ThabatTholoth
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
import com.thabat.app.notifications.ThabatNotifications
import com.thabat.app.notifications.PersistentStatusNotification
import com.thabat.app.notifications.BirthdayReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

private fun westernDigits(value: String): String = value
    .replace(Regex("[\\u0660-\\u0669]")) { (it.value[0].code - 0x0660).toString() }
    .replace(Regex("[\\u06F0-\\u06F9]")) { (it.value[0].code - 0x06F0).toString() }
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

    override fun onResume() {
        super.onResume()
        val settings = ThabatPreferencesStore.load(this)
        if (!settings.persistentNotificationEnabled) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        lifecycleScope.launch {
            runCatching {
                PersistentStatusNotification.show(
                    this@MainActivity,
                    ThabatPreferencesStore.selectedCityId(this@MainActivity),
                    settings
                )
            }.onFailure { android.util.Log.e("ThabatNotification", "Failed to publish persistent notification on resume", it) }
        }
    }

    // Re-publish the persistent notification immediately after runtime permission is granted.
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 9001 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            val settings = ThabatPreferencesStore.load(this)
            if (settings.persistentNotificationEnabled) {
                lifecycleScope.launch {
                    PersistentStatusNotification.show(
                        this@MainActivity,
                        ThabatPreferencesStore.selectedCityId(this@MainActivity),
                        settings
                    )
                }
            }
        }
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
    val effectiveCity = remember(selectedCity, appSettings.manualLatitude, appSettings.manualLongitude) {
        val lat = appSettings.manualLatitude
        val lon = appSettings.manualLongitude
        if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) selectedCity.copy(latitude = lat, longitude = lon) else selectedCity
    }
    var showSettings by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("HOME") }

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
        ThabatNotifications.createChannels(context)
        if (appSettings.persistentNotificationEnabled) {
            while (true) {
                runCatching {
                    PersistentStatusNotification.show(context, selectedCityId, appSettings)
                }.onFailure { android.util.Log.e("ThabatNotification", "Persistent notification update failed", it) }
                delay(15_000)
            }
        } else {
            NotificationManagerCompat.from(context).cancel(PersistentStatusNotification.NOTIFICATION_ID)
        }
    }

    val currentDensity = LocalDensity.current
    val adjustedDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * (appSettings.fontSizeSp / 16f)
    )
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides adjustedDensity
    ) {
        val family = when (appSettings.fontFamily) {
            "NASKH" -> ThabatNaskh
            "SCHEHERAZADE" -> ThabatScheherazade
            "RUQAA" -> ThabatRuqaa
            "KATIBEH" -> ThabatKatibeh
            "THOLOTH" -> ThabatTholoth
            else -> ThabatKufi
        }
        val typography = ThabatTypography.copy(
            bodyLarge = ThabatTypography.bodyLarge.copy(fontFamily = family),
            bodyMedium = ThabatTypography.bodyMedium.copy(fontFamily = family),
            bodySmall = ThabatTypography.bodySmall.copy(fontFamily = family),
            titleLarge = ThabatTypography.titleLarge.copy(fontFamily = family),
            titleMedium = ThabatTypography.titleMedium.copy(fontFamily = family)
        )
        val darkMode = when (appSettings.themeMode) {
            "DARK" -> true
            "LIGHT" -> false
            else -> isSystemInDarkTheme()
        }
        val scheme = if (darkMode) darkColorScheme(
            primary = Color(0xFF9AD9B8), onPrimary = Color(0xFF08251B),
            background = Color(0xFF101A16), onBackground = Color(0xFFF1F5F1),
            surface = Color(0xFF1A2821), onSurface = Color(0xFFF1F5F1),
            surfaceVariant = Color(0xFF26372F), onSurfaceVariant = Color(0xFFCAD7CE),
            primaryContainer = MaterialTheme.colorScheme.primaryContainer, onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer, secondary = Color(0xFFE8C66F)
        ) else lightColorScheme(
            primary = Emerald, onPrimary = Color.White,
            background = Cream, onBackground = DeepEmerald,
            surface = Color.White, onSurface = DeepEmerald,
            surfaceVariant = Color(0xFFF0F2EC), onSurfaceVariant = Color(0xFF46584F),
            primaryContainer = Color(0xFFFFFEFC), onPrimaryContainer = DeepEmerald, secondary = Color(0xFFB18B3B)
        )
        MaterialTheme(colorScheme = scheme, typography = typography) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (showSettings) {
                    AppSettingsScreen(
                        selectedCity = selectedCity,
                        settings = appSettings,
                        onCitySelected = ::saveCity,
                        onSettingsChanged = ::saveSettings,
                        onBack = { showSettings = false }
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (selectedTab == "QURAN") QuranScreen()
                            else HomeScreen(
                                selectedCity = effectiveCity,
                                settings = appSettings,
                                onOpenSettings = { showSettings = true },
                                onSettingsChanged = ::saveSettings
                            )
                        }
                        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                            Row(modifier = Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).fillMaxSize().clickable { selectedTab = "HOME" }
                                    .background(if (selectedTab == "HOME") MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text("⌂", fontSize = 21.sp, color = MaterialTheme.colorScheme.primary)
                                    Text("الرئيسية", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f).fillMaxSize().clickable { selectedTab = "QURAN" }
                                    .background(if (selectedTab == "QURAN") MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text("۞", fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                    Text("القرآن", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    selectedCity: CityLocation,
    settings: ThabatPreferences,
    onOpenSettings: () -> Unit,
    onSettingsChanged: (ThabatPreferences) -> Unit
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
    val effectiveTimes = schedule?.times?.map { item ->
        val manual = settings.manualPrayerTimes[item.prayer.name]
        val parsed = manual?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
        if (parsed == null) item else item.copy(dateTime = item.dateTime.withHour(parsed.hour).withMinute(parsed.minute).withSecond(0))
    }
    val nextPrayer = effectiveTimes
        ?.filter { it.prayer != PrayerName.SUNRISE }
        ?.firstOrNull { it.dateTime.isAfter(now) }
        ?: runCatching {
            PrayerTimesCalculator().calculate(now.toLocalDate().plusDays(1), selectedCity, settings.asrRuleId, settings.prayerAdjustments)
                .times.first { it.prayer == PrayerName.FAJR }
        }.getOrNull()
    val maghribTime = effectiveTimes?.firstOrNull { it.prayer == PrayerName.MAGHRIB }?.dateTime
    // The religious day rolls over at Maghrib, not at midnight.
    val religiousDate = if (maghribTime != null && !now.isBefore(maghribTime)) now.toLocalDate().plusDays(1) else now.toLocalDate()
    var hijriDate by remember { mutableStateOf<HijriDateDisplay?>(null) }
    LaunchedEffect(religiousDate, settings.hijriOffsetDays) {
        hijriDate = HijriCalendarRepository.load(context, religiousDate, settings.hijriOffsetDays)
    }
    val nextEvent = remember(now.toLocalDate(), settings.hijriOffsetDays) {
        if (settings.islamicEventsEnabled) UpcomingIslamicEvent.next(now.toLocalDate(), settings.hijriOffsetDays) else null
    }
    val birthday = remember(now.toLocalDate(), settings.birthdayMonth, settings.birthdayDay, settings.birthdayYear) {
        if (settings.birthdayYear in 1900..2100 && settings.birthdayMonth in 1..12 && settings.birthdayDay > 0)
            BirthdayCalculator.nextHijri(settings.birthdayYear, settings.birthdayMonth, settings.birthdayDay, now.toLocalDate())
        else null
    }
    // Keep all displayed clock times in 12-hour format with Western digits and AM/PM.
    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale.US) }
    var selectedPrayerId by remember { mutableStateOf<String?>(null) }
    var editedPrayerTime by remember { mutableStateOf("") }
    val prayerLabel = schedule?.times?.firstOrNull { it.prayer.name == selectedPrayerId }?.prayer?.arabicName ?: "الصلاة"

    if (selectedPrayerId != null) {
        AlertDialog(
            onDismissRequest = { selectedPrayerId = null },
            title = { Text("تعديل وقت $prayerLabel") },
            text = { OutlinedTextField(value = editedPrayerTime, onValueChange = { editedPrayerTime = it }, label = { Text("الوقت بنظام 12 ساعة (مثال: 07:30 PM)") }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                val id = selectedPrayerId
                val parsed = runCatching { java.time.LocalTime.parse(editedPrayerTime, DateTimeFormatter.ofPattern("hh:mm a", Locale.US)) }.getOrNull()
                if (id != null && parsed != null) onSettingsChanged(settings.copy(manualPrayerTimes = settings.manualPrayerTimes + (id to parsed.toString())))
                selectedPrayerId = null
            }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { selectedPrayerId = null }) { Text("إلغاء") } }
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Column(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalAlignment = Alignment.End
            ) {
                Text("ثبات", color = MaterialTheme.colorScheme.primary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("على طاعة الله .. دوماً", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1)
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Text("⚙", color = MaterialTheme.colorScheme.secondary, fontSize = 27.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        val previousPrayerTime = effectiveTimes?.lastOrNull { it.prayer != PrayerName.SUNRISE && !it.dateTime.isAfter(now) }
        val countdown = nextPrayer?.let { Duration.between(now, it.dateTime).coerceAtLeast(Duration.ZERO) }
        val totalInterval = if (previousPrayerTime != null && nextPrayer != null) Duration.between(previousPrayerTime.dateTime, nextPrayer.dateTime).seconds else 0L
        val elapsedInterval = if (previousPrayerTime != null) Duration.between(previousPrayerTime.dateTime, now).seconds.coerceAtLeast(0) else 0L
        val progress = if (totalInterval > 0) (elapsedInterval.toFloat() / totalInterval.toFloat()).coerceIn(0f, 1f) else 0f
        MainPrayerHeroCard(
            city = "${selectedCity.cityName}، ${selectedCity.stateName}",
            religiousDay = religiousDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale("ar")),
            hijriDate = westernDigits(hijriDate?.formattedArabic ?: "جارٍ تحميل التاريخ الهجري…"),
            nextPrayerName = nextPrayer?.prayer?.arabicName ?: "غير متاحة",
            nextPrayerTime = nextPrayer?.dateTime?.format(timeFormatter) ?: "--:--",
            countdown = countdown?.let { formatCountdown(it) } ?: "--:--:--",
            progress = progress
        )
        Spacer(Modifier.height(14.dp))
        if (schedule != null) {
            PrayerScheduleCard(schedule = effectiveTimes ?: schedule.times, nextPrayer = nextPrayer?.prayer, onPrayerClick = { prayerTime ->
                // Manual per-prayer time editing is handled by the dialog below.
                selectedPrayerId = prayerTime.prayer.name
                editedPrayerTime = prayerTime.dateTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
            })
            Spacer(Modifier.height(12.dp))
        }
        UpcomingIslamicEventCard(event = nextEvent)
        Spacer(Modifier.height(12.dp))
        BirthdayFeatureCard(
            birthday = birthday,
            birthYear = settings.birthdayYear,
            birthMonth = settings.birthdayMonth,
            birthDay = settings.birthdayDay,
            now = now,
            onAddDate = onOpenSettings
        )
        Spacer(Modifier.height(12.dp))
        Text("المواقيت محسوبة محلياً وفق طريقة رابطة العالم الإسلامي.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BirthdayFeatureCard(
    birthday: com.thabat.app.data.birthday.BirthdayCountdown?,
    birthYear: Int,
    birthMonth: Int,
    birthDay: Int,
    now: LocalDateTime,
    onAddDate: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gold = MaterialTheme.colorScheme.secondary
    val ivory = if (isDark) Color(0xFFFFF9E9) else Color(0xFF173D31)
    val deepGreen = if (isDark) Color(0xFF063B30) else Color(0xFFF6F0E2)
    val cardGradient = if (isDark) listOf(Color(0xFF075B49), Color(0xFF02382F), Color(0xFF012820)) else listOf(Color(0xFFFFFDF7), Color(0xFFF6F0E2), Color(0xFFEDE4D1))
    val birthDate = runCatching { LocalDate.of(birthYear, birthMonth, birthDay) }.getOrNull()
    val hasBirthday = birthday != null && birthDate != null
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, gold.copy(alpha = 0.9f)),
        colors = CardDefaults.cardColors(containerColor = deepGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.linearGradient(cardGradient))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        "عيد الميلاد",
                        color = if (isDark) Color(0xFF8FE0C1) else Color(0xFF17624C),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        if (hasBirthday) "موعدك القادم بالتقويم الهجري" else "لم يُضف تاريخ الميلاد بعد",
                        color = ivory,
                        fontSize = 12.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Start
                    )
                }
                Text("☾", color = gold, fontSize = 36.sp, lineHeight = 40.sp)
            }
            if (hasBirthday && birthday != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isDark) Color(0xFF16483B) else Color(0xFFECE8DC),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "عيد ميلادك القادم",
                        color = gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        westernDigits(BirthdayCalculator.hijriLabel(birthday.nextDate)),
                        color = ivory,
                        fontSize = 23.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }
                val age = java.time.Period.between(
                    birthDate!!,
                    now.toLocalDate()
                ).years.coerceAtLeast(0)
                BirthdayInfoPill(
                    "تاريخ الميلاد",
                    String.format(Locale.ROOT, "%02d-%02d-%04d", birthDay, birthMonth, birthYear),
                    Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BirthdayInfoPill("العمر", "${westernDigits(age.toString())} سنة", Modifier.weight(1f))
                    BirthdayInfoPill("المتبقي", "${westernDigits(birthday.daysRemaining.toString())} يوم", Modifier.weight(1f))
                }
                val remaining = Duration.between(now, birthday.nextDate.atStartOfDay())
                    .coerceAtLeast(Duration.ZERO)
                val totalSeconds = remaining.seconds
                val hours = (totalSeconds % 86_400) / 3_600
                val minutes = (totalSeconds % 3_600) / 60
                val seconds = totalSeconds % 60
                Text(
                    "الوقت المتبقي لعيد ميلادك",
                    color = gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BirthdayCountdownUnit(westernDigits(remaining.toDays().toString()), "يوم", Modifier.weight(1f))
                    BirthdayCountdownUnit(westernDigits(hours.toString().padStart(2, '0')), "ساعة", Modifier.weight(1f))
                    BirthdayCountdownUnit(westernDigits(minutes.toString().padStart(2, '0')), "دقيقة", Modifier.weight(1f))
                    BirthdayCountdownUnit(westernDigits(seconds.toString().padStart(2, '0')), "ثانية", Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isDark) Color(0xFF16483B) else Color(0xFFECE8DC),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("✧", color = gold, fontSize = 27.sp, lineHeight = 30.sp)
                    Text(
                        "أضف تاريخ ميلادك",
                        color = ivory,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start
                    )
                    Text(
                        "أدخل تاريخ ميلادك الميلادي ليحوّله التطبيق تلقائياً إلى التاريخ الهجري، ويحسب عمرك والوقت المتبقي لموعدك القادم.",
                        color = ivory.copy(alpha = 0.92f),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                    Button(
                        onClick = onAddDate,
                        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = deepGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إضافة تاريخ الميلاد", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BirthdayInfoPill(label: String, value: String, modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBackground = if (isDark) Color(0xFF21483B) else Color(0xFFE9E5D9)
    Column(
        modifier = modifier
            .background(pillBackground, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            label,
            color = if (isDark) Color(0xFFE8C66F) else Color(0xFF8A6A2C),
            fontSize = 10.sp,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            softWrap = true
        )
        Text(
            value,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End,
            maxLines = 2
        )
    }
}

@Composable
private fun BirthdayCountdownUnit(value: String, label: String, modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val unitBackground = if (isDark) Color(0xFF21483B) else Color(0xFFE9E5D9)
    Column(
        modifier = modifier
            .background(unitBackground, RoundedCornerShape(11.dp))
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f), RoundedCornerShape(11.dp))
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            value,
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End,
            maxLines = 1
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 9.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            maxLines = 1
        )
    }
}

@Composable
private fun MainPrayerHeroCard(
    city: String,
    religiousDay: String,
    hijriDate: String,
    nextPrayerName: String,
    nextPrayerTime: String,
    countdown: String,
    progress: Float
) {
    val shape = RoundedCornerShape(30.dp)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gold = MaterialTheme.colorScheme.secondary
    val ivory = if (isDark) Color(0xFFFFF9E9) else Color(0xFF173D31)
    val heroBackground = if (isDark) Color(0xFF064B3C) else Color(0xFFF6F0E2)
    val heroGradient = if (isDark) listOf(Color(0xFF075B49), Color(0xFF02382F), Color(0xFF012820)) else listOf(Color(0xFFFFFDF7), Color(0xFFF6F0E2), Color(0xFFEDE4D1))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        border = androidx.compose.foundation.BorderStroke(1.dp, gold.copy(alpha = 0.85f)),
        colors = CardDefaults.cardColors(containerColor = heroBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.linearGradient(heroGradient))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    "$religiousDay $hijriDate",
                    color = ivory,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    softWrap = true
                )
                Text(
                    "⌖ $city",
                    color = ivory,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                    softWrap = true
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "الصلاة القادمة",
                        color = gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        softWrap = true
                    )
                    Text(
                        nextPrayerName,
                        color = ivory,
                        fontSize = 25.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        softWrap = true
                    )
                }
                Text(
                    nextPrayerTime,
                    color = ivory,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    softWrap = true
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("الوقت المتبقي للصلاة", color = gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                Text(
                    countdown,
                    color = ivory,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    softWrap = true
                )
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(8.dp)
                    .background(if (isDark) Color(0xFF153F35) else Color(0xFFD9E4D9), RoundedCornerShape(8.dp))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(8.dp)
                        .background(
                            Brush.horizontalGradient(if (isDark) listOf(Color(0xFFC99C3E), Color(0xFFFFE28A)) else listOf(Color(0xFF9B762F), Color(0xFFD0AD62))),
                            RoundedCornerShape(8.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun PrayerScheduleCard(
    schedule: List<com.thabat.app.domain.model.PrayerTime>,
    nextPrayer: PrayerName?,
    onPrayerClick: (com.thabat.app.domain.model.PrayerTime) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardGreen = if (isDark) Color(0xFF1B3229) else Color(0xFFFFFCF5)
    val cardBright = if (isDark) Color(0xFF315E4D) else Color(0xFFE5EFE5)
    val gold = MaterialTheme.colorScheme.secondary
    val textColor = MaterialTheme.colorScheme.onSurface
    val orderedPrayers = listOf(PrayerName.FAJR, PrayerName.SUNRISE, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA)
    val icons = mapOf(
        PrayerName.FAJR to "☾", PrayerName.SUNRISE to "☼", PrayerName.DHUHR to "☀",
        PrayerName.ASR to "☀", PrayerName.MAGHRIB to "☼", PrayerName.ISHA to "☾"
    )
    val orderedSchedule = schedule.sortedBy {
        orderedPrayers.indexOf(it.prayer).let { index -> if (index < 0) Int.MAX_VALUE else index }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, gold.copy(alpha = 0.75f)),
        colors = CardDefaults.cardColors(containerColor = cardGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "مواقيت الصلاة",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
            orderedSchedule.chunked(3).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { item ->
                        val isNext = item.prayer == nextPrayer && item.prayer != PrayerName.SUNRISE
                        val isSunrise = item.prayer == PrayerName.SUNRISE
                        Card(
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 82.dp).clickable { onPrayerClick(item) },
                            shape = RoundedCornerShape(15.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isNext) 2.dp else 1.dp,
                                color = if (isNext) gold else gold.copy(alpha = 0.22f)
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isNext) cardBright else cardGreen.copy(alpha = if (isDark) 0.92f else 0.78f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 4.dp else 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(icons[item.prayer] ?: "☼", color = gold, fontSize = 17.sp, lineHeight = 20.sp)
                                Text(
                                    item.prayer.arabicName,
                                    color = textColor,
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Start,
                                    maxLines = 2
                                )
                                Text(
                                    item.dateTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US)),
                                    color = textColor,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.End,
                                    maxLines = 2,
                                    softWrap = true
                                )
                                if (isNext) {
                                    Text("الصلاة القادمة", color = if (isDark) Color(0xFFFFE3A0) else Color(0xFF79551C), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, maxLines = 1)
                                } else if (isSunrise) {
                                    Text("شروق الشمس", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, maxLines = 1)
                                }
                            }
                        }
                    }
                    repeat((3 - rowItems.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun UpcomingIslamicEventCard(event: UpcomingIslamicEvent?) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gold = MaterialTheme.colorScheme.secondary
    val cream = if (isDark) Color(0xFFFFF9E9) else Color(0xFF173D31)
    val green = if (isDark) Color(0xFF064B3C) else Color(0xFFF6F0E2)
    val eventGradient = if (isDark) listOf(Color(0xFF08745A), Color(0xFF034638), Color(0xFF012F29))
        else listOf(Color(0xFFFFFDF7), Color(0xFFF6F0E2), Color(0xFFEDE4D1))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, gold.copy(alpha = 0.8f)),
        colors = CardDefaults.cardColors(containerColor = green),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(eventGradient))
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("المناسبة القادمة", color = if (isDark) Color(0xFF8FE0C1) else Color(0xFF17624C), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                Text("☾", color = gold, fontSize = 27.sp, lineHeight = 31.sp)
            }
            if (event != null) {
                Text(
                    event.name, color = cream, fontSize = 22.sp, lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BirthdayInfoPill("التاريخ الهجري", westernDigits(event.hijriLabel), Modifier.weight(1f))
                    BirthdayInfoPill("التاريخ الميلادي", event.date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US)), Modifier.weight(1f))
                }
                val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), event.date).coerceAtLeast(0)
                Text(
                    "قابل للاختلاف بحسب رؤية الهلال", color = cream.copy(alpha = 0.88f),
                    fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                )
                Surface(modifier = Modifier.align(Alignment.Start), color = gold, shape = RoundedCornerShape(18.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("متبقي", color = if (isDark) Color(0xFF063B30) else Color(0xFF173D31), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                        Text("${westernDigits(days.toString())} أيام", color = if (isDark) Color(0xFF063B30) else Color(0xFF173D31), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, softWrap = true, textAlign = TextAlign.End)
                    }
                }
            } else {
                Text("لا توجد مناسبة متاحة حالياً", color = cream, fontSize = 16.sp, lineHeight = 23.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                Text("يمكن تفعيل المناسبات من الإعدادات", color = cream.copy(alpha = 0.85f), fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, value: String, detail: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.Start) {
            Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
            Spacer(Modifier.height(7.dp))
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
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
        if (days > 0) append("${westernDigits(days.toString())} يوم ")
        append(String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remainingSeconds))
    }
}
