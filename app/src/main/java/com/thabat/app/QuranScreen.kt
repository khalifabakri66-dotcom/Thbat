package com.thabat.app

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thabat.app.quran.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

private fun quranOfflineDir(context: Context, edition: String, surah: Int) =
    File(File(File(context.filesDir, "quran_offline"), edition), surah.toString())

private data class OfflineSurahEntry(val editionId: String, val surahNumber: Int, val count: Int)
private fun scanOfflineSurahs(context: Context): List<OfflineSurahEntry> {
    val root = File(context.filesDir, "quran_offline")
    return root.listFiles()?.filter { it.isDirectory }?.flatMap { editionDir ->
        editionDir.listFiles()?.filter { it.isDirectory }?.mapNotNull { surahDir ->
            val count = surahDir.listFiles()?.count { it.isFile && it.extension == "mp3" } ?: 0
            val number = surahDir.name.toIntOrNull()
            if (count == 0 || number == null) null else OfflineSurahEntry(editionDir.name, number, count)
        }.orEmpty()
    }?.sortedBy { it.surahNumber } ?: emptyList()
}
private suspend fun downloadAyah(url: String, target: File) = withContext(Dispatchers.IO) {
    target.parentFile?.mkdirs()
    val partial = File(target.parentFile, target.name + ".part")
    partial.delete()
    val connection = URL(url).openConnection()
    connection.connectTimeout = 15000
    connection.readTimeout = 30000
    try {
        connection.getInputStream().use { input ->
            partial.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                }
                output.flush()
            }
        }
        if (!partial.exists() || partial.length() == 0L) error("تعذر حفظ ملف التلاوة")
        if (target.exists()) target.delete()
        if (!partial.renameTo(target)) error("تعذر إتمام حفظ ملف التلاوة")
    } catch (t: Throwable) {
        partial.delete()
        throw t
    } finally {
        (connection as? java.net.HttpURLConnection)?.disconnect()
    }
}

