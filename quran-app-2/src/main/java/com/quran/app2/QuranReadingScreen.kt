package com.quran.app2

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

private val readingSurahNames = listOf(
    "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال", "التوبة", "يونس",
    "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف", "مريم", "طه",
    "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم",
    "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
    "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
    "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
    "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
    "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
    "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
    "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
    "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
    "المسد", "الإخلاص", "الفلق", "الناس"
)

private data class ReadingPalette(
    val name: String, val background: Color, val ink: Color, val gold: Color, val card: Color
)

private val readingPalettes = listOf(
    ReadingPalette("المصحفي الكلاسيكي", Color(0xFFF5EEDC), Color(0xFF35291F), Color(0xFFB28A43), Color(0xFFE9DFC8)),
    ReadingPalette("الأخضر الإسلامي", Color(0xFF123C32), Color(0xFFF5EEDC), Color(0xFFD2AE62), Color(0xFF1D5144)),
    ReadingPalette("الليلي الداكن", Color(0xFF17191C), Color(0xFFF2EEE5), Color(0xFFC5A15B), Color(0xFF292D32)),
    ReadingPalette("الأخضر الفاتح", Color(0xFFE6F0E5), Color(0xFF234B37), Color(0xFF9A7B3D), Color(0xFFD4E5D3)),
    ReadingPalette("الرملي", Color(0xFFE8D8BD), Color(0xFF493525), Color(0xFFAD8547), Color(0xFFDCC8A8))
)

private val mushafDisplayFont = FontFamily.Default
private val kufiDisplayFont = FontFamily(Font(com.quran.app2.R.font.notokufi_arabic))
private const val READING_PREFS = "quran_reading_preferences"

private data class ReadingOptions(
    val count: Int = 1,
    val fontSize: Float = 32f,
    val palette: Int = 0,
    val numbers: Boolean = true,
    val weight: Int = 400,
    val spacing: Float = 1f,
    val centered: Boolean = true,
    val frame: Boolean = true,
    val font: Int = 0
)

