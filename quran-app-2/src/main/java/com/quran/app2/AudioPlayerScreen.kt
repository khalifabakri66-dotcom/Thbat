package com.quran.app2

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import android.content.ComponentName
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun AudioPlayerScreen(
    surahNumber: Int,
    reciterId: String,
    onChooseSurah: () -> Unit,
    onChooseReciter: () -> Unit,
    onMoveSurah: (Int) -> Unit
) {
    val context = LocalContext.current
    var reciter by remember(reciterId) { mutableStateOf<QuranAudioRepository.Reciter?>(null) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var seekPosition by remember { mutableFloatStateOf(0f) }
    var downloading by remember { mutableStateOf(false) }
    var repeatEnabled by remember { mutableStateOf(false) }

    val surahName = quranSurahNames.getOrNull(surahNumber - 1) ?: "الفاتحة"

    DisposableEffect(Unit) {
        val serviceIntent = android.content.Intent(context, QuranPlaybackService::class.java)
        context.startService(serviceIntent)
        val token = SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching { controller = future.get() }
        }, MoreExecutors.directExecutor())
        onDispose {
            controller?.release()
            controller = null
            future.cancel(false)
        }
    }

    LaunchedEffect(surahNumber, reciterId, controller) {
        val activeController = controller ?: return@LaunchedEffect
        loading = true
        error = null
        try {
            val selectedReciter = withContext(Dispatchers.IO) {
                QuranAudioRepository.getReciters().firstOrNull { it.id == reciterId }
                    ?: error("لم يعد هذا القارئ متاحاً في المصدر.")
            }
            reciter = selectedReciter
            val audio = withContext(Dispatchers.IO) {
                QuranAudioRepository.getSurahAudio(surahNumber, selectedReciter)
            }
            activeController.setMediaItem(
                MediaItem.Builder().setUri(audio.url)
                    .setMediaId("${surahNumber}:${selectedReciter.id}")
                    .setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder()
                            .setTitle("سورة $surahName")
                            .setArtist(selectedReciter.name)
                            .setAlbumTitle("ثبات - القرآن الكريم")
                            .build()
                    ).build()
            )
            activeController.repeatMode = Player.REPEAT_MODE_OFF
            activeController.prepare()
            activeController.play()
            isPlaying = true
        } catch (exception: Exception) {
            error = exception.message ?: "تعذّر تحميل التلاوة."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(controller) {
        while (true) {
            controller?.let { player ->
                isPlaying = player.isPlaying
                duration = player.duration.takeIf { it > 0 } ?: 0L
                position = player.currentPosition.coerceAtLeast(0L)
                if (!seekPosition.isNaN() && duration > 0 && !sliderIsBeingDragged(seekPosition, position, duration)) {
                    seekPosition = position.toFloat()
                }
                repeatEnabled = player.repeatMode == Player.REPEAT_MODE_ONE
            }
            delay(500)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Book, null, Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(14.dp))
                    Text("سورة $surahName", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(reciter?.name ?: "جارٍ تحميل اسم القارئ",
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Spacer(Modifier.height(28.dp))
            when {
                loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("جارٍ تحميل التلاوة...")
                }
                error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center)
            }
            Slider(
                value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                onValueChange = { seekPosition = it },
                onValueChangeFinished = { controller?.seekTo(seekPosition.toLong()) },
                valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
                enabled = duration > 0 && !loading
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(position), style = MaterialTheme.typography.labelSmall)
                Text(formatTime(duration), style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { repeatEnabled = !repeatEnabled; controller?.repeatMode =
                    if (repeatEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF }) {
                    Icon(Icons.Filled.Replay, "تكرار السورة",
                        tint = if (repeatEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onMoveSurah((surahNumber - 1).coerceAtLeast(1)) },
                    enabled = surahNumber > 1) {
                    Icon(Icons.Filled.SkipPrevious, "السورة السابقة", Modifier.size(34.dp))
                }
                FilledIconButton(
                    onClick = {
                        controller?.let { if (it.isPlaying) it.pause() else it.play() }
                    },
                    modifier = Modifier.size(68.dp),
                    enabled = controller != null && !loading && error == null
                ) {
                    Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        if (isPlaying) "إيقاف مؤقت" else "تشغيل", Modifier.size(36.dp))
                }
                IconButton(onClick = { onMoveSurah((surahNumber + 1).coerceAtMost(114)) },
                    enabled = surahNumber < 114) {
                    Icon(Icons.Filled.SkipNext, "السورة التالية", Modifier.size(34.dp))
                }
                IconButton(onClick = {
                    controller?.seekTo(0)
                    controller?.play()
                }) { Icon(Icons.Filled.Replay, "إعادة من البداية") }
            }
            Spacer(Modifier.height(22.dp))
            OutlinedButton(onClick = onChooseSurah, modifier = Modifier.fillMaxWidth()) {
                Text("اختيار السورة")
            }
            OutlinedButton(onClick = onChooseReciter, modifier = Modifier.fillMaxWidth()) {
                Text("اختيار القارئ")
            }
            Button(
                onClick = {
                    val current = reciter
                    val player = controller
                    if (current != null && player != null && !downloading) {
                        downloading = true
                        val uri = player.currentMediaItem?.localConfiguration?.uri
                        if (uri != null) {
                            enqueueSurahDownload(context, uri, surahName, current.name)
                        }
                        downloading = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = reciter != null && controller?.currentMediaItem != null && !downloading
            ) {
                Icon(Icons.Filled.Download, null)
                Spacer(Modifier.width(8.dp))
                Text(if (downloading) "جارٍ بدء التنزيل..." else "تنزيل السورة")
            }
        }
    }
}

private fun enqueueSurahDownload(
    context: Context,
    uri: Uri,
    surahName: String,
    reciterName: String
) {
    val request = DownloadManager.Request(uri)
        .setTitle("سورة $surahName")
        .setDescription("القارئ: $reciterName")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(false)
        .setDestinationInExternalFilesDir(
            context, android.os.Environment.DIRECTORY_MUSIC,
            "Thbat_${surahName}_${reciterName.hashCode()}.mp3"
        )
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    manager.enqueue(request)
}

private fun formatTime(milliseconds: Long): String {
    if (milliseconds <= 0) return "00:00"
    val totalSeconds = milliseconds / 1000
    return String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

private fun sliderIsBeingDragged(slider: Float, position: Long, duration: Long): Boolean =
    kotlin.math.abs(slider - position.toFloat()) > 1_500f && duration > 0
