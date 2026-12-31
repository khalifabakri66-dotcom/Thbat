package com.thabat.app.quran

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import com.thabat.app.MainActivity
import com.thabat.app.R
import java.io.File

class QuranPlaybackService : Service() {
    private var player: ExoPlayer? = null
    private var queue: ArrayList<String> = arrayListOf()
    private var verseNumbers: IntArray = intArrayOf()
    private var surahName = "القرآن الكريم"
    private var surahNumber = 1
    private var editionName = ""
    private var isPlaying = false
    private var repeatSurah = false
    private var playbackSpeed = 1f
    private val handler = Handler(Looper.getMainLooper())
    private val progressTask = object : Runnable {
        override fun run() {
            saveState()
            handler.postDelayed(this, 500)
        }
    }

    companion object {
        const val ACTION_PLAY = "com.thabat.app.quran.PLAY"
        const val ACTION_PAUSE = "com.thabat.app.quran.PAUSE"
        const val ACTION_RESUME = "com.thabat.app.quran.RESUME"
        const val ACTION_NEXT = "com.thabat.app.quran.NEXT"
        const val ACTION_PREVIOUS = "com.thabat.app.quran.PREVIOUS"
        const val ACTION_STOP = "com.thabat.app.quran.STOP"
        const val ACTION_SEEK = "com.thabat.app.quran.SEEK"
        const val ACTION_REPEAT = "com.thabat.app.quran.REPEAT"
        const val ACTION_SPEED = "com.thabat.app.quran.SPEED"
        const val PREFS = "thabat_quran_playback"
        const val NOTIFICATION_ID = 4207
        private const val CHANNEL_ID = "quran_playback"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        handler.post(progressTask)
        player = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    this@QuranPlaybackService.isPlaying = playing
                    saveState()
                    updateNotification()
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    saveState()
                    updateNotification()
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    saveState()
                    updateNotification()
                    if (playbackState == Player.STATE_ENDED && !repeatSurah) stopPlayback()
                }
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                queue = intent.getStringArrayListExtra("queue") ?: arrayListOf()
                verseNumbers = intent.getIntArrayExtra("verses") ?: intArrayOf()
                surahName = intent.getStringExtra("surah") ?: "القرآن الكريم"
                surahNumber = intent.getIntExtra("surah_number", 1)
                editionName = intent.getStringExtra("edition") ?: ""
                val startIndex = intent.getIntExtra("index", 0).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
                if (queue.isNotEmpty()) {
                    val savedPrefs = getSharedPreferences(PREFS, MODE_PRIVATE)
                    repeatSurah = savedPrefs.getBoolean("repeat_surah", false)
                    playbackSpeed = savedPrefs.getFloat("playback_speed", 1f).coerceIn(1f, 1.5f)
                    player?.repeatMode = if (repeatSurah) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
                    player?.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                    startForeground(NOTIFICATION_ID, buildNotification())
                    val items = queue.map { source ->
                        val uri = if (source.startsWith("https://") || source.startsWith("http://")) Uri.parse(source)
                            else Uri.fromFile(File(source))
                        MediaItem.fromUri(uri)
                    }
                    player?.apply {
                        setMediaItems(items, startIndex, 0L)
                        prepare()
                        playWhenReady = true
                    }
                    saveState()
                } else stopSelf()
            }
            ACTION_PAUSE -> player?.pause()
            ACTION_RESUME -> {
                if (player?.mediaItemCount ?: 0 > 0) player?.play()
            }
            ACTION_NEXT -> player?.seekToNextMediaItem()
            ACTION_PREVIOUS -> player?.seekToPreviousMediaItem()
            ACTION_SEEK -> {
                val target = intent.getLongExtra("position_ms", 0L).coerceAtLeast(0L)
                seekAcrossSurah(target)
                saveState()
            }
            ACTION_REPEAT -> {
                repeatSurah = intent.getBooleanExtra("enabled", !repeatSurah)
                player?.repeatMode = if (repeatSurah) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
                saveState()
                updateNotification()
            }
            ACTION_SPEED -> {
                val requested = if (intent.hasExtra("speed")) intent.getFloatExtra("speed", 1f) else when (playbackSpeed) {
                    1f -> 1.25f
                    1.25f -> 1.5f
                    else -> 1f
                }
                playbackSpeed = listOf(1f, 1.25f, 1.5f).minByOrNull { kotlin.math.abs(it - requested) } ?: 1f
                player?.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                saveState()
                updateNotification()
            }
            ACTION_STOP -> stopPlayback()
            else -> if (player?.mediaItemCount ?: 0 > 0) startForeground(NOTIFICATION_ID, buildNotification())
        }
        return START_NOT_STICKY
    }

    private fun totalDurationMs(): Long {
        val p = player ?: return 0L
        val timeline = p.currentTimeline
        val window = androidx.media3.common.Timeline.Window()
        var total = 0L
        for (i in 0 until timeline.windowCount) {
            val duration = timeline.getWindow(i, window).durationMs
            if (duration == androidx.media3.common.C.TIME_UNSET || duration <= 0L) return 0L
            total += duration
        }
        return total
    }

    private fun globalPositionMs(): Long {
        val p = player ?: return 0L
        val timeline = p.currentTimeline
        val window = androidx.media3.common.Timeline.Window()
        var position = 0L
        for (i in 0 until p.currentMediaItemIndex.coerceAtLeast(0)) {
            val duration = timeline.getWindow(i, window).durationMs
            if (duration == androidx.media3.common.C.TIME_UNSET || duration <= 0L) return 0L
            position += duration
        }
        return position + p.currentPosition.coerceAtLeast(0L)
    }

    private fun seekAcrossSurah(targetMs: Long) {
        val p = player ?: return
        val timeline = p.currentTimeline
        if (timeline.isEmpty) return
        val window = androidx.media3.common.Timeline.Window()
        var remaining = targetMs.coerceAtLeast(0L)
        for (i in 0 until timeline.windowCount) {
            val duration = timeline.getWindow(i, window).durationMs
            if (duration == androidx.media3.common.C.TIME_UNSET || duration <= 0L) return
            if (remaining < duration || i == timeline.windowCount - 1) {
                p.seekTo(i, remaining.coerceIn(0L, (duration - 1L).coerceAtLeast(0L)))
                return
            }
            remaining -= duration
        }
    }

    private fun saveState() {
        val p = player
        val index = p?.currentMediaItemIndex ?: 0
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        prefs.edit()
            .putInt("current_index", index)
            .putInt("current_verse", verseNumbers.getOrNull(index) ?: 0)
            .putString("current_surah", surahName)
            .putString("current_edition", editionName)
            .putBoolean("is_playing", p?.isPlaying == true)
            .putBoolean("has_queue", (p?.mediaItemCount ?: 0) > 0)
            .putBoolean("repeat_surah", repeatSurah)
            .putFloat("playback_speed", playbackSpeed)
            .putLong("position_ms", globalPositionMs())
            .putLong("duration_ms", p?.duration?.takeIf { it > 0L } ?: 0L)
            .putLong("total_duration_ms", totalDurationMs())
            .apply()
        getSharedPreferences("thabat_quran", MODE_PRIVATE).edit()
            .putInt("last_ayah_index_$surahNumber", index).apply()
    }

    private fun stopPlayback() {
        isPlaying = false
        player?.stop()
        player?.clearMediaItems()
        saveState()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("has_queue", false).apply()
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 4208, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val previous = actionPending(ACTION_PREVIOUS, 1)
        val toggle = actionPending(if (isPlaying) ACTION_PAUSE else ACTION_RESUME, 2)
        val next = actionPending(ACTION_NEXT, 3)
        val stop = actionPending(ACTION_STOP, 4)
        val speed = actionPending(ACTION_SPEED, 5)
        val verse = verseNumbers.getOrNull(player?.currentMediaItemIndex ?: 0)?.let { "الآية $it" } ?: "تلاوة القرآن الكريم"
        val duration = totalDurationMs()
        val progress = if (duration > 0L) ((globalPositionMs() * 100L) / duration).toInt().coerceIn(0, 100) else 0
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(surahName)
            .setContentText("$verse • $editionName • السرعة ${speedLabel()}×")
            .setSubText("ثبات • القرآن الكريم")
            .setProgress(100, progress, duration <= 0L)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "السابق", previous)
            .addAction(if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "إيقاف مؤقت" else "استئناف", toggle)
            .addAction(android.R.drawable.ic_media_next, "التالي", next)
            .addAction(android.R.drawable.ic_media_ff, "السرعة ${speedLabel()}×", speed)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stop)
            .build()
    }

    private fun speedLabel(): String = when (playbackSpeed) {
        1.25f -> "1.25"
        1.5f -> "1.5"
        else -> "1"
    }

    private fun actionPending(action: String, request: Int): PendingIntent {
        val intent = Intent(this, QuranPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(this, request, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun updateNotification() {
        if (player?.mediaItemCount ?: 0 > 0)
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "تلاوة القرآن", NotificationManager.IMPORTANCE_LOW).apply {
                description = "التحكم في تلاوة القرآن أثناء التشغيل"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressTask)
        player?.release()
        player = null
        super.onDestroy()
    }
}
