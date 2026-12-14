package com.musoplayer.app.widget

import android.content.Context

/** What the home screen widget shows. Saved by the playback service, read by the widget. */
data class WidgetState(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    /** Playback position as 0..1000 so the widget progress bar can use it directly. */
    val progress: Int = 0,
    val isFavorite: Boolean = false,
)

object WidgetStateStore {

    private const val PREFS = "muso_widget"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "playing"
    private const val KEY_PROGRESS = "progress"
    private const val KEY_FAVORITE = "favorite"

    fun save(context: Context, state: WidgetState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, state.title)
            .putString(KEY_ARTIST, state.artist)
            .putBoolean(KEY_PLAYING, state.isPlaying)
            .putInt(KEY_PROGRESS, state.progress)
            .putBoolean(KEY_FAVORITE, state.isFavorite)
            .apply()
    }

    fun read(context: Context): WidgetState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WidgetState(
            title = prefs.getString(KEY_TITLE, "").orEmpty(),
            artist = prefs.getString(KEY_ARTIST, "").orEmpty(),
            isPlaying = prefs.getBoolean(KEY_PLAYING, false),
            progress = prefs.getInt(KEY_PROGRESS, 0),
            isFavorite = prefs.getBoolean(KEY_FAVORITE, false),
        )
    }
}
