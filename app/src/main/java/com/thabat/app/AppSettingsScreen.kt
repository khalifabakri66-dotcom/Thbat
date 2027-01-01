package com.thabat.app

import android.content.Intent
import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thabat.app.audio.AdhanAudioPlayer
import com.thabat.app.data.location.SudanCityCatalog
import com.thabat.app.data.settings.ThabatPreferences
import com.thabat.app.domain.model.CityLocation

private val SettingsEmerald = Color(0xFF123F32)
private val SettingsDeep = Color(0xFF0B2C24)
private val SettingsMuted = Color(0xFF64756D)

private fun westernDigits(value: String): String = value
    .replace(Regex("[\\u0660-\\u0669]")) { (it.value[0].code - 0x0660).toString() }
    .replace(Regex("[\\u06F0-\\u06F9]")) { (it.value[0].code - 0x06F0).toString() }

@Composable
internal fun AppSettingsScreen(
    selectedCity: CityLocation,
    settings: ThabatPreferences,
    onCitySelected: (CityLocation) -> Unit,
    onSettingsChanged: (ThabatPreferences) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSettingsChanged(settings.copy(persistentNotificationEnabled = true))
        } else {
            onSettingsChanged(settings.copy(persistentNotificationEnabled = false))
        }
    }
    val notificationManager = context.getSystemService(NotificationManager::class.java)
    val appNotificationsEnabled = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    val persistentChannelEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        notificationManager.getNotificationChannel(com.thabat.app.notifications.ThabatNotifications.PERSISTENT_CHANNEL)
            ?.importance?.let { it != NotificationManager.IMPORTANCE_NONE } ?: true
    } else true
    fun openPersistentNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, com.thabat.app.notifications.ThabatNotifications.PERSISTENT_CHANNEL)
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
    }
    var stateExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }
    var asrExpanded by remember { mutableStateOf(false) }
    var fontExpanded by remember { mutableStateOf(false) }
    var expandedSection by remember { mutableStateOf<String?>(null) }
    var birthdayMonth by remember(settings.birthdayMonth) { mutableStateOf(if (settings.birthdayMonth == 0) "" else settings.birthdayMonth.toString()) }
    var birthdayDay by remember(settings.birthdayDay) { mutableStateOf(if (settings.birthdayDay == 0) "" else settings.birthdayDay.toString()) }
    var birthdayYear by remember(settings.birthdayYear) { mutableStateOf(if (settings.birthdayYear == 0) "" else settings.birthdayYear.toString()) }
    var latitude by remember(settings.manualLatitude) { mutableStateOf(settings.manualLatitude?.toString() ?: "") }
    var longitude by remember(settings.manualLongitude) { mutableStateOf(settings.manualLongitude?.toString() ?: "") }
    val selectedState = SudanCityCatalog.states.firstOrNull { it.first == selectedCity.stateId } ?: SudanCityCatalog.states.first()
    val cityOptions = SudanCityCatalog.citiesForState(selectedCity.stateId)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                "الإعدادات",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) { Text("رجوع") }
        }
        Text("إدارة خدمات ثبات", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))

        SettingsCard(title = "الموقع ومواقيت الصلاة", expanded = expandedSection == "الموقع ومواقيت الصلاة", onToggle = { expandedSection = if (expandedSection == "الموقع ومواقيت الصلاة") null else "الموقع ومواقيت الصلاة" }) {
            Text("طريقة الحساب: رابطة العالم الإسلامي — الحساب محلياً دون حاجة للإنترنت.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("الولاية", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { stateExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedState.second) }
                DropdownMenu(expanded = stateExpanded, onDismissRequest = { stateExpanded = false }) {
                    SudanCityCatalog.states.forEach { state ->
                        DropdownMenuItem(text = { Text(state.second) }, onClick = {
                            stateExpanded = false
                            SudanCityCatalog.citiesForState(state.first).firstOrNull()?.let(onCitySelected)
                        })
                    }
                }
            }
            Text("المدينة", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { cityExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedCity.cityName) }
                DropdownMenu(expanded = cityExpanded, onDismissRequest = { cityExpanded = false }) {
                    cityOptions.forEach { city ->
                        DropdownMenuItem(text = { Text(city.cityName) }, onClick = { cityExpanded = false; onCitySelected(city) })
                    }
                }
            }
            Text("طريقة العصر", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { asrExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (settings.asrRuleId == "HANAFI") "الحنفي" else "الشافعي")
                }
                DropdownMenu(expanded = asrExpanded, onDismissRequest = { asrExpanded = false }) {
                    DropdownMenuItem(text = { Text("الشافعي") }, onClick = {
                        asrExpanded = false; onSettingsChanged(settings.copy(asrRuleId = "SHAFI"))
                    })
                    DropdownMenuItem(text = { Text("الحنفي") }, onClick = {
                        asrExpanded = false; onSettingsChanged(settings.copy(asrRuleId = "HANAFI"))
                    })
                }
            }
            Text("إدخال الإحداثيات يدوياً", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = latitude, onValueChange = { latitude = westernDigits(it) }, label = { Text("خط العرض") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = longitude, onValueChange = { longitude = westernDigits(it) }, label = { Text("خط الطول") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedButton(onClick = {
                val lat = latitude.toDoubleOrNull()
                val lon = longitude.toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                    onSettingsChanged(settings.copy(manualLatitude = lat, manualLongitude = lon, automaticLocationEnabled = false))
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("حفظ الإحداثيات") }
            Text("يمكنك اختيار الولاية والمدينة أعلاه أو إدخال إحداثيات موقعك.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }

        SettingsCard(title = "إعدادات الأذان", expanded = expandedSection == "إعدادات الأذان", onToggle = { expandedSection = if (expandedSection == "إعدادات الأذان") null else "إعدادات الأذان" }) {
            Text("الصوت الافتراضي: تسجيل أذان منسوب للحرم المكي، محفوظ داخل التطبيق ويعمل دون إنترنت.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Button(onClick = { AdhanAudioPlayer.play(context) }, modifier = Modifier.fillMaxWidth()) { Text("معاينة صوت الأذان") }
            OutlinedButton(onClick = {
                context.startActivity(Intent(context, AdhanFullScreenActivity::class.java).apply {
                    putExtra("prayer_name", "الفجر")
                    putExtra("play_adhan", true)
                })
            }, modifier = Modifier.fillMaxWidth()) { Text("معاينة شاشة الأذان") }
            OutlinedButton(onClick = { AdhanAudioPlayer.stop() }, modifier = Modifier.fillMaxWidth()) { Text("إيقاف الصوت") }
            listOf("FAJR" to "الفجر", "DHUHR" to "الظهر", "ASR" to "العصر", "MAGHRIB" to "المغرب", "ISHA" to "العشاء").forEach { (id, name) ->
                SettingsSwitch(name, settings.enabledAdhanPrayerIds.contains(id)) { enabled ->
                    val next = if (enabled) settings.enabledAdhanPrayerIds + id else settings.enabledAdhanPrayerIds - id
                    onSettingsChanged(settings.copy(enabledAdhanPrayerIds = next))
                }
            }
            Text("المعاينة تشغّل الصوت، والتنبيه التلقائي مجدول عبر نظام Android دون خدمة مستمرة.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }

        SettingsCard(title = "الإشعارات", expanded = expandedSection == "الإشعارات", onToggle = { expandedSection = if (expandedSection == "الإشعارات") null else "الإشعارات" }) {
            SettingsSwitch("الإشعار الدائم", settings.persistentNotificationEnabled) { enabled ->
                context.getSharedPreferences("thabat_local_settings_v2", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("persistent_notification_user_set", true).apply()
                if (!enabled) {
                    onSettingsChanged(settings.copy(persistentNotificationEnabled = false))
                    context.getSystemService(NotificationManager::class.java).cancel(
                        com.thabat.app.notifications.PersistentStatusNotification.NOTIFICATION_ID
                    )
                } else if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onSettingsChanged(settings.copy(persistentNotificationEnabled = true))
                    if (!appNotificationsEnabled || !persistentChannelEnabled) openPersistentNotificationSettings()
                }
            }
            Text(
                when {
                    !appNotificationsEnabled -> "إشعارات التطبيق معطّلة من إعدادات Android."
                    !persistentChannelEnabled -> "قناة الإشعار الدائم معطّلة من إعدادات Android."
                    settings.persistentNotificationEnabled -> "الإشعار الدائم مفعّل."
                    else -> "الإشعار الدائم متوقف."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
            if (!appNotificationsEnabled || !persistentChannelEnabled) {
                OutlinedButton(onClick = { openPersistentNotificationSettings() }, modifier = Modifier.fillMaxWidth()) {
                    Text("فتح إعدادات الإشعار الدائم")
                }
            }
            SettingsSwitch("تنبيهات دخول أوقات الصلاة", settings.prayerAlertsEnabled) {
                onSettingsChanged(settings.copy(prayerAlertsEnabled = it))
            }
            SettingsSwitch("تشغيل الأذان كاملاً", settings.fullAdhanEnabled) {
                onSettingsChanged(settings.copy(fullAdhanEnabled = it))
            }
            SettingsSwitch("السماح بشاشة الأذان الكاملة عند القفل", settings.fullScreenAdhanEnabled) {
                onSettingsChanged(settings.copy(fullScreenAdhanEnabled = it))
            }
            Text("اسمح بالإشعارات حتى تظهر التنبيهات في وقتها.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }

        SettingsCard(title = "التقويم الهجري والمناسبات", expanded = expandedSection == "التقويم الهجري والمناسبات", onToggle = { expandedSection = if (expandedSection == "التقويم الهجري والمناسبات") null else "التقويم الهجري والمناسبات" }) {
            Text("المرجع الأساسي: تقويم أم القرى عبر خدمة التقويم الهجري. قد تختلف بداية الشهر في السودان حسب إعلان رؤية الهلال.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text("التصحيح الحالي: ${westernDigits("${if (settings.hijriOffsetDays > 0) "+" else ""}${settings.hijriOffsetDays}")} يوم", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(hijriOffsetDays = (settings.hijriOffsetDays - 1).coerceAtLeast(-2))) }, modifier = Modifier.weight(1f)) { Text("تأخير") }
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(hijriOffsetDays = 0)) }, modifier = Modifier.weight(1f)) { Text("إعادة") }
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(hijriOffsetDays = (settings.hijriOffsetDays + 1).coerceAtMost(2))) }, modifier = Modifier.weight(1f)) { Text("تقديم") }
            }
            SettingsSwitch("إظهار المناسبة القادمة", settings.islamicEventsEnabled) {
                onSettingsChanged(settings.copy(islamicEventsEnabled = it))
            }
            Text("مواعيد المناسبات تقديرية وفق تقويم أم القرى، وليست إعلاناً رسمياً سودانياً.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ummulqura.org.sa/en/about-calendar"))) }, modifier = Modifier.fillMaxWidth()) { Text("مرجع تقويم أم القرى") }
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aladhan.com/islamic-calendar-api"))) }, modifier = Modifier.fillMaxWidth()) { Text("مصدر خدمة التحويل") }
        }

        SettingsCard(title = "عيد الميلاد", expanded = expandedSection == "عيد الميلاد", onToggle = { expandedSection = if (expandedSection == "عيد الميلاد") null else "عيد الميلاد" }) {
            Text("اختياري ومحفوظ محلياً على الجهاز. لا يُرسل إلى أي خادم.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = birthdayDay, onValueChange = { birthdayDay = westernDigits(it).filter { ch -> ch in '0'..'9' }.take(2) }, label = { Text("اليوم") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = birthdayMonth, onValueChange = { birthdayMonth = westernDigits(it).filter { ch -> ch in '0'..'9' }.take(2) }, label = { Text("الشهر") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = birthdayYear, onValueChange = { birthdayYear = westernDigits(it).filter { ch -> ch in '0'..'9' }.take(4) }, label = { Text("السنة") }, modifier = Modifier.weight(1.3f), singleLine = true)
            }
            Button(onClick = {
                val day = birthdayDay.toIntOrNull() ?: 0
                val month = birthdayMonth.toIntOrNull() ?: 0
                val valid = month in 1..12 && day in 1..31 && runCatching { java.time.MonthDay.of(month, day) }.isSuccess
                val year = birthdayYear.toIntOrNull() ?: 0
                if (valid && year in 1900..2100) onSettingsChanged(settings.copy(birthdayDay = day, birthdayMonth = month, birthdayYear = year))
            }, modifier = Modifier.fillMaxWidth()) { Text("حفظ تاريخ الميلاد") }
            OutlinedButton(onClick = {
                birthdayDay = ""; birthdayMonth = ""
                onSettingsChanged(settings.copy(birthdayDay = 0, birthdayMonth = 0, birthdayReminderEnabled = false))
            }, modifier = Modifier.fillMaxWidth()) { Text("مسح تاريخ الميلاد") }
            SettingsSwitch("تذكير عيد الميلاد", settings.birthdayReminderEnabled) {
                onSettingsChanged(settings.copy(birthdayReminderEnabled = it))
            }
        }

        SettingsCard(title = "المظهر", expanded = expandedSection == "المظهر", onToggle = { expandedSection = if (expandedSection == "المظهر") null else "المظهر" }) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("SYSTEM" to "افتراضي", "LIGHT" to "فاتح", "DARK" to "داكن").forEach { (id, label) ->
                    OutlinedButton(onClick = { onSettingsChanged(settings.copy(themeMode = id)) }, modifier = Modifier.weight(1f)) {
                        Text(if (settings.themeMode == id) "✓ $label" else label)
                    }
                }
            }
        }
        SettingsCard(title = "الخط", expanded = expandedSection == "الخط", onToggle = { expandedSection = if (expandedSection == "الخط") null else "الخط" }) {
            Text("حجم الخط: ${westernDigits(settings.fontSizeSp.toString())}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(fontSizeSp = (settings.fontSizeSp - 1).coerceAtLeast(12))) }, modifier = Modifier.weight(1f)) { Text("تصغير −") }
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(fontSizeSp = (settings.fontSizeSp + 1).coerceAtMost(24))) }, modifier = Modifier.weight(1f)) { Text("تكبير +") }
            }
            val fontNames = listOf(
                "KUFI" to "الكوفي",
                "NASKH" to "النسخ (أميري)",
                "SCHEHERAZADE" to "شهرزاد الجديد",
                "RUQAA" to "الرقعة",
                "KATIBEH" to "كاتبة",
                "THOLOTH" to "الثلث (للعناوين)"
            )
            val selectedFontName = fontNames.firstOrNull { it.first == settings.fontFamily }?.second ?: "الكوفي"
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { fontExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("نوع الخط: $selectedFontName")
                }
                DropdownMenu(expanded = fontExpanded, onDismissRequest = { fontExpanded = false }) {
                    fontNames.forEach { (id, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            fontExpanded = false
                            onSettingsChanged(settings.copy(fontFamily = id))
                        })
                    }
                }
            }
            Text("الثلث للزخرفة والعناوين فقط، وليس خياراً للنصوص الطويلة.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        SettingsCard(title = "حول التطبيق", expanded = expandedSection == "حول التطبيق", onToggle = { expandedSection = if (expandedSection == "حول التطبيق") null else "حول التطبيق" }) {
            Text("ثبات — الإصدار 1.0.0", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Text("مواقيت الصلاة: مكتبة حساب الأذان وفق طريقة رابطة العالم الإسلامي. التقويم: أم القرى عبر خدمة التقويم الهجري. الموقع: دليل مدن السودان المدمج.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 11.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 3.dp else 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .then(Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (expanded) "−" else "+",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (expanded) {
                androidx.compose.material3.HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    thickness = 1.dp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
