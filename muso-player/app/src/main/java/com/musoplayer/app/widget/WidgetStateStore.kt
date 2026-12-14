package com.musoplayer.app.widget

import android.content.Context

/** What every widget shows. Written by the playback service, read by the widgets. */
data class WidgetState(
    val hasMedia: Boolean = false,
    val songId: Long = -1L,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isFavorite: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: Int = 0,
)

object WidgetStateStore {

    private const val PREFS = "muso_widget"

    fun save(context: Context, s: WidgetState) {
        prefs(context).edit()
            .putBoolean("has_media", s.hasMedia)
            .putLong("song_id", s.songId)
            .putString("title", s.title)
            .putString("artist", s.artist)
            .putString("album", s.album)
            .putBoolean("playing", s.isPlaying)
            .putLong("position", s.positionMs)
            .putLong("duration", s.durationMs)
            .putBoolean("favorite", s.isFavorite)
            .putBoolean("shuffle", s.shuffle)
            .putInt("repeat", s.repeatMode)
            .apply()
    }

    fun read(context: Context): WidgetState {
        val p = prefs(context)
        return WidgetState(
            hasMedia = p.getBoolean("has_media", false),
            songId = p.getLong("song_id", -1L),
            title = p.getString("title", "").orEmpty(),
            artist = p.getString("artist", "").orEmpty(),
            album = p.getString("album", "").orEmpty(),
            isPlaying = p.getBoolean("playing", false),
            positionMs = p.getLong("position", 0L),
            durationMs = p.getLong("duration", 0L),
            isFavorite = p.getBoolean("favorite", false),
            shuffle = p.getBoolean("shuffle", false),
            repeatMode = p.getInt("repeat", 0),
        )
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
