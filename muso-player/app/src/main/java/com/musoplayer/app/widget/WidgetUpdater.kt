package com.musoplayer.app.widget

import android.content.Context
import androidx.media3.common.Player
import com.musoplayer.app.MusoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps all widgets in sync with the real playback service.
 * Called on player events, once a second while music plays, and when favorites change in the app.
 */
object WidgetUpdater {

    const val ACTION_FAVORITE = "com.musoplayer.app.action.FAVORITE"
    const val ACTION_SHUFFLE = "com.musoplayer.app.action.SHUFFLE"
    const val ACTION_REPEAT = "com.musoplayer.app.action.REPEAT"

    private var lastArtwork: String? = null

    /** Song, play state, queue, shuffle or repeat changed. */
    fun onPlayerChanged(context: Context, player: Player, scope: CoroutineScope) {
        val base = snapshot(player)
        val artwork = player.currentMediaItem?.mediaMetadata?.artworkUri?.toString()
        scope.launch {
            val isFavorite = base.hasMedia &&
                container(context).userData.observeFavoriteIds().first().contains(base.songId)
            WidgetStateStore.save(context, base.copy(isFavorite = isFavorite))
            if (artwork != lastArtwork) {
                lastArtwork = artwork
                WidgetArtwork.render(context, artwork)
            }
            WidgetRenderer.updateAll(context)
        }
    }

    /** Runs once a second while playing, to move the progress bar and time. */
    fun onProgressTick(context: Context, player: Player) {
        val current = WidgetStateStore.read(context)
        WidgetStateStore.save(
            context,
            current.copy(
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
            ),
        )
        WidgetRenderer.updateAll(context)
    }

    /** Heart button on a widget. */
    fun toggleFavorite(context: Context, songId: Long, scope: CoroutineScope) {
        val repo = container(context).userData
        scope.launch {
            val nowFavorite = !repo.observeFavoriteIds().first().contains(songId)
            repo.setFavorite(songId, nowFavorite)
            WidgetStateStore.save(context, WidgetStateStore.read(context).copy(isFavorite = nowFavorite))
            WidgetRenderer.updateAll(context)
        }
    }

    /** Favorite was changed inside the app, so refresh the heart on the widgets. */
    fun onFavoriteChanged(context: Context, scope: CoroutineScope) {
        val state = WidgetStateStore.read(context)
        if (!state.hasMedia) return
        val repo = container(context).userData
        scope.launch {
            val isFavorite = repo.observeFavoriteIds().first().contains(state.songId)
            WidgetStateStore.save(context, state.copy(isFavorite = isFavorite))
            WidgetRenderer.updateAll(context)
        }
    }

    /** Playback service stopped: widgets show paused and keep the last song. */
    fun onStopped(context: Context) {
        WidgetStateStore.save(context, WidgetStateStore.read(context).copy(isPlaying = false))
        WidgetRenderer.updateAll(context)
    }

    private fun snapshot(player: Player): WidgetState {
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        return WidgetState(
            hasMedia = item != null,
            songId = item?.mediaId?.toLongOrNull() ?: -1L,
            title = meta?.title?.toString().orEmpty(),
            artist = meta?.artist?.toString().orEmpty(),
            album = meta?.albumTitle?.toString().orEmpty(),
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.coerceAtLeast(0L),
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
        )
    }

    private fun container(context: Context) = (context.applicationContext as MusoApplication).container
}
