package com.quran.app.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.quran.app.domain.model.VerifiedAudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-side connection to the single playback engine hosted by QuranPlaybackService.
 *
 * Only pass MediaItems whose audio source and riwaya/reciter compatibility have
 * already been verified by the content layer.
 */
@UnstableApi
class QuranPlaybackController(context: Context) : Player.Listener, AutoCloseable {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private val controllerFuture: ListenableFuture<MediaController>
    @Volatile
    private var controller: MediaController? = null
    @Volatile
    private var pendingPlaylist: List<MediaItem>? = null
    @Volatile
    private var lastPlaybackError: String? = null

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
                    pendingPlaylist?.let { items ->
                        pendingPlaylist = null
                        connected.setMediaItems(items)
                        connected.prepare()
                        connected.play()
                    }
                } catch (_: Exception) {
                    _state.value = PlaybackSnapshot(connectionFailed = true)
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    /**
     * Plays a complete, ordered ayah playlist. The caller must provide tracks
     * carrying riwaya and licence evidence; unverified CDN candidates are not accepted.
     */
    fun playVerifiedSurah(
        tracks: List<VerifiedAudioTrack>,
        surahName: String,
        riwayaName: String
    ) {
        require(tracks.isNotEmpty())
        val first = tracks.first()
        require(tracks.all { it.surahNumber == first.surahNumber })
        val orderedVerses = tracks.map { it.verseNumber }
        require(orderedVerses.first() == 1 && orderedVerses.zipWithNext().all { (a, b) -> b >= a })
        require(orderedVerses.distinct().sorted() == (1..orderedVerses.distinct().size).toList())
        require(tracks.all {
            it.reciterId == first.reciterId &&
                it.riwayaId == first.riwayaId &&
                it.sourceId == first.sourceId
        })
        lastPlaybackError = null
        val items = tracks.map { track ->
            val extras = Bundle().apply {
                putInt("quran.surah_number", track.surahNumber)
                putInt("quran.verse_number", track.verseNumber)
                putInt("quran.global_ayah_number", track.globalAyahNumber)
                putString("quran.reciter_id", track.reciterId)
                putString("quran.riwaya_id", track.riwayaId)
                putString("quran.source_id", track.sourceId)
            }
            MediaItem.Builder()
                .setMediaId("quran:${track.surahNumber}:${track.verseNumber}")
                .setUri(track.audioUrl)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(track.clipStartMs)
                        .apply { track.clipEndMs?.let { endPosition -> setEndPositionMs(endPosition) } }
                        .build()
                )
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("$surahName · الآية ${track.verseNumber}")
                        .setArtist(track.reciterName)
                        .setAlbumTitle(riwayaName)
                        .setExtras(extras)
                        .build()
                )
                .build()
        }
        val current = controller
        if (current == null) {
            // Controller connection is asynchronous. Keep only a validated playlist.
            pendingPlaylist = items
            return
        }
        current.setMediaItems(items)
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
        pendingPlaylist = null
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

    override fun onPlayerError(error: PlaybackException) {
        lastPlaybackError = error.message ?: "تعذر تشغيل المقطع الصوتي"
        publish(controller ?: return)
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
            playbackState = player.playbackState,
            currentSurahNumber = player.currentMediaItem?.mediaMetadata?.extras?.getInt("quran.surah_number") ?: 0,
            currentVerseNumber = player.currentMediaItem?.mediaMetadata?.extras?.getInt("quran.verse_number") ?: 0,
            currentGlobalAyahNumber = player.currentMediaItem?.mediaMetadata?.extras?.getInt("quran.global_ayah_number") ?: 0,
            errorMessage = lastPlaybackError.orEmpty()
        )
    }

    override fun close() {
        pendingPlaylist = null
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
    val playbackState: Int = Player.STATE_IDLE,
    val currentSurahNumber: Int = 0,
    val currentVerseNumber: Int = 0,
    val currentGlobalAyahNumber: Int = 0,
    val errorMessage: String = ""
)
