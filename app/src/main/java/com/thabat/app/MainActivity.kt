package com.thabat.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.thabat.app.domain.model.CityLocation
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.PrayerName
import kotlinx.coroutines.delay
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
        setContent { ThabatApp() }
    }
}

@Composable
private fun ThabatApp() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var selectedCityId by remember {
        mutableStateOf(
            preferences.getString(SELECTED_CITY_KEY, DefaultLocation.alHasahisa.id)
                ?: DefaultLocation.alHasahisa.id
        )
    }
    val selectedCity = remember(selectedCityId) {
        SudanCityCatalog.cities.firstOrNull { it.id == selectedCityId }
            ?: DefaultLocation.alHasahisa
    }

    fun saveSelectedCity(city: CityLocation) {
        selectedCityId = city.id
        preferences.edit().putString(SELECTED_CITY_KEY, city.id).apply()
    }

    var showSettings by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(typography = ThabatTypography) {
            Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                if (showSettings) {
                    SettingsScreen(
                        selectedCity = selectedCity,
                        onCitySelected = ::saveSelectedCity,
                        onBack = { showSettings = false }
                    )
                } else {
                    HomeScreen(
                        selectedCity = selectedCity,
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
    onOpenSettings: () -> Unit
) {
    val zone = remember(selectedCity.timeZoneId) { ZoneId.of(selectedCity.timeZoneId) }
    var now by remember(selectedCity.id) { mutableStateOf(LocalDateTime.now(zone)) }
    LaunchedEffect(selectedCity.id) {
        while (true) {
            now = LocalDateTime.now(zone)
            delay(1_000)
        }
    }

    val schedule = remember(selectedCity.id, now.toLocalDate()) {
        runCatching {
            PrayerTimesCalculator().calculate(now.toLocalDate(), selectedCity)
        }.getOrNull()
    }
    val nextPrayer = schedule?.times
        ?.filter { it.prayer != PrayerName.SUNRISE }
        ?.firstOrNull { it.dateTime.isAfter(now) }
        ?: runCatching {
            PrayerTimesCalculator()
                .calculate(now.toLocalDate().plusDays(1), selectedCity)
                .times.first { it.prayer == PrayerName.FAJR }
        }.getOrNull()
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("hh:mm a", Locale("ar"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ثبات", color = Emerald, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text(
            "على طاعة الله .. دوماً",
            color = Muted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Emerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("مرحباً بك", color = Gold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("يومك عامر بذكر الله", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                Text("موقعك الحالي", color = Gold, fontSize = 13.sp)
                Text(
                    "${selectedCity.cityName}، ${selectedCity.stateName}",
                    color = Color.White,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text("التاريخ الهجري", color = Gold, fontSize = 13.sp)
                Text("سيظهر بعد ربط مصدر التقويم الهجري", color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionCard(
            title = "الصلاة القادمة",
            value = nextPrayer?.let {
                "${it.prayer.arabicName} — ${it.dateTime.format(timeFormatter)}"
            } ?: "تعذر حساب موعد الصلاة",
            detail = nextPrayer?.let { "المتبقي: ${formatCountdown(Duration.between(now, it.dateTime))}" } ?: "طريقة الحساب: رابطة العالم الإسلامي"
        )
        Spacer(Modifier.height(12.dp))

        if (schedule != null) {
            PrayerScheduleCard(schedule = schedule.times, formatter = timeFormatter)
            Spacer(Modifier.height(12.dp))
        }

        SectionCard(
            title = "المناسبة الإسلامية القادمة",
            value = "سيظهر موعد المناسبة بعد إعداد التقويم",
            detail = "تُراعى إمكانية اختلاف رؤية الهلال"
        )
        Spacer(Modifier.height(12.dp))
        SectionCard(
            title = "عيد الميلاد",
            value = "اختياري — لم يُضف تاريخ بعد",
            detail = "يمكن إدخاله من الإعدادات"
        )
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
            shape = RoundedCornerShape(14.dp)
        ) { Text("الإعدادات", color = Color.White) }

        Spacer(Modifier.height(12.dp))
        Text(
            "المواقيت محسوبة محلياً وفق طريقة رابطة العالم الإسلامي.",
            color = Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PrayerScheduleCard(
    schedule: List<com.thabat.app.domain.model.PrayerTime>,
    formatter: DateTimeFormatter
) {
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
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

@Composable
private fun SettingsScreen(
    selectedCity: CityLocation,
    onCitySelected: (CityLocation) -> Unit,
    onBack: () -> Unit
) {
    var stateMenuExpanded by remember { mutableStateOf(false) }
    var cityMenuExpanded by remember { mutableStateOf(false) }
    val selectedState = SudanCityCatalog.states.first { it.first == selectedCity.stateId }
    val cityOptions = SudanCityCatalog.citiesForState(selectedCity.stateId)

    val sections = listOf(
        "إعدادات الأذان" to "الصوت الافتراضي المحدد: أذان المسجد الحرام، مع إعدادات التفعيل والمعاينة والتنبيه.",
        "الإشعارات" to "الإشعار الدائم، تنبيهات الصلاة، شاشة القفل والصلاحيات.",
        "التاريخ والمناسبات" to "التقويم الهجري، تصحيح اليوم وإظهار المناسبات الإسلامية.",
        "عيد الميلاد" to "إضافة اليوم والشهر والتحكم في العداد والتذكير.",
        "المظهر والخطوط" to "المظهر التلقائي وتوزيع الحجازي والكوفي والنسخ حسب الوظيفة.",
        "إعدادات الجهاز" to "حالة صلاحيات الموقع والإشعارات والتنبيهات الدقيقة.",
        "حول التطبيق" to "معلومات ثبات والإصدار ومصادر البيانات."
    )

    Column(
        modifier = Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState()).padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", color = Emerald, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) { Text("رجوع") }
        }
        Text(
            "إعدادات التطبيق وخدماته",
            color = Muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
                Text("الموقع ومواقيت الصلاة", color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("طريقة الحساب المعتمدة: رابطة العالم الإسلامي", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))

                Text("الولاية", color = DeepEmerald, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Box {
                    OutlinedButton(
                        onClick = { stateMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(selectedState.second, color = Emerald) }
                    DropdownMenu(
                        expanded = stateMenuExpanded,
                        onDismissRequest = { stateMenuExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        SudanCityCatalog.states.forEach { (stateId, stateName) ->
                            DropdownMenuItem(
                                text = { Text(stateName) },
                                onClick = {
                                    stateMenuExpanded = false
                                    SudanCityCatalog.citiesForState(stateId).firstOrNull()?.let(onCitySelected)
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("المدينة", color = DeepEmerald, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Box {
                    OutlinedButton(
                        onClick = { cityMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(selectedCity.cityName, color = Emerald) }
                    DropdownMenu(
                        expanded = cityMenuExpanded,
                        onDismissRequest = { cityMenuExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        cityOptions.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city.cityName) },
                                onClick = {
                                    cityMenuExpanded = false
                                    onCitySelected(city)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "الموقع الافتراضي عند أول تشغيل: الحصاحيصا، ولاية الجزيرة.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }

        sections.forEach { (title, description) ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
                    Text(title, color = Emerald, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(description, color = Muted, fontSize = 12.sp)
                }
            }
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
