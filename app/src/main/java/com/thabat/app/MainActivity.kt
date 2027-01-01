package com.thabat.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.thabat.app.data.City
import com.thabat.app.data.defaultCity
import com.thabat.app.data.sudanStates
import com.thabat.app.data.prayer.PrayerEngine
import com.thabat.app.data.prayer.PrayerMoment
import com.thabat.app.data.prayer.PrayerName
import com.thabat.app.ui.ThabatTheme
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PREFS = "thabat_clean_preferences"
private const val CHANNEL = "thabat_prayer_status"
private const val NOTIFICATION_ID = 5200
private val zone = ZoneId.of("Africa/Khartoum")
private val emerald = Color(0xFF123D32)
private val gold = Color(0xFFC5A45C)

class MainActivity : ComponentActivity() {
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { refreshStatusNotification(this); PrayerStatusScheduler.schedule(this); PrayerAlertScheduler.schedule(this) }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureThabatNotificationChannels(this)
        setContent {
            refreshStatusNotification(this@MainActivity)
            PrayerStatusScheduler.schedule(this@MainActivity)
            PrayerAlertScheduler.schedule(this@MainActivity)
            var permissionAsked by remember { mutableStateOf(false) }
            var openAdhanInitially by remember { mutableStateOf(intent.getBooleanExtra("open_adhan", false)) }
            ThabatTheme {
                ThabatApp(
                    context = this,
                    requestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= 33 && !permissionAsked) {
                            permissionAsked = true
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else refreshStatusNotification(this)
                    },
                    startOnAdhan = openAdhanInitially
                )
            }
        }
    }
}

