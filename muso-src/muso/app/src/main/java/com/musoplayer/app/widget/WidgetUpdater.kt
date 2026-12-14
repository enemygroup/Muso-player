package com.musoplayer.app.widget

import android.content.Context
import androidx.media3.common.Player
import com.musoplayer.app.MusoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the widget in sync with playback. Events come from the playback service,
 * progress ticks come every second while music plays, and favorite taps come from the widget.
 */
object WidgetUpdater {

    const val ACTION_FAVORITE = "com.musoplayer.app.action.FAVORITE"

    private var lastArtwork: String? = null

    /** Song, play state or track changed. */
    fun onPlayerChanged(context: Context, player: Player, scope: CoroutineScope) {
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        val songId = item?.mediaId?.toLongOrNull()
        val artwork = meta?.artworkUri?.toString()
        val base = WidgetState(
            title = meta?.title?.toString().orEmpty(),
            artist = meta?.artist?.toString().orEmpty(),
            isPlaying = player.isPlaying,
            progress = progressOf(player),
        )
        scope.launch {
            val isFavorite = songId?.let { id ->
                container(context).userData.observeFavoriteIds().first().contains(id)
            } ?: false
            WidgetStateStore.save(context, base.copy(isFavorite = isFavorite))
            if (artwork != lastArtwork) {
                lastArtwork = artwork
                WidgetArtwork.render(context, artwork)
            }
            MusoWidgetProvider.updateAll(context)
        }
    }

    /** Runs every second while playing, to move the progress bar. */
    fun onProgressTick(context: Context, player: Player) {
        val current = WidgetStateStore.read(context)
        WidgetStateStore.save(
            context,
            current.copy(isPlaying = player.isPlaying, progress = progressOf(player)),
        )
        MusoWidgetProvider.updateAll(context)
    }

    /** Heart button on the widget. */
    fun toggleFavorite(context: Context, songId: Long, scope: CoroutineScope) {
        val repo = container(context).userData
        scope.launch {
            val nowFavorite = !repo.observeFavoriteIds().first().contains(songId)
            repo.setFavorite(songId, nowFavorite)
            WidgetStateStore.save(context, WidgetStateStore.read(context).copy(isFavorite = nowFavorite))
            MusoWidgetProvider.updateAll(context)
        }
    }

    /** Playback service stopped: show the widget as paused, keeping the last song. */
    fun onStopped(context: Context) {
        WidgetStateStore.save(context, WidgetStateStore.read(context).copy(isPlaying = false))
        MusoWidgetProvider.updateAll(context)
    }

    private fun progressOf(player: Player): Int {
        val duration = player.duration
        if (duration <= 0L) return 0
        return (player.currentPosition * 1000L / duration).coerceIn(0L, 1000L).toInt()
    }

    private fun container(context: Context) = (context.applicationContext as MusoApplication).container
}