@Composable
fun QuranReadingScreen(surahNumber: Int) {
    val context = LocalContext.current
    val store = remember(context) { context.getSharedPreferences(READING_PREFS, Context.MODE_PRIVATE) }
    var options by remember {
        mutableStateOf(
            ReadingOptions(
                count = store.getInt("count", 1).coerceIn(1, 10),
                fontSize = store.getFloat("size", 32f).coerceIn(22f, 54f),
                palette = store.getInt("palette", 0).coerceIn(0, 4),
                numbers = store.getBoolean("numbers", true),
                weight = store.getInt("weight", 400).coerceIn(300, 700),
                spacing = store.getFloat("spacing", 1f).coerceIn(0.8f, 1.8f),
                centered = store.getBoolean("centered", true),
                frame = store.getBoolean("frame", true),
                font = store.getInt("font", 0).coerceIn(0, 1)
            )
        )
    }
    var surah by remember(surahNumber) { mutableStateOf<QuranTextRepository.SurahText?>(null) }
    var loadFailed by remember(surahNumber) { mutableStateOf(false) }
    var firstVerse by remember(surahNumber) { mutableIntStateOf(1) }
    var controlsExpanded by remember { mutableStateOf(true) }
    var showTafsir by remember { mutableStateOf(false) }
    var tafsir by remember { mutableStateOf<List<TafsirRepository.TafsirAyah>>(emptyList()) }
    var tafsirLoading by remember { mutableStateOf(false) }
    var tafsirError by remember { mutableStateOf<String?>(null) }
    var shareError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val palette = readingPalettes[options.palette]

    LaunchedEffect(surahNumber) {
        val loaded = runCatching { QuranTextRepository.getSurah(surahNumber) }.getOrNull()
        surah = loaded
        loadFailed = loaded == null
    }
    LaunchedEffect(options) {
        store.edit()
            .putInt("count", options.count).putFloat("size", options.fontSize)
            .putInt("palette", options.palette).putBoolean("numbers", options.numbers)
            .putInt("weight", options.weight).putFloat("spacing", options.spacing)
            .putBoolean("centered", options.centered).putBoolean("frame", options.frame)
            .putInt("font", options.font).apply()
    }

    fun openTafsir() {
        showTafsir = true
        tafsir = emptyList()
        tafsirError = null
        tafsirLoading = true
        val end = minOf(firstVerse + options.count - 1, surah?.ayahs?.size ?: firstVerse)
        scope.launch {
            val response = withContext(Dispatchers.IO) {
                runCatching { (firstVerse..end).map { TafsirRepository.getAyahTafsir(context, surahNumber, it) } }
            }
            response.onSuccess { tafsir = it }.onFailure { tafsirError = it.message ?: "تعذّر تحميل التفسير" }
            tafsirLoading = false
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            surah == null && !loadFailed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            loadFailed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("تعذّر تحميل السورة")
            }
            else -> {
                val data = surah!!
                val shown = data.ayahs.drop(firstVerse - 1).take(options.count)
                val lastVerse = shown.lastOrNull()?.numberInSurah ?: firstVerse
                Column(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                            .background(palette.background)
                            .pointerInput(firstVerse, options.count, data.ayahs.size) {
                                var dx = 0f
                                var dy = 0f
                                detectDragGestures(
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dx += amount.x
                                        dy += amount.y
                                    },
                                    onDragEnd = {
                                        // الاتجاه الرأسي أو الأفقي الأكثر وضوحاً هو الذي يحدد حركة التنقل.
                                        val horizontalSwipe = abs(dx) > abs(dy)
                                        val distance = if (horizontalSwipe) abs(dx) else abs(dy)
                                        if (distance > 48f) {
                                            // التالي: من اليمين إلى اليسار أو من أسفل إلى أعلى.
                                            // السابق: من اليسار إلى اليمين أو من أعلى إلى أسفل.
                                            val moveForward = if (horizontalSwipe) dx < 0f else dy < 0f
                                            val next = if (moveForward) firstVerse + options.count
                                                else firstVerse - options.count
                                            firstVerse = next.coerceIn(1, data.ayahs.size)
                                        }
                                        dx = 0f
                                        dy = 0f
                                    }
                                )
                            }
                    ) {
                        if (options.frame) {
                            ComposeCanvas(Modifier.fillMaxSize()) {
                                drawRoundRect(palette.gold, style = Stroke(2.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
                                drawRoundRect(palette.gold.copy(alpha = .5f), topLeft = androidx.compose.ui.geometry.Offset(8.dp.toPx(), 8.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()),
                                    style = Stroke(1.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()))
                            }
                        }
                        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp)) {
                            Text(readingSurahNames[surahNumber - 1], Modifier.fillMaxWidth(),
                                textAlign = TextAlign.End, color = palette.ink,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy((options.spacing * 8).dp)) {
                                shown.forEach { ayah ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            ayah.text, Modifier.fillMaxWidth(),
                                            textAlign = if (options.centered) TextAlign.Center else TextAlign.End,
                                            color = palette.ink, fontSize = options.fontSize.sp,
                                            lineHeight = (options.fontSize * 1.8f).sp,
                                            fontWeight = FontWeight(options.weight),
                                            fontFamily = if (options.font == 1) kufiDisplayFont else mushafDisplayFont
                                        )
                                        if (options.numbers) Text(
                                            "﴿" + ayah.numberInSurah.toArabicIndic() + "﴾",
                                            color = palette.gold, fontSize = (options.fontSize * .48f).sp
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    // يميناً: اقرأ التفسير. يساراً: مشاركة صورة الآيات.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { openTafsir() }) {
                            Icon(Icons.Filled.Book, null)
                            Spacer(Modifier.width(5.dp))
                            Text("اقرأ التفسير")
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = {
                            shareError = null
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        createQuranShareImage(context, readingSurahNames[surahNumber - 1],
                                            shown.map { it.text to it.numberInSurah }, palette, options.numbers, options.fontSize)
                                    }
                                }
                                result.onSuccess { uri ->
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "مشاركة الآيات"))
                                }.onFailure { shareError = it.message ?: "تعذّرت مشاركة الصورة" }
                            }
                        }) { Icon(Icons.Filled.Share, contentDescription = "مشاركة صورة الآيات") }
                    }
                    shareError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("لوحة التحكم", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { controlsExpanded = !controlsExpanded }) {
                                    Icon(if (controlsExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                        contentDescription = if (controlsExpanded) "طي لوحة التحكم" else "توسيع لوحة التحكم")
                                }
                            }
                            if (controlsExpanded) Column(
                                Modifier.fillMaxWidth().heightIn(max = 155.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("عدد الآيات", Modifier.weight(1f))
                                    IconButton(onClick = { options = options.copy(count = (options.count - 1).coerceAtLeast(1)); firstVerse = 1 }) {
                                        Icon(Icons.Filled.Remove, "تقليل عدد الآيات")
                                    }
                                    Text(options.count.toString(), fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { options = options.copy(count = (options.count + 1).coerceAtMost(10)); firstVerse = 1 }) {
                                        Icon(Icons.Filled.Add, "زيادة عدد الآيات")
                                    }
                                }
                                ReadingSlider("حجم الخط", options.fontSize, 22f..54f) { options = options.copy(fontSize = it) }
                                ReadingSlider("سماكة الخط", options.weight.toFloat(), 300f..700f) {
                                    options = options.copy(weight = (it / 100).toInt() * 100)
                                }
                                ReadingSlider("المسافة", options.spacing, .8f..1.8f) { options = options.copy(spacing = it) }
                                Text("نوع الخط", style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(options.font == 0, { options = options.copy(font = 0) })
                                    Text("الافتراضي")
                                    Spacer(Modifier.width(14.dp))
                                    RadioButton(options.font == 1, { options = options.copy(font = 1) })
                                    Text("كوفي عربي")
                                }
                                Text("نمط الألوان", style = MaterialTheme.typography.titleSmall)
                                readingPalettes.forEachIndexed { index, item ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .background(if (options.palette == index) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                        .padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(options.palette == index, { options = options.copy(palette = index) })
                                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(item.background))
                                        Text(item.name, Modifier.padding(start = 8.dp))
                                    }
                                }
                                ReadingSwitch("إظهار أرقام الآيات", options.numbers) { options = options.copy(numbers = it) }
                                ReadingSwitch("محاذاة وسطية", options.centered) { options = options.copy(centered = it) }
                                ReadingSwitch("الإطار الزخرفي", options.frame) { options = options.copy(frame = it) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { options = ReadingOptions(); firstVerse = 1 }) {
                                        Icon(Icons.Filled.RestartAlt, null); Text("إعادة الضبط")
                                    }
                                    Button(onClick = { store.edit().putBoolean("saved", true).apply() }) {
                                        Icon(Icons.Filled.Save, null); Text("حفظ الإعدادات")
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(enabled = firstVerse > 1, onClick = { firstVerse = (firstVerse - options.count).coerceAtLeast(1) }) {
                            Icon(Icons.Filled.ArrowBack, null); Text("السابقة")
                        }
                        Text(firstVerse.toArabicIndic() + " – " + lastVerse.toArabicIndic(),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(enabled = lastVerse < data.ayahs.size, onClick = {
                            firstVerse = (firstVerse + options.count).coerceAtMost(data.ayahs.size)
                        }) { Text("التالية"); Icon(Icons.Filled.ArrowForward, null) }
                    }
                }
            }
        }
    }

    if (showTafsir) Dialog(
        onDismissRequest = { showTafsir = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxWidth(.94f).fillMaxHeight(.82f),
            shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("تفسير " + readingSurahNames[surahNumber - 1], Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = { showTafsir = false }) { Icon(Icons.Filled.Close, "إغلاق") }
                }
                HorizontalDivider()
                when {
                    tafsirLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    tafsirError != null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(tafsirError!!, color = MaterialTheme.colorScheme.error)
                    }
                    else -> Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        tafsir.forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("الآية " + item.ayahNumber.toArabicIndic(), color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleMedium)
                                Text(item.text, style = MaterialTheme.typography.bodyLarge, lineHeight = 29.sp)
                            }
                        }
                        Text(TafsirRepository.SOURCE_ATTRIBUTION, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = { showTafsir = false }, Modifier.fillMaxWidth()) { Text("إغلاق") }
            }
        }
    }
}

