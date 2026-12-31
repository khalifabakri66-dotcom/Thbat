package com.thabat.app.quran

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.thabat.app.MainActivity
import com.thabat.app.R

class QuranPlaybackService : Service() {
    private var player: MediaPlayer? = null
    private var queue: ArrayList<String> = arrayListOf()
    private var verseNumbers: IntArray = intArrayOf()
    private var surahName = "القرآن الكريم"
    private var surahNumber = 1
    private var editionName = ""
    private var index = 0
    private var isPlaying = false

    companion object {
        const val ACTION_PLAY = "com.thabat.app.quran.PLAY"
        const val ACTION_PAUSE = "com.thabat.app.quran.PAUSE"
        const val ACTION_RESUME = "com.thabat.app.quran.RESUME"
        const val ACTION_NEXT = "com.thabat.app.quran.NEXT"
        const val ACTION_PREVIOUS = "com.thabat.app.quran.PREVIOUS"
        const val ACTION_STOP = "com.thabat.app.quran.STOP"
        const val PREFS = "thabat_quran_playback"
        const val NOTIFICATION_ID = 4207
        private const val CHANNEL_ID = "quran_playback"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                queue = intent.getStringArrayListExtra("queue") ?: arrayListOf()
                verseNumbers = intent.getIntArrayExtra("verses") ?: intArrayOf()
                surahName = intent.getStringExtra("surah") ?: "القرآن الكريم"
                surahNumber = intent.getIntExtra("surah_number", 1)
                editionName = intent.getStringExtra("edition") ?: ""
                index = intent.getIntExtra("index", 0).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
                if (queue.isNotEmpty()) {
                    startForeground(NOTIFICATION_ID, buildNotification())
                    playCurrent()
                } else stopSelf()
            }
            ACTION_PAUSE -> pausePlayback()
            ACTION_RESUME -> resumePlayback()
            ACTION_NEXT -> { if (index + 1 < queue.size) { index++; playCurrent() } else stopPlayback() }
            ACTION_PREVIOUS -> { if (index > 0) { index--; playCurrent() } else playCurrent() }
            ACTION_STOP -> stopPlayback()
            else -> if (queue.isNotEmpty()) startForeground(NOTIFICATION_ID, buildNotification())
        }
        return START_NOT_STICKY
    }

    private fun playCurrent() {
        if (index !in queue.indices) { stopPlayback(); return }
        releasePlayer()
        saveState()
        player = MediaPlayer().apply {
            setWakeMode(this@QuranPlaybackService, PowerManager.PARTIAL_WAKE_LOCK)
            setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build())
            setOnPreparedListener { mp ->
                mp.start()
                this@QuranPlaybackService.isPlaying = true
                saveState()
                updateNotification()
            }
            setOnCompletionListener {
                if (index + 1 < queue.size) { index++; playCurrent() } else stopPlayback()
            }
            setOnErrorListener { _, _, _ ->
                this@QuranPlaybackService.isPlaying = false
                saveState()
                updateNotification()
                true
            }
            try {
                val source = queue[index]
                if (source.startsWith("https://") || source.startsWith("http://")) setDataSource(source)
                else setDataSource(source)
                prepareAsync()
            } catch (_: Exception) {
                this@QuranPlaybackService.isPlaying = false
                saveState()
                updateNotification()
            }
        }
    }

    private fun pausePlayback() {
        runCatching { if (player?.isPlaying == true) player?.pause() }
        isPlaying = false
        saveState()
        updateNotification()
    }

    private fun resumePlayback() {
        val p = player
        if (p == null) { playCurrent(); return }
        runCatching { p.start(); isPlaying = true }
        saveState()
        updateNotification()
    }

    private fun stopPlayback() {
        isPlaying = false
        saveState(hasQueue = false)
        releasePlayer()
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    private fun saveState(hasQueue: Boolean = true) {
        getSharedPreferences("thabat_quran", MODE_PRIVATE).edit()
            .putInt("last_ayah_index_$surahNumber", index)
            .apply()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putInt("current_index", index)
            .putInt("current_verse", verseNumbers.getOrNull(index) ?: 0)
            .putString("current_surah", surahName)
            .putString("current_edition", editionName)
            .putBoolean("is_playing", isPlaying)
            .putBoolean("has_queue", hasQueue && queue.isNotEmpty())
            .apply()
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
        val verse = verseNumbers.getOrNull(index)?.let { "الآية $it" } ?: "تلاوة القرآن الكريم"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(surahName)
            .setContentText("$verse • $editionName")
            .setSubText("ثبات • القرآن الكريم")
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "السابق", previous)
            .addAction(if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "إيقاف مؤقت" else "استئناف", toggle)
            .addAction(android.R.drawable.ic_media_next, "التالي", next)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stop)
            .build()
    }

    private fun actionPending(action: String, request: Int): PendingIntent {
        val intent = Intent(this, QuranPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(this, request, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun updateNotification() {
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
        releasePlayer()
        super.onDestroy()
    }
}