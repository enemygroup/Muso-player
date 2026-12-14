package com.musoplayer.app.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import kotlin.math.abs

/** A named band setting the user saved. The gains are 10 values in dB. */
data class UserPreset(val name: String, val gains: List<Float>)

/** Everything the Equalizer screen controls. Saved with DataStore. */
data class EqualizerSettings(
    val enabled: Boolean = true,
    val preset: String = "Normal",
    val custom: List<Float> = List(10) { 0f },
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    /** 0 = off, otherwise a PresetReverb preset id from EqualizerPresets.reverbIds. */
    val reverb: Int = 0,
    val userPresets: List<UserPreset> = emptyList(),
)

object EqualizerPresets {
    val builtInNames: List<String> = listOf("Normal", "Rock", "Pop", "Classical", "Jazz", "Bass", "Vocal")

    /** Kept for older callers: the built-in names plus the working "Custom" slot. */
    val names: List<String> = builtInNames + "Custom"

    /** Ten standard graphic-EQ bands. Gains are in dB. */
    val labels: List<String> = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
    val centersHz: IntArray = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    /** Reverb choices shown on screen, with the matching PresetReverb constants. */
    val reverbNames: List<String> = listOf("Off", "Small Room", "Medium Room", "Large Room", "Medium Hall", "Large Hall", "Plate")
    val reverbIds: List<Int> = listOf(
        0,
        PresetReverb.PRESET_SMALLROOM.toInt(),
        PresetReverb.PRESET_MEDIUMROOM.toInt(),
        PresetReverb.PRESET_LARGEROOM.toInt(),
        PresetReverb.PRESET_MEDIUMHALL.toInt(),
        PresetReverb.PRESET_LARGEHALL.toInt(),
        PresetReverb.PRESET_PLATE.toInt(),
    )

    private val gains: Map<String, List<Float>> = mapOf(
        "Normal" to List(10) { 0f },
        "Rock" to listOf(4f, 4f, 3f, 1f, -1f, 0f, 2f, 3f, 4f, 4f),
        "Pop" to listOf(-1f, 0f, 2f, 3f, 3f, 2f, 0f, 1f, 2f, 2f),
        "Classical" to listOf(4f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 4f),
        "Jazz" to listOf(3f, 2f, 1f, 2f, -1f, -1f, 0f, 2f, 3f, 4f),
        "Bass" to listOf(6f, 6f, 5f, 3f, 1f, 0f, -1f, -2f, -2f, -2f),
        "Vocal" to listOf(-2f, -1f, 0f, 1f, 3f, 4f, 4f, 3f, 1f, 0f),
    )

    /** Names for the preset chips: built-in presets, Custom, then the user's saved presets. */
    fun allNames(settings: EqualizerSettings): List<String> =
        builtInNames + "Custom" + settings.userPresets.map { it.name }

    /** The ten gains to show and apply for the current preset. */
    fun gainsFor(settings: EqualizerSettings): List<Float> {
        val flat = List(10) { 0f }
        return when {
            settings.preset == "Custom" -> settings.custom.takeIf { it.size == 10 } ?: flat
            gains.containsKey(settings.preset) -> gains.getValue(settings.preset)
            else -> settings.userPresets.firstOrNull { it.name == settings.preset }?.gains ?: flat
        }
    }
}

/**
 * Attaches Android's audio effects to the player's audio session, so the EQ changes the sound
 * of the music that is playing. Only the phone's own audio is changed, nothing is uploaded.
 */
object MusoEqualizer {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null

    var bassSupported: Boolean = false
        private set
    var virtualizerSupported: Boolean = false
        private set
    var reverbSupported: Boolean = false
        private set

    @Synchronized
    fun attach(sessionId: Int, settings: EqualizerSettings) {
        release()
        if (sessionId == 0) return
        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
        reverb = runCatching { PresetReverb(0, sessionId) }.getOrNull()
        bassSupported = bassBoost?.strengthSupported == true
        virtualizerSupported = virtualizer?.strengthSupported == true
        reverbSupported = reverb != null
        apply(settings)
    }

    @Synchronized
    fun apply(settings: EqualizerSettings) {
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.enabled
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val gains = EqualizerPresets.gainsFor(settings)
                for (band in 0 until eq.numberOfBands.toInt()) {
                    val freqHz = eq.getCenterFreq(band.toShort()) / 1000
                    val gainDb = gains[nearestBand(freqHz)]
                    val millibels = (gainDb * 100).toInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(band.toShort(), millibels.toShort())
                }
            }
        }
        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = settings.enabled && bassSupported
                if (bassSupported) bb.setStrength(settings.bassBoost.coerceIn(0, 1000).toShort())
            }
        }
        virtualizer?.let { v ->
            runCatching {
                v.enabled = settings.enabled && virtualizerSupported
                if (virtualizerSupported) v.setStrength(settings.virtualizer.coerceIn(0, 1000).toShort())
            }
        }
        reverb?.let { rv ->
            runCatching {
                rv.enabled = settings.enabled && reverbSupported && settings.reverb != 0
                if (reverbSupported) rv.preset = settings.reverb.toShort()
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { reverb?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        reverb = null
        bassSupported = false
        virtualizerSupported = false
        reverbSupported = false
    }

    /** Picks the standard band whose centre frequency is closest to the phone's band. */
    private fun nearestBand(freqHz: Int): Int {
        val centers = EqualizerPresets.centersHz
        var best = 0
        for (i in centers.indices) {
            if (abs(centers[i] - freqHz) < abs(centers[best] - freqHz)) best = i
        }
        return best
    }
}