@Composable
private fun ReadingSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValue: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(82.dp), style = MaterialTheme.typography.bodySmall)
        Slider(value, onValue, valueRange = range, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ReadingSwitch(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChecked)
    }
}

private fun Int.toArabicIndic(): String = toString().map {
    if (it in '0'..'9') ('٠'.code + (it - '0')).toChar() else it
}.joinToString("")

private fun createQuranShareImage(
    context: Context, surahName: String, ayahs: List<Pair<String, Int>>,
    palette: ReadingPalette, showNumbers: Boolean, fontSize: Float
): Uri {
    val width = 1080
    val height = 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.background.toArgb())
    val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.gold.toArgb(); style = Paint.Style.STROKE; strokeWidth = 5f
    }
    canvas.drawRoundRect(42f, 42f, 1038f, 1878f, 32f, 32f, frame)
    frame.strokeWidth = 2f
    canvas.drawRoundRect(62f, 62f, 1018f, 1858f, 24f, 24f, frame)

    // رسم أيقونة التطبيق الفعلية في أعلى اليمين.
    runCatching {
        val icon: Drawable? = context.getDrawable(com.quran.app2.R.mipmap.ic_launcher)
        icon?.setBounds(900, 86, 990, 176)
        icon?.draw(canvas)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.ink.toArgb(); textSize = 48f; textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    canvas.drawText(surahName, 850f, 150f, titlePaint)

    val text = buildString {
        ayahs.forEach { pair ->
            append(pair.first)
            if (showNumbers) append(" ﴿").append(pair.second.toArabicIndic()).append("﴾")
            append("\n\n")
        }
    }.trim()
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.ink.toArgb(); textSize = (fontSize * 2.05f).coerceIn(48f, 112f)
        typeface = Typeface.create("serif", Typeface.NORMAL)
    }
    val textWidth = 840
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, textWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setTextDirection(android.text.TextDirectionHeuristics.RTL)
        .setLineSpacing(20f, 1.35f)
        .setIncludePad(true)
        .build()
    canvas.save()
    canvas.translate((width - textWidth) / 2f, ((height - layout.height) / 2f).coerceAtLeast(320f))
    layout.draw(canvas)
    canvas.restore()

    val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.ink.toArgb(); textSize = 46f; textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    val start = ayahs.first().second.toArabicIndic()
    val end = ayahs.last().second.toArabicIndic()
    val range = if (ayahs.size == 1) "$surahName - $start" else "$surahName - $start–$end"
    canvas.drawText(range, width / 2f, 1775f, footer)

    val file = File(context.cacheDir, "quran-ayahs-" + System.currentTimeMillis() + ".png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
}

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt()
)
