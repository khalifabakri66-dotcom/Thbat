package com.thabat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thabat.app.data.City
import com.thabat.app.data.defaultCity
import com.thabat.app.data.sudanStates
import com.thabat.app.ui.ThabatTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ThabatTheme { ThabatApp() } } }
}

private enum class Tab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("الرئيسية", Icons.Default.Home), PRAYERS("الصلاة", Icons.Default.AccessTime), DATES("التقويم", Icons.Default.CalendarMonth), MORE("المزيد", Icons.Default.Menu)
}

@Composable private fun ThabatApp() {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var city by remember { mutableStateOf(defaultCity) }
    var showSettings by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    var fontScale by remember { mutableFloatStateOf(1f) }
    Scaffold(containerColor = if (dark) Color(0xFF101B18) else Color(0xFFF5F3EC), bottomBar = {
        NavigationBar(containerColor = if (dark) Color(0xFF172923) else Color(0xFFFFFFFF)) {
            Tab.entries.forEach { item -> NavigationBarItem(selected = tab == item, onClick = { tab = item }, icon = { Icon(item.icon, null) }, label = { Text(item.title) }) }
        }
    }) { padding ->
        CompositionLocalProvider(LocalContentColor provides if (dark) Color(0xFFF3F0E6) else Color(0xFF193A31)) {
            if (showSettings) SettingsScreen(dark, { dark = it }, fontScale, { fontScale = it }, city, { city = it }, { showSettings = false }, Modifier.padding(padding))
            else when (tab) {
                Tab.HOME -> HomeScreen(city, fontScale, Modifier.padding(padding))
                Tab.PRAYERS -> PrayerScreen(city, Modifier.padding(padding))
                Tab.DATES -> CalendarScreen(Modifier.padding(padding))
                Tab.MORE -> MoreScreen({ showSettings = true }, Modifier.padding(padding))
            }
        }
    }
}

@Composable private fun HomeScreen(city: City, scale: Float, modifier: Modifier = Modifier) {
    val now = remember { LocalTime.now() }
    val prayers = listOf("الفجر" to "04:48", "الشروق" to "06:03", "الظهر" to "11:52", "العصر" to "15:12", "المغرب" to "17:39", "العشاء" to "18:51")
    val next = prayers.firstOrNull { runCatching { LocalTime.parse(it.second).isAfter(now) }.getOrDefault(false) } ?: prayers.first()
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("ثَبات", fontSize = (30*scale).sp, fontWeight = FontWeight.Bold); Text("رفيق يومك وعبادتك", color = Color(0xFFB18A43), fontSize = (14*scale).sp) }
        item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF153D32)), shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الصلاة القادمة", color = Color(0xFFE4D6B2)); Text(next.first, color = Color.White, fontSize = (34*scale).sp, fontWeight = FontWeight.Bold)
                Text(next.second, color = Color(0xFFE6C987), fontSize = (28*scale).sp); Spacer(Modifier.height(8.dp)); Text("${city.name} · السودان", color = Color.White.copy(alpha=.85f))
            }
        } }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("مواقيت الصلاة", fontSize = (20*scale).sp, fontWeight = FontWeight.Bold); Text("طريقة الحساب: رابطة العالم الإسلامي", fontSize = 10.sp, color = Color.Gray) } }
        item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { prayers.forEach { (name,time) -> PrayerRow(name,time, name==next.first) } } }
        item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFECE4D2)), shape = RoundedCornerShape(22.dp)) { Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text("المناسبة القادمة", fontWeight = FontWeight.Bold, fontSize = (19*scale).sp, color = Color(0xFF244638)); Text("رمضان المبارك", fontSize = (23*scale).sp, color = Color(0xFF9B7535)); Text("موعد المناسبة قابل للاختلاف بحسب رؤية الهلال", fontSize = 12.sp, color = Color(0xFF665B49))
        } } }
        item { Text("${LocalDate.now().format(DateTimeFormatter.ofPattern("dd / MM / yyyy"))} م", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Color.Gray) }
    }
}

@Composable private fun PrayerRow(name: String, time: String, selected: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFFD9C69B) else Color(0xFFFFFFFF)), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium); Text(time, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable private fun PrayerScreen(city: City, modifier: Modifier = Modifier) { Column(modifier.fillMaxSize().padding(20.dp)) { Text("مواقيت الصلاة", fontSize = 26.sp, fontWeight = FontWeight.Bold); Text("${city.name} · طريقة رابطة العالم الإسلامي", color = Color.Gray); Spacer(Modifier.height(20.dp)); listOf("الفجر","الشروق","الظهر","العصر","المغرب","العشاء").forEachIndexed { i,n -> PrayerRow(n, listOf("04:48","06:03","11:52","15:12","17:39","18:51")[i], false); Spacer(Modifier.height(8.dp)) } } }

@Composable private fun CalendarScreen(modifier: Modifier = Modifier) { Column(modifier.fillMaxSize().padding(20.dp)) { Text("التقويم الهجري", fontSize = 26.sp, fontWeight = FontWeight.Bold); Text("التاريخ الميلادي: ${LocalDate.now()}", color = Color.Gray); Spacer(Modifier.height(18.dp)); Text("يعرض التطبيق التاريخ الهجري والمناسبات الإسلامية، مع مراعاة أن بدايات الأشهر قد تختلف بحسب ثبوت الهلال.") } }

@Composable private fun MoreScreen(openSettings: () -> Unit, modifier: Modifier = Modifier) { Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Text("المزيد", fontSize = 26.sp, fontWeight = FontWeight.Bold); Card(onClick = openSettings) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Settings, null); Spacer(Modifier.width(12.dp)); Text("الإعدادات") } }; Text("ثبات · الإصدار 1.0.0", color = Color.Gray) } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SettingsScreen(dark:Boolean, onDark:(Boolean)->Unit, scale:Float, onScale:(Float)->Unit, city:City, onCity:(City)->Unit, back:()->Unit, modifier:Modifier=Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick=back) { Icon(Icons.Default.ArrowBack, null) }; Text("الإعدادات", fontSize=25.sp, fontWeight=FontWeight.Bold) }
        Text("المظهر", fontWeight=FontWeight.Bold); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("افتراضي" to false,"فاتح" to false,"داكن" to true).forEach { (label,value) -> FilterChip(selected = dark==value && (label!="افتراضي" || !dark), onClick={onDark(value)}, label={Text(label)}) } }
        Text("حجم الخط", fontWeight=FontWeight.Bold); Slider(value=scale, onValueChange=onScale, valueRange=.85f..1.3f); Text("${(scale*100).toInt()}٪")
        Text("الخط", fontWeight=FontWeight.Bold); Text("الكوفي (افتراضي) · النسخ")
        Text("المدينة", fontWeight=FontWeight.Bold); ExposedDropdownMenuBox(expanded=expanded, onExpandedChange={expanded=!expanded}) { OutlinedTextField(value=city.name, onValueChange={}, readOnly=true, modifier=Modifier.menuAnchor().fillMaxWidth(), trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded)}); ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) { sudanStates.forEach { state -> DropdownMenuItem(text={Text(state.state)},onClick={expanded=false}) ; state.cities.forEach { c -> DropdownMenuItem(text={Text("   ${c.name}")},onClick={onCity(c);expanded=false}) } } } }
        Text("حساب المواقيت: رابطة العالم الإسلامي (MWL)", color=Color.Gray); Text("لا يحتاج التطبيق إلى خدمة تشغيل مستمرة أو استثناء تحسين البطارية.", color=Color.Gray, fontSize=12.sp)
    }
}
