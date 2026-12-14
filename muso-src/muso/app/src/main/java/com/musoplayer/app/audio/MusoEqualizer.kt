package com.musoplayer.app.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlin.math.abs

/** Everything the Equalizer screen controls. Saved with DataStore. */
data class EqualizerSettings(
    val enabled: Boolean = true,
    val preset: String = "Normal",
    val custom: List<Float> = List(10) { 0f },
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
)

object EqualizerPresets {
    val names: List<String> = listOf("Normal", "Rock", "Pop", "Classical", "Jazz", "Bass", "Vocal", "Custom")

    /** Ten standard graphic-EQ bands. Gains are in dB. */
    val labels: List<String> = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
    val centersHz: IntArray = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    private val gains: Map<String, List<Float>> = mapOf(
        "Normal" to List(10) { 0f },
        "Rock" to listOf(4f, 4f, 3f, 1f, -1f, 0f, 2f, 3f, 4f, 4f),
        "Pop" to listOf(-1f, 0f, 2f, 3f, 3f, 2f, 0f, 1f, 2f, 2f),
        "Classical" to listOf(4f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 4f),
        "Jazz" to listOf(3f, 2f, 1f, 2f, -1f, -1f, 0f, 2f, 3f, 4f),
        "Bass" to listOf(6f, 6f, 5f, 3f, 1f, 0f, -1f, -2f, -2f, -2f),
        "Vocal" to listOf(-2f, -1f, 0f, 1f, 3f, 4f, 4f, 3f, 1f, 0f),
    )

    /** The ten gains the screen shows. Custom uses the user's own values. */
    fun gainsFor(settings: EqualizerSettings): List<Float> =
        if (settings.preset == "Custom") settings.custom.takeIf { it.size == 10 } ?: List(10) { 0f }
        else gains[settings.preset] ?: gains.getValue("Normal")
}

/**
 * Attaches Android's audio effects to the player's audio session, so the EQ changes the sound
 * of the music that is playing. Only the phone's own audio is changed, nothing is uploaded.
 */
object MusoEqualizer {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    var bassSupported: Boolean = false
        private set
    var virtualizerSupported: Boolean = false
        private set

    @Synchronized
    fun attach(sessionId: Int, settings: EqualizerSettings) {
        release()
        if (sessionId == 0) return
        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
        bassSupported = bassBoost?.strengthSupported == true
        virtualizerSupported = virtualizer?.strengthSupported == true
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
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        bassSupported = false
        virtualizerSupported = false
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
