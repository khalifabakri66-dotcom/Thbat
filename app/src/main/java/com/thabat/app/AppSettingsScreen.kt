package com.thabat.app

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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

@Composable
internal fun AppSettingsScreen(
    selectedCity: CityLocation,
    settings: ThabatPreferences,
    onCitySelected: (CityLocation) -> Unit,
    onSettingsChanged: (ThabatPreferences) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var stateExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }
    var asrExpanded by remember { mutableStateOf(false) }
    var birthdayMonth by remember(settings.birthdayMonth) { mutableStateOf(if (settings.birthdayMonth == 0) "" else settings.birthdayMonth.toString()) }
    var birthdayDay by remember(settings.birthdayDay) { mutableStateOf(if (settings.birthdayDay == 0) "" else settings.birthdayDay.toString()) }
    val selectedState = SudanCityCatalog.states.firstOrNull { it.first == selectedCity.stateId } ?: SudanCityCatalog.states.first()
    val cityOptions = SudanCityCatalog.citiesForState(selectedCity.stateId)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", color = SettingsEmerald, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) { Text("رجوع") }
        }
        Text("إدارة خدمات ثبات", color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))

        SettingsCard("الموقع ومواقيت الصلاة") {
            Text("طريقة الحساب: رابطة العالم الإسلامي (MWL) — الحساب محلياً دون حاجة للإنترنت.", color = SettingsMuted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("الولاية", color = SettingsDeep, fontWeight = FontWeight.SemiBold)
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
            Text("المدينة", color = SettingsDeep, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { cityExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedCity.cityName) }
                DropdownMenu(expanded = cityExpanded, onDismissRequest = { cityExpanded = false }) {
                    cityOptions.forEach { city ->
                        DropdownMenuItem(text = { Text(city.cityName) }, onClick = { cityExpanded = false; onCitySelected(city) })
                    }
                }
            }
            Text("طريقة العصر", color = SettingsDeep, fontWeight = FontWeight.SemiBold)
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
            Text("فروق الدقائق لكل صلاة", color = SettingsDeep, fontWeight = FontWeight.SemiBold)
            listOf("FAJR" to "الفجر", "DHUHR" to "الظهر", "ASR" to "العصر", "MAGHRIB" to "المغرب", "ISHA" to "العشاء").forEach { (id, label) ->
                val value = settings.prayerAdjustments[id] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("$label: $value دقيقة", color = SettingsDeep, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { onSettingsChanged(settings.copy(prayerAdjustments = settings.prayerAdjustments + (id to (value - 1).coerceAtLeast(-30)))) }) { Text("−") }
                    OutlinedButton(onClick = { onSettingsChanged(settings.copy(prayerAdjustments = settings.prayerAdjustments + (id to (value + 1).coerceAtMost(30)))) }) { Text("+") }
                }
            }
            Text("الموقع التلقائي غير مفعّل في هذه النسخة؛ اختيار المدينة اليدوي متاح ويبدأ افتراضياً بالحصاحيصا.", color = SettingsMuted, fontSize = 11.sp)
        }

        SettingsCard("إعدادات الأذان") {
            Text("الصوت الافتراضي: تسجيل أذان منسوب للحرم المكي، محفوظ داخل التطبيق ويعمل دون إنترنت.", color = SettingsMuted, fontSize = 12.sp)
            Button(onClick = { AdhanAudioPlayer.play(context) }, modifier = Modifier.fillMaxWidth()) { Text("معاينة الأذان") }
            OutlinedButton(onClick = { AdhanAudioPlayer.stop() }, modifier = Modifier.fillMaxWidth()) { Text("إيقاف الصوت") }
            listOf("FAJR" to "الفجر", "DHUHR" to "الظهر", "ASR" to "العصر", "MAGHRIB" to "المغرب", "ISHA" to "العشاء").forEach { (id, name) ->
                SettingsSwitch(name, settings.enabledAdhanPrayerIds.contains(id)) { enabled ->
                    val next = if (enabled) settings.enabledAdhanPrayerIds + id else settings.enabledAdhanPrayerIds - id
                    onSettingsChanged(settings.copy(enabledAdhanPrayerIds = next))
                }
            }
            Text("المعاينة تشغّل الملف الصوتي فقط؛ جدولة الأذان والتنبيه التلقائي قيد الاستكمال.", color = SettingsMuted, fontSize = 11.sp)
        }

        SettingsCard("الإشعارات") {
            SettingsSwitch("تنبيهات دخول أوقات الصلاة", settings.prayerAlertsEnabled) {
                onSettingsChanged(settings.copy(prayerAlertsEnabled = it))
            }
            SettingsSwitch("تشغيل الأذان كاملاً", settings.fullAdhanEnabled) {
                onSettingsChanged(settings.copy(fullAdhanEnabled = it))
            }
            SettingsSwitch("السماح بشاشة الأذان الكاملة عند القفل", settings.fullScreenAdhanEnabled) {
                onSettingsChanged(settings.copy(fullScreenAdhanEnabled = it))
            }
            SettingsSwitch("الإشعار الدائم", settings.persistentNotificationEnabled) {
                onSettingsChanged(settings.copy(persistentNotificationEnabled = it))
            }
            Text("تفعيل الصلاحيات من إعدادات Android مطلوب قبل وصول التنبيهات.", color = SettingsMuted, fontSize = 11.sp)
            OutlinedButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
            }, modifier = Modifier.fillMaxWidth()) { Text("فتح إعدادات التطبيق والصلاحيات") }
        }

        SettingsCard("التقويم الهجري والمناسبات") {
            Text("المرجع الأساسي: أم القرى عبر AlAdhan (UAQ). قد تختلف بداية الشهر في السودان حسب إعلان رؤية الهلال.", color = SettingsMuted, fontSize = 12.sp)
            Text("التصحيح الحالي: ${if (settings.hijriOffsetDays > 0) "+" else ""}${settings.hijriOffsetDays} يوم", color = SettingsDeep, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(hijriOffsetDays = (settings.hijriOffsetDays - 1).coerceAtLeast(-2))) }, modifier = Modifier.weight(1f)) { Text("تأخير") }
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(hijriOffsetDays = 0)) }, modifier = Modifier.weight(1f)) { Text("إعادة") }
                OutlinedButton(onClick = { onSettingsChanged(settings.copy(hijriOffsetDays = (settings.hijriOffsetDays + 1).coerceAtMost(2))) }, modifier = Modifier.weight(1f)) { Text("تقديم") }
            }
            SettingsSwitch("إظهار المناسبة القادمة", settings.islamicEventsEnabled) {
                onSettingsChanged(settings.copy(islamicEventsEnabled = it))
            }
            Text("مواعيد المناسبات تقديرية وفق تقويم أم القرى، وليست إعلاناً رسمياً سودانياً.", color = SettingsMuted, fontSize = 11.sp)
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ummulqura.org.sa/en/about-calendar"))) }, modifier = Modifier.fillMaxWidth()) { Text("مرجع تقويم أم القرى") }
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aladhan.com/islamic-calendar-api"))) }, modifier = Modifier.fillMaxWidth()) { Text("مصدر خدمة التحويل") }
        }

        SettingsCard("عيد الميلاد") {
            Text("اختياري ومحفوظ محلياً على الجهاز. لا يُرسل إلى أي خادم.", color = SettingsMuted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = birthdayDay, onValueChange = { birthdayDay = it.filter(Char::isDigit).take(2) }, label = { Text("اليوم") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = birthdayMonth, onValueChange = { birthdayMonth = it.filter(Char::isDigit).take(2) }, label = { Text("الشهر") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Button(onClick = {
                val day = birthdayDay.toIntOrNull() ?: 0
                val month = birthdayMonth.toIntOrNull() ?: 0
                val valid = month in 1..12 && day in 1..31 && runCatching { java.time.MonthDay.of(month, day) }.isSuccess
                if (valid) onSettingsChanged(settings.copy(birthdayDay = day, birthdayMonth = month))
            }, modifier = Modifier.fillMaxWidth()) { Text("حفظ تاريخ الميلاد") }
            OutlinedButton(onClick = {
                birthdayDay = ""; birthdayMonth = ""
                onSettingsChanged(settings.copy(birthdayDay = 0, birthdayMonth = 0, birthdayReminderEnabled = false))
            }, modifier = Modifier.fillMaxWidth()) { Text("مسح تاريخ الميلاد") }
            SettingsSwitch("تذكير عيد الميلاد", settings.birthdayReminderEnabled) {
                onSettingsChanged(settings.copy(birthdayReminderEnabled = it))
            }
        }

        SettingsCard("المظهر والخطوط") {
            Text("المظهر يتبع إعداد الجهاز. النسخ للنصوص والقراءة، والكوفي للعناوين والعناصر البارزة. لا يوجد اختيار يدوي للخطوط.", color = SettingsMuted, fontSize = 12.sp)
        }
        SettingsCard("إعدادات الجهاز") {
            Text("إدارة صلاحيات الإشعارات والمنبهات الدقيقة من صفحة معلومات التطبيق وإعدادات Android.", color = SettingsMuted, fontSize = 12.sp)
            OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }, modifier = Modifier.fillMaxWidth()) { Text("إدارة صلاحيات التطبيق") }
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))) } }, modifier = Modifier.fillMaxWidth()) { Text("السماح بالمنبهات الدقيقة") }
            }
            Text("إذا رفض النظام المنبهات الدقيقة، يستخدم التطبيق تنبيهاً بديلاً قد يتأخر حسب قيود الجهاز.", color = SettingsMuted, fontSize = 11.sp) }
        }
        SettingsCard("حول التطبيق") {
            Text("ثبات — الإصدار 0.1.0", color = SettingsDeep, fontWeight = FontWeight.SemiBold)
            Text("مواقيت الصلاة: مكتبة Adhan بطريقة رابطة العالم الإسلامي. التقويم: أم القرى عبر AlAdhan. الموقع: دليل مدن السودان المدمج.", color = SettingsMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
            Text(title, color = SettingsEmerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SettingsDeep, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
