package com.musoplayer.app.animation

import androidx.compose.ui.graphics.Color

enum class AnimationColor(val label: String, val color: Color) {
    WHITE("White", Color(0xFFFFFFFF)),
    SILVER("Silver", Color(0xFFC0C0C0)),
    BLACK("Black", Color(0xFF4A4A4A)),
}

/** The 30 decorative styles. The index is stored in settings, so do not reorder this list. */
val ANIMATION_STYLE_NAMES: List<String> = listOf(
    "Waveform Bars",
    "Spectrum Analyzer",
    "Circular Equalizer",
    "Vertical Pulse",
    "Mirror Spectrum",
    "Frequency Waves",
    "Neon Sound Bars",
    "Dynamic Sound Line",
    "Vinyl Record Spin",
    "Rotating Album Cover",
    "3D Album Flip",
    "Floating Album Art",
    "Artwork Zoom Pulse",
    "Cover Wave Effect",
    "Liquid Wave",
    "Glass Ripple",
    "Particle Music Flow",
    "Audio Ring Pulse",
    "Galaxy Music Visualizer",
    "Sound Wave Tunnel",
    "Neon Pulse Ring",
    "Fluid Spectrum",
    "Equalizer Dots",
    "Bouncing Music Notes",
    "Breathing Glow",
    "Smooth Wave Line",
    "Circular Orbit",
    "Audio Pulse Circle",
    "Floating Particles",
    "Dual Wave Motion",
)

/** Every animation setting. Stored permanently with DataStore; changes apply live. */
data class AnimationSettings(
    val enabled: Boolean = true,
    val style: Int = 0,
    val speed: Float = 1f,
    val size: Float = 1f,
    val intensity: Float = 0.6f,
    val glow: Float = 0.5f,
    val transparency: Float = 0.2f,
    val color: AnimationColor = AnimationColor.WHITE,
    val applyNowPlaying: Boolean = true,
    val applyMiniPlayer: Boolean = true,
    val beatSync: Boolean = false,
    val beatSensitivity: Float = 0.7f,
)
