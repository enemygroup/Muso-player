package com.musoplayer.app.widget

import android.content.Context

/** Look and visibility of every MUSO widget. Saved on the phone and applied to all widgets. */
data class WidgetSettings(
    val pureBlack: Boolean = true,
    val border: Boolean = true,
    val largeCorners: Boolean = true,
    val opacity: Float = 0.92f,
    val showArt: Boolean = true,
    val showTitle: Boolean = true,
    val showArtist: Boolean = true,
    val showProgress: Boolean = true,
    val showButtons: Boolean = true,
)

object WidgetSettingsStore {

    private const val PREFS = "muso_widget_settings"

    fun read(context: Context): WidgetSettings {
        val p = prefs(context)
        val d = WidgetSettings()
        return WidgetSettings(
            pureBlack = p.getBoolean("pure_black", d.pureBlack),
            border = p.getBoolean("border", d.border),
            largeCorners = p.getBoolean("large_corners", d.largeCorners),
            opacity = p.getFloat("opacity", d.opacity),
            showArt = p.getBoolean("show_art", d.showArt),
            showTitle = p.getBoolean("show_title", d.showTitle),
            showArtist = p.getBoolean("show_artist", d.showArtist),
            showProgress = p.getBoolean("show_progress", d.showProgress),
            showButtons = p.getBoolean("show_buttons", d.showButtons),
        )
    }

    fun save(context: Context, s: WidgetSettings) {
        prefs(context).edit()
            .putBoolean("pure_black", s.pureBlack)
            .putBoolean("border", s.border)
            .putBoolean("large_corners", s.largeCorners)
            .putFloat("opacity", s.opacity)
            .putBoolean("show_art", s.showArt)
            .putBoolean("show_title", s.showTitle)
            .putBoolean("show_artist", s.showArtist)
            .putBoolean("show_progress", s.showProgress)
            .putBoolean("show_buttons", s.showButtons)
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