@Composable
fun QuranScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gold = MaterialTheme.colorScheme.secondary
    val ivory = if (dark) Color(0xFFFFF9E9) else Color(0xFF173D31)
    val card = if (dark) Color(0xFF173B30) else Color(0xFFFFFCF5)
    val prefs = remember { context.getSharedPreferences("thabat_quran", Context.MODE_PRIVATE) }
    val playbackPrefs = remember { context.getSharedPreferences(QuranPlaybackService.PREFS, Context.MODE_PRIVATE) }

    var surahs by remember { mutableStateOf<List<QuranSurah>>(emptyList()) }
    var ayahs by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var editions by remember { mutableStateOf<List<QuranAudioEdition>>(emptyList()) }
    var surah by remember { mutableStateOf<QuranSurah?>(null) }
    var edition by remember { mutableStateOf<QuranAudioEdition?>(null) }
    var current by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var hasPlaybackQueue by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var surahMenu by remember { mutableStateOf(false) }
    var ayahFontSize by remember { mutableFloatStateOf(20f) }
    var showDownloads by remember { mutableStateOf(false) }
    var offlineEntries by remember { mutableStateOf<List<OfflineSurahEntry>>(emptyList()) }
    var deleteEntry by remember { mutableStateOf<OfflineSurahEntry?>(null) }
    var pendingOfflinePlay by remember { mutableStateOf<OfflineSurahEntry?>(null) }
    var repeatSurah by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var seekValue by remember { mutableFloatStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadedCount by remember { mutableIntStateOf(0) }
    var offlineCount by remember { mutableIntStateOf(0) }
    var offlineSizeBytes by remember { mutableStateOf(0L) }
    val listState = rememberLazyListState()
    var downloadError by remember { mutableStateOf<String?>(null) }

    fun refreshOfflineCount() {
        val e = edition ?: return
        val s = surah ?: return
        val files = quranOfflineDir(context, e.identifier, s.number).listFiles()
            ?.filter { it.isFile && it.extension == "mp3" }.orEmpty()
        offlineCount = files.size
        offlineSizeBytes = files.sumOf { it.length() }
    }

    fun sendPlayback(action: String) {
        val intent = Intent(context, QuranPlaybackService::class.java).setAction(action)
        ContextCompat.startForegroundService(context, intent)
    }

    fun startSurah(index: Int) {
        val e = edition ?: return
        if (ayahs.isEmpty()) return
        val queue = ArrayList<String>()
        val verseNumbers = IntArray(ayahs.size)
        val folder = quranOfflineDir(context, e.identifier, surah?.number ?: 1)
        ayahs.forEachIndexed { i, ayah ->
            val local = File(folder, "ayah_${ayah.number}.mp3")
            queue.add(if (local.exists() && local.length() > 0L) local.absolutePath
                else QuranRepository.ayahAudioUrl(e.identifier, ayah.number))
            verseNumbers[i] = ayah.numberInSurah
        }
        val intent = Intent(context, QuranPlaybackService::class.java).apply {
            action = QuranPlaybackService.ACTION_PLAY
            putStringArrayListExtra("queue", queue)
            putExtra("verses", verseNumbers)
            putExtra("surah", surah?.name ?: "القرآن الكريم")
            putExtra("surah_number", surah?.number ?: 1)
            putExtra("edition", e.name.ifBlank { e.englishName })
            putExtra("index", index.coerceIn(0, ayahs.lastIndex))
        }
        ContextCompat.startForegroundService(context, intent)
        current = index
        prefs.edit().putInt("last_ayah_index_${surah?.number ?: 1}", index).apply()
    }

    LaunchedEffect(Unit) {
        loading = true
        runCatching {
            surahs = QuranRepository.getSurahs()
            editions = QuranRepository.getAudioEditions()
            val saved = prefs.getString("audio_edition", "ar.alafasy")
            edition = editions.firstOrNull { it.identifier == saved }
                ?: editions.firstOrNull { it.identifier == "ar.alafasy" } ?: editions.firstOrNull()
            val n = prefs.getInt("last_surah", 1)
            surah = surahs.firstOrNull { it.number == n } ?: surahs.firstOrNull()
        }.onFailure { error = it.message ?: "تعذر تحميل بيانات القرآن" }
        loading = false
    }

    LaunchedEffect(surah?.number) {
        val n = surah?.number ?: return@LaunchedEffect
        current = -1
        runCatching { QuranRepository.getSurah(n) }
            .onSuccess {
                ayahs = it
                current = prefs.getInt("last_ayah_index_${n}", -1).takeIf { saved -> saved in it.indices } ?: -1
            }
            .onFailure { error = it.message ?: "تعذر تحميل السورة" }
        prefs.edit().putInt("last_surah", n).apply()
        refreshOfflineCount()
    }

    LaunchedEffect(edition?.identifier, surah?.number) { refreshOfflineCount() }

    LaunchedEffect(Unit) {
        while (true) {
            hasPlaybackQueue = playbackPrefs.getBoolean("has_queue", false) &&
                playbackPrefs.getString("current_surah", null) == surah?.name
            current = if (hasPlaybackQueue) playbackPrefs.getInt("current_index", -1)
                else prefs.getInt("last_ayah_index_${surah?.number ?: 1}", -1)
            playing = hasPlaybackQueue && playbackPrefs.getBoolean("is_playing", false)
            repeatSurah = playbackPrefs.getBoolean("repeat_surah", false)
            playbackSpeed = playbackPrefs.getFloat("playback_speed", 1f)
            positionMs = playbackPrefs.getLong("position_ms", 0L)
            durationMs = playbackPrefs.getLong("total_duration_ms", 0L)
            if (!isSeeking && durationMs > 0L) seekValue = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            delay(500)
        }
    }

    LaunchedEffect(current, surah?.number, ayahs.size) {
        if (current in ayahs.indices) listState.animateScrollToItem(current)
    }

    LaunchedEffect(surah?.number, edition?.identifier, ayahs.size, pendingOfflinePlay) {
        val pending = pendingOfflinePlay
        if (pending != null && pending.surahNumber == surah?.number && pending.editionId == edition?.identifier && ayahs.size == surah?.numberOfAyahs) {
            pendingOfflinePlay = null
            startSurah(0)
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text("القرآن الكريم", color = MaterialTheme.colorScheme.primary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("تلاوة وتدبّر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Text("۞", color = gold, fontSize = 30.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (hasPlaybackQueue) sendPlayback(QuranPlaybackService.ACTION_PREVIOUS) else startSurah((current - 1).coerceAtLeast(0)) }, enabled = current > 0) {
                Text("⏮", color = gold, fontSize = 19.sp)
            }
            Button(
                onClick = {
                    when {
                        playing -> sendPlayback(QuranPlaybackService.ACTION_PAUSE)
                        hasPlaybackQueue -> sendPlayback(QuranPlaybackService.ACTION_RESUME)
                        else -> startSurah(if (current >= 0) current else 0)
                    }
                },
                enabled = ayahs.isNotEmpty() && edition != null,
                modifier = Modifier.weight(1f).height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color(0xFF123F32))
            ) { Text(if (playing) "إيقاف مؤقت" else "تشغيل", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            IconButton(onClick = { if (hasPlaybackQueue) sendPlayback(QuranPlaybackService.ACTION_NEXT) else startSurah((current + 1).coerceAtMost(ayahs.lastIndex)) }, enabled = current >= 0 && current < ayahs.lastIndex) {
                Text("⏭", color = gold, fontSize = 19.sp)
            }
            IconButton(onClick = { sendPlayback(QuranPlaybackService.ACTION_STOP); current = -1; playing = false }) {
                Text("■", color = MaterialTheme.colorScheme.error, fontSize = 16.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("سرعة التلاوة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(1f, 1.25f, 1.5f).forEach { rate ->
                TextButton(onClick = {
                    val intent = Intent(context, QuranPlaybackService::class.java).setAction(QuranPlaybackService.ACTION_SPEED).putExtra("speed", rate)
                    ContextCompat.startForegroundService(context, intent)
                    playbackSpeed = rate
                }, enabled = hasPlaybackQueue) {
                    Text("${rate}×", fontSize = 12.sp, fontWeight = if (playbackSpeed == rate) FontWeight.Bold else FontWeight.Normal,
                        color = if (playbackSpeed == rate) gold else MaterialTheme.colorScheme.primary)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { showDownloads = !showDownloads; offlineEntries = scanOfflineSurahs(context) }, modifier = Modifier.weight(1f)) {
                Text(if (showDownloads) "إخفاء المحفوظات" else "السور المحمّلة على الهاتف", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    val s = surah
                    val e = edition
                    if (s != null && e != null && !downloading) {
                        downloading = true
                        downloadError = null
                        scope.launch {
                            val folder = quranOfflineDir(context, e.identifier, s.number)
                            folder.mkdirs()
                            val total = ayahs.size
                            var done = 0
                            try {
                                ayahs.forEach { a ->
                                    val target = File(folder, "ayah_${a.number}.mp3")
                                    if (!target.exists() || target.length() == 0L) downloadAyah(QuranRepository.ayahAudioUrl(e.identifier, a.number), target)
                                    done++
                                    downloadProgress = if (total == 0) 100 else done * 100 / total
                                    offlineSizeBytes = folder.listFiles()?.filter { it.isFile && it.extension == "mp3" }?.sumOf { it.length() } ?: 0L
                                }
                                downloadedCount = done
                                refreshOfflineCount()
                            } catch (t: Throwable) {
                                downloadError = t.message ?: "تعذر إكمال التنزيل"
                            } finally { downloading = false }
                        }
                    }
                },
                enabled = ayahs.isNotEmpty() && edition != null && !downloading,
                modifier = Modifier.weight(1f)
            ) { Text(if (downloading) "جارٍ التنزيل" else if (offlineCount >= ayahs.size && ayahs.isNotEmpty()) "✓ تم التنزيل" else "تنزيل السورة", fontSize = 11.sp) }
        }
        if (showDownloads) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = card)) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("السور المحمّلة على الهاتف", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    if (offlineEntries.isEmpty()) Text("لا توجد سور محمّلة", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    offlineEntries.forEach { entry ->
                        val savedSurah = surahs.firstOrNull { it.number == entry.surahNumber }
                        val savedEdition = editions.firstOrNull { it.identifier == entry.editionId }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(savedSurah?.name ?: "السورة ${entry.surahNumber}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(savedEdition?.name?.ifBlank { savedEdition.englishName } ?: entry.editionId, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { if (savedSurah != null && savedEdition != null) { edition = savedEdition; surah = savedSurah; pendingOfflinePlay = entry } }) { Text("تشغيل", fontSize = 11.sp) }
                            TextButton(onClick = { deleteEntry = entry }) { Text("حذف", color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
        if (deleteEntry != null) {
            val entry = deleteEntry!!
            val savedName = surahs.firstOrNull { it.number == entry.surahNumber }?.name ?: "السورة"
            AlertDialog(onDismissRequest = { deleteEntry = null }, title = { Text("تأكيد الحذف") }, text = { Text("هل تريد حذف تلاوة سورة $savedName لهذا القارئ من الهاتف؟") },
                confirmButton = { TextButton(onClick = { File(File(File(context.filesDir, "quran_offline"), entry.editionId), entry.surahNumber.toString()).deleteRecursively(); deleteEntry = null; offlineEntries = scanOfflineSurahs(context); refreshOfflineCount() }) { Text("تأكيد الحذف", color = MaterialTheme.colorScheme.error) } },
                dismissButton = { TextButton(onClick = { deleteEntry = null }) { Text("إلغاء") } })
        }
        if (downloading) {
            LinearProgressIndicator(progress = { downloadProgress / 100f }, modifier = Modifier.fillMaxWidth())
            Text("تم تنزيل $downloadProgress% من السورة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (downloadError != null) Text(downloadError!!, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { surahMenu = true }, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                    Text("اختر السورة", maxLines = 1, fontSize = 12.sp)
                }
                DropdownMenu(expanded = surahMenu, onDismissRequest = { surahMenu = false }) {
                    surahs.forEach { item ->
                        DropdownMenuItem(text = { Text(item.name, fontSize = 14.sp) }, onClick = {
                            if (surah?.number != item.number) {
                                sendPlayback(QuranPlaybackService.ACTION_STOP)
                                current = -1
                                playing = false
                                surah = item
                            }
                            surahMenu = false
                        })
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                    Text("اختر القارئ", maxLines = 1, fontSize = 12.sp)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    editions.forEach { e ->
                        DropdownMenuItem(text = { Text(e.name.ifBlank { e.englishName }, fontSize = 13.sp) }, onClick = {
                            edition = e
                            prefs.edit().putString("audio_edition", e.identifier).apply()
                            menu = false
                            refreshOfflineCount()
                        })
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(String.format(java.util.Locale.US, "%02d:%02d", positionMs / 60000, (positionMs / 1000) % 60), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(value = seekValue, onValueChange = { seekValue = it; isSeeking = true }, onValueChangeFinished = {
                if (durationMs > 0L && hasPlaybackQueue) {
                    val intent = Intent(context, QuranPlaybackService::class.java).setAction(QuranPlaybackService.ACTION_SEEK).putExtra("position_ms", (seekValue * durationMs).toLong())
                    ContextCompat.startForegroundService(context, intent)
                }
                isSeeking = false
            }, enabled = durationMs > 0L && hasPlaybackQueue, modifier = Modifier.weight(1f))
            Text(String.format(java.util.Locale.US, "%02d:%02d", durationMs / 60000, (durationMs / 1000) % 60), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                val enabled = !repeatSurah
                val intent = Intent(context, QuranPlaybackService::class.java).setAction(QuranPlaybackService.ACTION_REPEAT).putExtra("enabled", enabled)
                ContextCompat.startForegroundService(context, intent)
                repeatSurah = enabled
            }, enabled = hasPlaybackQueue) { Text(if (repeatSurah) "تكرار السورة: مفعّل" else "تكرار السورة", fontSize = 11.sp, color = if (repeatSurah) gold else MaterialTheme.colorScheme.primary) }
        }
        Spacer(Modifier.height(7.dp))
        Card(
            Modifier.fillMaxWidth().height(164.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = card),
            border = BorderStroke(1.dp, gold.copy(alpha = .75f))
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(if (dark) listOf(Color(0xFF075B49), Color(0xFF02382F))
                    else listOf(Color(0xFFFFFDF7), Color(0xFFEDE4D1)))
                ).padding(13.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(if (playing) "الآية الجاري تشغيلها" else if (current in ayahs.indices) "آخر موضع قراءة" else "موضع التلاوة",
                        color = gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(ayahs.getOrNull(current)?.text ?: "اختر سورة ثم اضغط على آية لبدء التلاوة",
                        color = ivory, fontSize = 22.sp, lineHeight = 34.sp, textAlign = TextAlign.Center, maxLines = 3)
                    if (current in ayahs.indices) Text(
                        (surah?.name ?: "") + " • الآية " + ayahs[current].numberInSurah,
                        color = gold, fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Spacer(Modifier.height(3.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("آيات سورة ${surah?.name ?: ""}", color = MaterialTheme.colorScheme.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("كبّر أو صغّر بإصبعين", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        if (loading) CircularProgressIndicator(color = gold)
        else if (ayahs.isNotEmpty()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize().pointerInput(surah?.number) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) {
                                ayahFontSize = (ayahFontSize * zoom).coerceIn(16f, 42f)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ayahs, key = { it.number }) { a ->
                    val index = ayahs.indexOf(a)
                    Card(
                        Modifier.fillMaxWidth().clickable { startSurah(index) },
                        colors = CardDefaults.cardColors(containerColor = if (index == current) MaterialTheme.colorScheme.primaryContainer else card),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (index == current) gold else gold.copy(alpha = .16f))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                            Text(a.text, color = MaterialTheme.colorScheme.onSurface, fontSize = ayahFontSize.sp,
                                lineHeight = (ayahFontSize * 1.85f).sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                            Text("۞ ${a.numberInSurah}", color = gold, fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.Start))
                        }
                    }
                }
            }
        } else if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
    }
}
