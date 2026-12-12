package com.musoplayer.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** User choices for the look of the app. Saved with DataStore. */
data class UiSettings(
    val dark: Boolean = true,
    val shadowScale: Float = 1f,
    val cornerScale: Float = 1f,
    val compact: Boolean = false,
)

/**
 * Live UI state. Screens read these while they draw, so changing a value redraws them at once.
 * The ViewModel keeps this in sync with the saved settings.
 */
object MusoPalette {
    var isDark by mutableStateOf(true)
    var shadowScale by mutableStateOf(1f)
    var cornerScale by mutableStateOf(1f)
    var compact by mutableStateOf(false)

    fun apply(s: UiSettings) {
        isDark = s.dark
        shadowScale = s.shadowScale
        cornerScale = s.cornerScale
        compact = s.compact
    }
}

/** Black & white neumorphism palette. Dark is the default. Light swaps to the light tones. */
object MusoColors {
    private fun pick(dark: Long, light: Long): Color = Color(if (MusoPalette.isDark) dark else light)

    val Background: Color get() = pick(0xFF181818, 0xFFEAEAEA)
    val BackgroundSecondary: Color get() = pick(0xFF202020, 0xFFF2F2F2)
    val CardBackground: Color get() = pick(0xFF202020, 0xFFEAEAEA)
    val GlassSurface: Color get() = pick(0x66000000, 0x66FFFFFF)
    val TextPrimary: Color get() = pick(0xFFFFFFFF, 0xFF171717)
    val TextSecondary: Color get() = pick(0xFFAAAAAA, 0xFF777777)
    val Border: Color get() = pick(0xFF2A2A2A, 0xFFC8C8C8)
    val Highlight: Color get() = pick(0xFFFFFFFF, 0xFF171717)
    val Glow: Color get() = pick(0x33FFFFFF, 0x33000000)
    val LightShadow: Color get() = pick(0xFF303030, 0xFFFFFFFF)
    val DarkShadow: Color get() = pick(0xFF101010, 0xFFC8C8C8)
}