@Composable
private fun ThabatApp(context: Context, requestNotificationPermission: () -> Unit, startOnAdhan: Boolean) {
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var city by remember {
        val cityName = prefs.getString("city", defaultCity.name) ?: defaultCity.name
        mutableStateOf(sudanStates.flatMap { it.cities }.firstOrNull { it.name == cityName } ?: defaultCity)
    }
    var screen by remember { mutableStateOf(false) }
    var adhanScreen by remember { mutableStateOf(startOnAdhan) }
    var theme by remember { mutableStateOf(prefs.getString("theme", "SYSTEM") ?: "SYSTEM") }
    var font by remember { mutableStateOf(prefs.getString("font", "الكوفي") ?: "الكوفي") }
    var fontSize by remember { mutableFloatStateOf(prefs.getInt("font_size", 14).toFloat()) }
    var notification by remember { mutableStateOf(prefs.getBoolean("persistent", true)) }
    var prayerAlerts by remember { mutableStateOf(prefs.getBoolean("prayer_alerts", false)) }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = theme == "DARK" || (theme == "SYSTEM" && systemDark)
    val textColor = if (dark) Color(0xFFF4F0E5) else Color(0xFF193B31)
    val background = if (dark) Color(0xFF0D211B) else Color(0xFFF5F2E9)
    val scale = fontSize / 14f
    val selectedTypeface = when (font) { "النسخ" -> FontFamily(Font(R.font.amiri_regular)); "شهرزاد الجديد" -> FontFamily(Font(R.font.scheherazade_new_regular)); else -> FontFamily(Font(R.font.noto_kufi_arabic_variable)) }
    LaunchedEffect(Unit) { if (notification) requestNotificationPermission() }

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = gold, background = background, surface = Color(0xFF17372D), onSurface = textColor) else lightColorScheme(primary = emerald, background = background, surface = Color.White, onSurface = textColor)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = selectedTypeface, textAlign = TextAlign.End)) {
            Scaffold(containerColor = background) { padding ->
                if (adhanScreen) {
                    AdhanScreen(context = context, onBack = { adhanScreen = false }, dark = dark)
                } else if (screen) {
                    SettingsScreen(
                        modifier = Modifier.padding(padding), city = city, onCity = {
                            city = it; prefs.edit().putString("city", it.name).apply()
                            if (notification) refreshStatusNotification(context)
                            if (prayerAlerts) PrayerAlertScheduler.schedule(context)
                        },
                        theme = theme, onTheme = { theme = it; prefs.edit().putString("theme", it).apply() },
                        font = font, onFont = { font = it; prefs.edit().putString("font", it).apply() },
                        fontSize = fontSize, onFontSize = { fontSize = it; prefs.edit().putInt("font_size", it.toInt()).apply() },
                        prayerAlerts = prayerAlerts, onPrayerAlerts = { enabled ->
                            prayerAlerts = enabled; prefs.edit().putBoolean("prayer_alerts", enabled).apply()
                            if (enabled) { requestNotificationPermission(); PrayerAlertScheduler.schedule(context) } else PrayerAlertScheduler.cancel(context)
                        },
                        notification = notification, onNotification = {
                            notification = it; prefs.edit().putBoolean("persistent", it).apply()
                            if (it) { requestNotificationPermission(); refreshStatusNotification(context); PrayerStatusScheduler.schedule(context) } else { PrayerStatusScheduler.cancel(context); NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
                        },
                        back = { screen = false }, scale = scale, openAdhan = { adhanScreen = true }
                    )
                } else {
                    HomeScreen(city, scale, font, notification, textColor, { screen = true }, Modifier.padding(padding), { adhanScreen = true })
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(city: City, scale: Float, font: String, notification: Boolean, textColor: Color, settings: () -> Unit, modifier: Modifier, openAdhan: () -> Unit) {
    var now by remember { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(Unit) {
        while (true) { now = ZonedDateTime.now(zone); kotlinx.coroutines.delay(1000) }
    }
    val engine = remember { PrayerEngine(zone) }
    val prayers = remember(now.toLocalDate(), city) { engine.calculate(now.toLocalDate(), city) }
    val next = remember(now, city) { engine.nextPrayer(now, city) }
    val previous = remember(now, city) { engine.previousPrayer(now, city) }
    val intervalMillis = Duration.between(previous.dateTime, next.dateTime).toMillis().coerceAtLeast(1L)
    val elapsedMillis = Duration.between(previous.dateTime, now.toLocalDateTime()).toMillis().coerceIn(0L, intervalMillis)
    val progress = elapsedMillis.toFloat() / intervalMillis.toFloat()
    val hijri = remember(now, city) {
        val religious = engine.religiousDateTime(now, city).toLocalDate()
        val h = HijrahDate.from(religious)
        val months = listOf("محرم","صفر","ربيع الأول","ربيع الآخر","جمادى الأولى","جمادى الآخرة","رجب","شعبان","رمضان","شوال","ذو القعدة","ذو الحجة")
        "${h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)} ${months[h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)-1]} هـ"
    }
    val upcoming = remember(now.toLocalDate()) { com.thabat.app.data.calendar.UpcomingIslamicEvent.next(now.toLocalDate()) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale.US) }
    val remaining = Duration.between(now.toLocalDateTime(), next.dateTime).coerceAtLeast(Duration.ZERO)
    val remainingText = "%02d:%02d:%02d".format(Locale.US, remaining.toHours(), remaining.toMinutesPart(), remaining.toSecondsPart())
    val typeface = when (font) { "النسخ" -> FontFamily(Font(R.font.amiri_regular)); "شهرزاد الجديد" -> FontFamily(Font(R.font.scheherazade_new_regular)); else -> FontFamily(Font(R.font.noto_kufi_arabic_variable)) }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("ثبات", Modifier.weight(1f), fontSize = (25*scale).sp, fontWeight = FontWeight.Bold, color = textColor, fontFamily = typeface, textAlign = TextAlign.End)
                IconButton(onClick = openAdhan) { Icon(Icons.Default.Notifications, "شاشة الأذان", tint = gold) }
                IconButton(onClick = settings) { Icon(Icons.Default.Settings, "الإعدادات", tint = gold) }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = emerald), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("الصلاة القادمة", color = Color(0xFFE6D9B9), fontSize = (14*scale).sp, fontFamily = typeface, textAlign = TextAlign.End)
                            Text(next.name.arabic, color = Color.White, fontSize = (27*scale).sp, fontWeight = FontWeight.Bold, fontFamily = typeface, textAlign = TextAlign.End)
                            Text("${city.name} · السودان", color = Color.White.copy(alpha = .8f), fontSize = (11*scale).sp, textAlign = TextAlign.End)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(next.dateTime.format(timeFormatter), Modifier.fillMaxWidth(), color = Color(0xFFE6C987),
                                    fontSize = (23*scale).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start, maxLines = 1)
                                Text(remainingText, Modifier.fillMaxWidth(), color = Color.White,
                                    fontSize = (17*scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start, maxLines = 1)
                            }
                            Text("متبقي", color = Color(0xFFE6D9B9), fontSize = (12*scale).sp, fontFamily = typeface, textAlign = TextAlign.Start)
                        }
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = gold, trackColor = Color.White.copy(alpha = .2f))
                }
            }
        }
        item {
            val prayerCardGreen = Color(0xFF06382D)
            val prayerTileGreen = Color(0xFF07503F)
            val prayerGold = Color(0xFFD8B968)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = prayerCardGreen),
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, prayerGold.copy(alpha = .8f))
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("مواقيت الصلاة", Modifier.fillMaxWidth(), fontSize = (19 * scale).sp,
                        fontWeight = FontWeight.Bold, color = Color(0xFFFFE8AC),
                        fontFamily = typeface, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    Text(hijri, Modifier.fillMaxWidth(), fontSize = (11 * scale).sp,
                        color = Color(0xFFCDBB8A), fontFamily = typeface, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    prayers.chunked(3).forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { moment ->
                                val selected = moment.name == next.name
                                Column(
                                    Modifier.weight(1f).height(130.dp)
                                        .background(if (selected) Color(0xFF087A5A) else prayerTileGreen, RoundedCornerShape(17.dp))
                                        .padding(horizontal = 4.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    PrayerTimeGlyph(moment.name.arabic, if (selected) Color(0xFFFFD878) else prayerGold, Modifier.size(38.dp))
                                    Spacer(Modifier.height(5.dp))
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(moment.name.arabic, Modifier.weight(1f), fontSize = (13 * scale).sp, color = Color.White,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontFamily = typeface, textAlign = TextAlign.End, maxLines = 1)
                                        Spacer(Modifier.width(3.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(moment.dateTime.format(timeFormatter), Modifier.weight(1f), fontSize = (13 * scale).sp,
                                                color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start, maxLines = 1)
                                        }
                                    }
                                    if (selected) {
                                        Spacer(Modifier.height(3.dp))
                                        Text("القادمة", fontSize = (9 * scale).sp, color = Color(0xFFFFE5A1),
                                            fontWeight = FontWeight.Bold, fontFamily = typeface)
                                    }
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                        if (rowIndex == 0) Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        item {
            UpcomingOccasionCard(
                eventName = upcoming?.name,
                eventDate = upcoming?.date,
                hijriLabel = upcoming?.hijriLabel,
                today = now.toLocalDate(),
                scale = scale,
                typeface = typeface
            )
        }
    }
}


@Composable
private fun PrayerTimeGlyph(prayerName: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val stroke = 2.dp.toPx()
        val radius = size.minDimension * .22f
        when {
            prayerName.contains("الفجر") || prayerName.contains("العشاء") -> {
                drawCircle(tint, radius, Offset(cx - radius * .12f, cy))
                drawCircle(Color(0xFF07503F), radius * .88f, Offset(cx + radius * .48f, cy - radius * .36f))
                drawLine(tint, Offset(cx + radius * .65f, cy - radius * 1.15f), Offset(cx + radius * .65f, cy - radius * .68f), stroke)
                drawLine(tint, Offset(cx + radius * .42f, cy - radius * .92f), Offset(cx + radius * .88f, cy - radius * .92f), stroke)
            }
            prayerName.contains("الشروق") || prayerName.contains("المغرب") -> {
                drawArc(tint, 180f, 180f, false, Offset(cx - radius, cy - radius * .45f),
                    androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(stroke))
                drawLine(tint, Offset(cx - radius * 1.5f, cy + radius * .55f), Offset(cx + radius * 1.5f, cy + radius * .55f), stroke)
                drawLine(tint, Offset(cx - radius * 1.1f, cy + radius * 1.05f), Offset(cx - radius * .5f, cy + radius * .82f), stroke)
                drawLine(tint, Offset(cx - radius * .2f, cy + radius * .82f), Offset(cx + radius * .4f, cy + radius * 1.05f), stroke)
            }
            else -> {
                drawCircle(tint, radius, Offset(cx, cy))
                for (i in 0 until 8) {
                    val angle = Math.PI * i / 4.0
                    val inner = radius * 1.45f
                    val outer = radius * 2.05f
                    drawLine(tint,
                        Offset(cx + kotlin.math.cos(angle).toFloat() * inner, cy + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(cx + kotlin.math.cos(angle).toFloat() * outer, cy + kotlin.math.sin(angle).toFloat() * outer),
                        stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun UpcomingOccasionCard(
    eventName: String?,
    eventDate: LocalDate?,
    hijriLabel: String?,
    today: LocalDate,
    scale: Float,
    typeface: FontFamily
) {
    val darkEmerald = Color(0xFF062B22)
    val deepEmerald = Color(0xFF0B382D)
    val softGold = Color(0xFFD0AE65)
    val paleGold = Color(0xFFE8D7A9)
    val days = eventDate?.let { Duration.between(today.atStartOfDay(), it.atStartOfDay()).toDays().coerceAtLeast(0) }
    val hijriText = eventDate?.let {
        val h = HijrahDate.from(it)
        val months = listOf("محرم","صفر","ربيع الأول","ربيع الآخر","جمادى الأولى","جمادى الآخرة","رجب","شعبان","رمضان","شوال","ذو القعدة","ذو الحجة")
        "${h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)} ${months[h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)-1]} ${h.get(java.time.temporal.ChronoField.YEAR)} هـ"
    } ?: hijriLabel.orEmpty()
    val dateText = eventDate?.format(DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US)) ?: "--"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = darkEmerald),
        border = androidx.compose.foundation.BorderStroke(1.dp, softGold.copy(alpha = .75f))
    ) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = softGold.copy(alpha = .35f),
                    topLeft = Offset(7.dp.toPx(), 7.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width - 14.dp.toPx(), size.height - 14.dp.toPx()),
                    cornerRadius = CornerRadius(17.dp.toPx()),
                    style = Stroke(stroke)
                )
                // Subtle geometric corner ornaments, drawn as vectors.
                val x = 13.dp.toPx()
                val y = 13.dp.toPx()
                for (i in 0..3) {
                    val inset = i * 5.dp.toPx()
                    drawLine(softGold.copy(alpha = .18f), Offset(x + inset, y), Offset(x, y + inset), stroke)
                }
                val cx = size.width - 25.dp.toPx()
                val cy = 25.dp.toPx()
                drawCircle(softGold.copy(alpha = .7f), radius = 2.dp.toPx(), center = Offset(cx, cy))
                drawLine(softGold.copy(alpha = .55f), Offset(cx - 7.dp.toPx(), cy), Offset(cx + 7.dp.toPx(), cy), stroke)
                drawLine(softGold.copy(alpha = .55f), Offset(cx, cy - 7.dp.toPx()), Offset(cx, cy + 7.dp.toPx()), stroke)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // RTL: the descriptive text is on the right.
                Column(
                    Modifier.weight(1.05f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "المناسبة القادمة",
                        color = Color(0xFF75D7B0),
                        fontSize = (13 * scale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = typeface,
                        textAlign = TextAlign.End
                    )
                    Text(
                        eventName ?: "لا توجد مناسبة محددة",
                        color = Color(0xFFFFF8E8),
                        fontSize = (19 * scale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = typeface,
                        textAlign = TextAlign.End,
                        lineHeight = (27 * scale).sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "قابل للاختلاف برؤية الهلال",
                        color = paleGold.copy(alpha = .82f),
                        fontSize = (10 * scale).sp,
                        fontFamily = typeface,
                        textAlign = TextAlign.End
                    )
                }
                Box(
                    Modifier.width(1.dp).height(112.dp)
                        .background(softGold.copy(alpha = .45f), RoundedCornerShape(1.dp))
                )
                // The dates and numeric countdown sit on the left.
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(deepEmerald, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("الميلادي", Modifier.fillMaxWidth(), color = paleGold, fontSize = (10 * scale).sp, fontFamily = typeface, textAlign = TextAlign.End)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(dateText, Modifier.fillMaxWidth(), color = Color.White, fontSize = (13 * scale).sp,
                                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start, maxLines = 1)
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth()
                            .background(deepEmerald, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("الهجري", Modifier.fillMaxWidth(), color = paleGold, fontSize = (10 * scale).sp, fontFamily = typeface, textAlign = TextAlign.End)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(hijriText, Modifier.fillMaxWidth(), color = Color.White, fontSize = (11 * scale).sp,
                                fontWeight = FontWeight.Medium, textAlign = TextAlign.Start)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .background(softGold, RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                if (days == null) "—" else days.toString(),
                                color = darkEmerald, fontSize = (15 * scale).sp,
                                fontWeight = FontWeight.Bold, textAlign = TextAlign.Start
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                        Text("يوم متبقي", color = darkEmerald, fontSize = (11 * scale).sp, fontWeight = FontWeight.Bold, fontFamily = typeface)
                    }
                }
            }
        }
    }
}


@Composable
private fun SettingsScreen(
    modifier: Modifier, city: City, onCity: (City) -> Unit, theme: String, onTheme: (String) -> Unit,
    font: String, onFont: (String) -> Unit, fontSize: Float, onFontSize: (Float) -> Unit,
    prayerAlerts: Boolean, onPrayerAlerts: (Boolean) -> Unit, notification: Boolean, onNotification: (Boolean) -> Unit, back: () -> Unit, scale: Float, openAdhan: () -> Unit
) {
    var openSection by remember { mutableStateOf(0) }
    var cityPicker by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, "رجوع") }
        }
        SettingSection(0, openSection, { openSection = if (openSection == 0) -1 else 0 }, "الموقع ومواقيت الصلاة", Icons.Default.LocationOn) {
            Text("الولاية والمدينة", fontWeight = FontWeight.SemiBold)
            OutlinedButton(onClick = { cityPicker = true }, modifier = Modifier.fillMaxWidth()) { Text(city.name) }
            Text("طريقة الحساب: رابطة العالم الإسلامي (MWL)", color = Color.Gray)
            Text("مذهب العصر: الشافعي (ثابت)", color = Color.Gray)
        }
        SettingSection(1, openSection, { openSection = if (openSection == 1) -1 else 1 }, "الأذان والتنبيهات", Icons.Default.Notifications) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("تنبيهات الأذان بصوت الحرم", Modifier.weight(1f))
                Switch(checked = prayerAlerts, onCheckedChange = onPrayerAlerts)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("الإشعار الدائم للصلاة القادمة", Modifier.weight(1f))
                Switch(checked = notification, onCheckedChange = onNotification)
            }
            OutlinedButton(onClick = openAdhan, modifier = Modifier.fillMaxWidth()) { Text("فتح شاشة الأذان") }
            Text("يُظهر اليوم الهجري والصلاة القادمة والعد التنازلي.", color = Color.Gray, fontSize = 12.sp)
            Text("يعمل التنبيه عند دخول وقت الصلاة، ويُعاد ضبطه بعد تشغيل الجهاز.", color = Color.Gray, fontSize = 12.sp)
        }
        SettingSection(2, openSection, { openSection = if (openSection == 2) -1 else 2 }, "المظهر والخط", Icons.Default.Settings) {
            Text("المظهر")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("SYSTEM" to "تلقائي", "LIGHT" to "فاتح", "DARK" to "داكن").forEach { (value, label) ->
                    FilterChip(selected = theme == value, onClick = { onTheme(value) }, label = { Text(label) })
                }
            }
            Text("الخط")
            Column {
                listOf("الكوفي", "النسخ", "شهرزاد الجديد").forEach { name ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = font == name, onClick = { onFont(name) })
                        Text(name)
                    }
                }
            }
            Text("حجم الخط: ${fontSize.toInt()} sp")
            Slider(value = fontSize, onValueChange = onFontSize, valueRange = 12f..24f, steps = 11)
        }
    }
    if (cityPicker) {
        var selectedState by remember { mutableStateOf(sudanStates.firstOrNull { it.cities.contains(city) } ?: sudanStates[1]) }
        AlertDialog(onDismissRequest = { cityPicker = false }, title = { Text("اختيار المدينة") }, text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                androidx.compose.foundation.lazy.LazyColumn {
                    sudanStates.forEach { state ->
                        item { TextButton(onClick = { selectedState = state }) { Text(state.state, fontWeight = FontWeight.Bold) } }
                        if (selectedState == state) items(state.cities.size) { index ->
                            TextButton(onClick = { onCity(state.cities[index]); cityPicker = false }) { Text("　${state.cities[index].name}") }
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { cityPicker = false }) { Text("إغلاق") } })
    }
}

