package com.musoplayer.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.musoplayer.app.model.Song
import com.musoplayer.app.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Snapshot of playback for the UI. Built from the MediaController, so it always matches the service. */
data class PlaybackUiState(
    val isConnected: Boolean = false,
    val songId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val currentIndex: Int = -1,
    val queue: List<MediaItem> = emptyList(),
)

/**
 * Client side of playback. UI calls these methods; every command goes through the
 * MediaController to PlaybackService. The UI never owns the ExoPlayer itself.
 */
class PlaybackController private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controller: MediaController? = null
    private var connecting = false
    private var tickerStarted = false
    private var sleepTimerJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player)
        }
    }

    /** Connects to PlaybackService. Safe to call many times. */
    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                connecting = false
                try {
                    val c = future.get()
                    controller = c
                    c.addListener(listener)
                    publish(c)
                    startPositionTicker()
                    flushExternal()
                } catch (e: Exception) {
                    _state.value = PlaybackUiState(isConnected = false)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun playQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        artworkOverrides: Map<Long, String> = emptyMap(),
    ) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        c.shuffleModeEnabled = shuffle
        c.setMediaItems(
            songs.map { it.toMediaItem(artworkOverrides[it.id]) },
            startIndex.coerceIn(0, songs.lastIndex),
            0L,
        )
        c.prepare()
        c.play()
    }

    /**
     * Loads the last queue paused at the saved position, so the mini player shows the last song
     * after the app restarts. It does not start playback on its own.
     */
    fun restoreLastSession(
        songs: List<Song>,
        lastSongId: Long?,
        positionMs: Long,
        artworkOverrides: Map<Long, String> = emptyMap(),
    ) {
        val c = controller ?: return
        if (songs.isEmpty() || c.mediaItemCount > 0) return
        val found = songs.indexOfFirst { it.id == lastSongId }
        val index = if (found >= 0) found else 0
        val startPosition = if (found >= 0) positionMs else 0L
        c.setMediaItems(
            songs.map { it.toMediaItem(artworkOverrides[it.id]) },
            index,
            startPosition,
        )
        c.prepare()
    }

    /** Stops playback after the selected number of minutes. A new timer replaces the old one. */
    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) return
        sleepTimerJob = scope.launch {
            delay(minutes * 60_000L)
            controller?.pause()
            sleepTimerJob = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
    }

    private var pendingExternal: android.net.Uri? = null

    /** Plays an audio file that another app opened with MUSO PLAYER. Waits for the service if needed. */
    fun playExternal(uri: android.net.Uri) {
        pendingExternal = uri
        flushExternal()
    }

    private fun flushExternal() {
        val c = controller ?: return
        val uri = pendingExternal ?: return
        pendingExternal = null
        val title = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio file"
        val item = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder().setTitle(title).build()
            )
            .build()
        c.setMediaItem(item)
        c.prepare()
        c.play()
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    /** Goes to the start of the song if it has played for a few seconds, otherwise to the previous song. */
    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    /** Cycles Off, All, One. */
    fun cycleRepeatMode() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playAt(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekTo(index, 0L)
        c.play()
    }

    fun removeAt(index: Int) {
        controller?.removeMediaItem(index)
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        controller?.moveMediaItem(fromIndex, toIndex)
    }

    fun addToQueue(song: Song, artworkOverride: String? = null) {
        controller?.addMediaItem(song.toMediaItem(artworkOverride))
    }

    /** Puts the song right after the current one. If nothing is loaded, it starts playing. */
    fun playNext(song: Song, artworkOverride: String? = null) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            c.setMediaItem(song.toMediaItem(artworkOverride))
            c.prepare()
            c.play()
            return
        }
        val index = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
        c.addMediaItem(index, song.toMediaItem(artworkOverride))
    }

    fun clearQueue() {
        controller?.clearMediaItems()
    }

    /** Updates title/artist/album on every queued copy of a song without restarting playback. */
    fun updateMetadata(songId: Long, title: String, artist: String, album: String) {
        val c = controller ?: return
        val wasPlaying = c.isPlaying
        val currentIndex = c.currentMediaItemIndex
        val position = c.currentPosition
        for (index in 0 until c.mediaItemCount) {
            val item = c.getMediaItemAt(index)
            if (item.mediaId != songId.toString()) continue
            val updated = item.buildUpon().setMediaMetadata(
                item.mediaMetadata.buildUpon()
                    .setTitle(title).setArtist(artist).setAlbumTitle(album).build()
            ).build()
            c.replaceMediaItem(index, updated)
        }
        if (currentIndex in 0 until c.mediaItemCount) {
            c.seekTo(currentIndex, position)
            if (wasPlaying) c.play()
        }
    }

    /**
     * Swaps the artwork of every queue entry for this song, so the mini player, Now Playing,
     * notification and lock screen all show the new artwork without restarting the queue.
     * The current position and play state are kept.
     */
    fun updateArtwork(songId: Long, artworkUri: String) {
        val c = controller ?: return
        val uri = Uri.parse(artworkUri)
        val wasPlaying = c.isPlaying
        val currentIndex = c.currentMediaItemIndex
        val position = c.currentPosition
        for (index in 0 until c.mediaItemCount) {
            val item = c.getMediaItemAt(index)
            if (item.mediaId != songId.toString()) continue
            val updated = item.buildUpon()
                .setMediaMetadata(item.mediaMetadata.buildUpon().setArtworkUri(uri).build())
                .build()
            c.replaceMediaItem(index, updated)
        }
        if (currentIndex in 0 until c.mediaItemCount && c.getMediaItemAt(currentIndex).mediaId == songId.toString()) {
            c.seekTo(currentIndex, position)
            if (wasPlaying) c.play()
        }
    }

    private fun publish(p: Player) {
        val item = p.currentMediaItem
        val meta = item?.mediaMetadata
        _state.value = PlaybackUiState(
            isConnected = true,
            songId = item?.mediaId?.toLongOrNull(),
            title = meta?.title?.toString().orEmpty(),
            artist = meta?.artist?.toString().orEmpty(),
            artworkUri = meta?.artworkUri?.toString(),
            isPlaying = p.isPlaying,
            positionMs = p.currentPosition,
            durationMs = p.duration.coerceAtLeast(0L),
            shuffleEnabled = p.shuffleModeEnabled,
            repeatMode = p.repeatMode,
            currentIndex = if (item == null) -1 else p.currentMediaItemIndex,
            queue = List(p.mediaItemCount) { p.getMediaItemAt(it) },
        )
    }

    /** The player position does not emit events while playing, so refresh it twice a second. */
    private fun startPositionTicker() {
        if (tickerStarted) return
        tickerStarted = true
        scope.launch {
            while (isActive) {
                delay(500)
                controller?.let { if (it.isPlaying) publish(it) }
            }
        }
    }

    companion object {
        @Volatile
        private var instance: PlaybackController? = null

        fun get(context: Context): PlaybackController =
            instance ?: synchronized(this) {
                instance ?: PlaybackController(context.applicationContext).also { instance = it }
            }
    }
}
