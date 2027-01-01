package com.thabat.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class AdhanPlaybackService : Service() {
    companion object {
        const val ACTION_PLAY = "com.thabat.app.action.PLAY_ADHAN"
        const val ACTION_STOP = "com.thabat.app.action.STOP_ADHAN"
        private const val CHANNEL = "thabat_full_adhan"
        private const val ID = 5203
        @Volatile var isPlaying: Boolean = false
            private set
    }
    private var player: MediaPlayer? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL) == null) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL, "تشغيل الأذان", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "تشغيل صوت الأذان كاملاً"
                    setSound(null, null)
                })
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopPlayback(); return START_NOT_STICKY }
            ACTION_PLAY, null -> startPlayback(intent?.getStringExtra("prayer_name") ?: "الصلاة")
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startPlayback(prayer: String) {
        if (player?.isPlaying == true) return
        val open = Intent(this, MainActivity::class.java).putExtra("open_adhan", true)
        val content = PendingIntent.getActivity(this, 5203, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 5204, Intent(this, AdhanPlaybackService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("أذان صلاة $prayer")
            .setContentText("الأذان قيد التشغيل")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(content)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stop)
            .build()
        startForeground(ID, notification)
        try {
            player = MediaPlayer.create(this, R.raw.adhan_haram_makki)?.apply {
                setWakeMode(this@AdhanPlaybackService, PowerManager.PARTIAL_WAKE_LOCK)
                setOnCompletionListener { stopPlayback() }
                setOnErrorListener { _, _, _ -> stopPlayback(); true }
                start()
            }
            isPlaying = player?.isPlaying == true
            if (!isPlaying) stopPlayback()
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    private fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        isPlaying = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        NotificationManagerCompat.from(this).cancel(ID)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { runCatching { player?.release() }; player = null; isPlaying = false; super.onDestroy() }
}