@Composable
private fun SettingSection(index: Int, open: Int, toggle: () -> Unit, title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            TextButton(onClick = toggle, modifier = Modifier.fillMaxWidth()) {
                Icon(icon, null, tint = gold); Spacer(Modifier.width(8.dp)); Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold); Text(if (open == index) "−" else "+")
            }
            if (open == index) Column(verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
        }
    }
}

private fun createStatusChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= 26) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "الإشعار الدائم", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "الصلاة القادمة والوقت المتبقي"
                setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build())
                enableVibration(false)
            })
        }
    }
}

internal fun refreshStatusNotification(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (!prefs.getBoolean("persistent", true)) return
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val cityName = prefs.getString("city", defaultCity.name) ?: defaultCity.name
    val city = sudanStates.flatMap { it.cities }.firstOrNull { it.name == cityName } ?: defaultCity
    val now = ZonedDateTime.now(zone)
    val engine = PrayerEngine(zone)
    val next = engine.nextPrayer(now, city)
    val previous = engine.previousPrayer(now, city)
    val interval = Duration.between(previous.dateTime, next.dateTime).toMillis().coerceAtLeast(1L)
    val elapsed = Duration.between(previous.dateTime, now.toLocalDateTime()).toMillis().coerceIn(0L, interval)
    val progress = ((elapsed * 100L) / interval).toInt().coerceIn(0, 100)
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(context, MainActivity::class.java)
    val pending = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val remainingMillis = Duration.between(now.toInstant(), next.dateTime.atZone(zone).toInstant()).toMillis().coerceAtLeast(0L)
    val manager = NotificationManagerCompat.from(context)
    try {
        val remote = android.widget.RemoteViews(context.packageName, R.layout.notification_prayer_status)
        remote.setTextViewText(R.id.notification_prayer, next.name.arabic)
        remote.setTextViewText(R.id.notification_prayer_time, next.dateTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US)))
        remote.setTextViewText(R.id.notification_remaining_label, "متبقي")
        remote.setChronometer(R.id.notification_countdown, android.os.SystemClock.elapsedRealtime() + remainingMillis, null, true)
        if (Build.VERSION.SDK_INT >= 24) remote.setChronometerCountDown(R.id.notification_countdown, true)
        remote.setProgressBar(R.id.notification_progress, 100, progress, false)
        val customNotification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCustomContentView(remote)
            .setCustomBigContentView(remote)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
        manager.notify(NOTIFICATION_ID, customNotification)
    } catch (error: Exception) {
        val fallback = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("الصلاة القادمة: ${next.name.arabic}")
            .setContentText("${next.dateTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))} · متبقي")
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
        manager.notify(NOTIFICATION_ID, fallback)
    }
}

@Composable
private fun AdhanScreen(context: Context, onBack: () -> Unit, dark: Boolean) {
    var playing by remember { mutableStateOf(AdhanPlaybackService.isPlaying) }
    LaunchedEffect(Unit) {
        while (true) { playing = AdhanPlaybackService.isPlaying; kotlinx.coroutines.delay(500) }
    }
    val fg = if (dark) Color(0xFFF4F0E5) else emerald
    val bg = if (dark) Color(0xFF17372D) else Color.White
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("الأذان", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = fg)
        Spacer(Modifier.height(24.dp))
        Text(if (playing) "الأذان قيد التشغيل" else "لا يوجد أذان قيد التشغيل", fontSize = 18.sp, color = fg)
        Spacer(Modifier.height(20.dp))
        Button(onClick = {
            if (playing) context.startService(Intent(context, AdhanPlaybackService::class.java).setAction(AdhanPlaybackService.ACTION_STOP))
        }, enabled = playing, colors = ButtonDefaults.buttonColors(containerColor = gold)) { Text("إيقاف الأذان") }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBack) { Text("رجوع", color = fg) }
    }
}
