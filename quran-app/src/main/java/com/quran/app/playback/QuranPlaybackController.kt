package com.quran.app.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-side connection to the single playback engine hosted by QuranPlaybackService.
 *
 * Only pass MediaItems whose audio source and riwaya/reciter compatibility have
 * already been verified by the content layer.
 */
class QuranPlaybackController(context: Context) : Player.Listener, AutoCloseable {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private val controllerFuture: ListenableFuture<MediaController>
    @Volatile
    private var controller: MediaController? = null
    @Volatile
    private var pendingMediaItem: MediaItem? = null

    init {
        val token = SessionToken(
            appContext,
            ComponentName(appContext, QuranPlaybackService::class.java)
        )
        controllerFuture = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture.addListener(
            {
                try {
                    val connected = controllerFuture.get()
                    controller = connected
                    connected.addListener(this)
                    publish(connected)
                    pendingMediaItem?.let { item ->
                        pendingMediaItem = null
                        startVerifiedItem(connected, item)
                    }
                } catch (_: Exception) {
                    _state.value = PlaybackSnapshot(connectionFailed = true)
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    /** Starts a verified recording in the shared MediaSession. */
    fun playVerifiedMediaItem(item: MediaItem) {
        val current = controller
        if (current == null) {
            pendingMediaItem = item
            return
        }
        startVerifiedItem(current, item)
    }

    private fun startVerifiedItem(current: MediaController, item: MediaItem) {
        current.setMediaItem(item)
        current.prepare()
        current.play()
    }

    fun togglePlayPause() {
        val current = controller ?: return
        if (current.isPlaying) {
            current.pause()
        } else if (current.mediaItemCount > 0) {
            if (current.playbackState == Player.STATE_ENDED) {
                current.seekToDefaultPosition()
            }
            current.play()
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun closePlayback() {
        pendingMediaItem = null
        controller?.run {
            pause()
            clearMediaItems()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    override fun onEvents(player: Player, events: Player.Events) {
        publish(player)
    }

    private fun publish(player: Player) {
        val metadata = player.mediaMetadata
        val duration = player.duration.takeIf { it >= 0L } ?: 0L
        _state.value = PlaybackSnapshot(
            connected = true,
            hasMediaItem = player.mediaItemCount > 0,
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            title = metadata.title?.toString().orEmpty(),
            subtitle = metadata.artist?.toString().orEmpty(),
            currentPositionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            playbackState = player.playbackState
        )
    }

    override fun close() {
        pendingMediaItem = null
        controller?.removeListener(this)
        controller = null
        MediaController.releaseFuture(controllerFuture)
    }
}

data class PlaybackSnapshot(
    val connected: Boolean = false,
    val connectionFailed: Boolean = false,
    val hasMediaItem: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackState: Int = Player.STATE_IDLE
)
