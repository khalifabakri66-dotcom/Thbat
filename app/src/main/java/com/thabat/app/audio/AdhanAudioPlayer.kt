package com.thabat.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.thabat.app.R

/**
 * Local, offline player for Thabat's bundled default adhan recording.
 * Call stop() when the user presses the stop/close control.
 */
object AdhanAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    @Synchronized
    fun play(context: Context) {
        stop()
        val appContext = context.applicationContext
        val player = MediaPlayer.create(appContext, R.raw.adhan_haram_makki) ?: return
        mediaPlayer = player
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        player.setOnCompletionListener { completed ->
            synchronized(this) {
                if (mediaPlayer === completed) mediaPlayer = null
            }
            completed.release()
        }
        player.setOnErrorListener { failed, _, _ ->
            synchronized(this) {
                if (mediaPlayer === failed) mediaPlayer = null
            }
            failed.release()
            true
        }
        player.start()
    }

    @Synchronized
    fun stop() {
        val current = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (current.isPlaying) current.stop()
        }
        current.release()
    }
}
