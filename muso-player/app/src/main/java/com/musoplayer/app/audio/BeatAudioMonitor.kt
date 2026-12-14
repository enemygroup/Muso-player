package com.musoplayer.app.audio

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * One shared Android Visualizer per player session, used by all Compose visualizer surfaces.
 * It gives an overall level (for beat effects) and ten frequency bands (for the equalizer spectrum).
 */
object BeatAudioMonitor {
    private val _level = MutableStateFlow(0f)
    val level = _level.asStateFlow()

    private val _bands = MutableStateFlow(List(10) { 0f })
    /** Ten frequency band levels, each 0..1, in the same bands as the equalizer. */
    val bands = _bands.asStateFlow()

    private var visualizer: Visualizer? = null
    private var activeSession = 0
    private var users = 0

    @Synchronized fun acquire(sessionId: Int) {
        users++
        if (sessionId <= 0 || activeSession == sessionId && visualizer != null) return
        releaseVisualizer()
        runCatching {
            val fx = Visualizer(sessionId)
            fx.captureSize = Visualizer.getCaptureSizeRange()[1]
            fx.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer, waveform: ByteArray, samplingRate: Int) {
                    var sum = 0.0
                    for (sample in waveform) {
                        val value = sample.toInt()
                        sum += value * value
                    }
                    val rms = sqrt(sum / waveform.size.coerceAtLeast(1)).toFloat() / 72f
                    _level.value = (_level.value * 0.62f + rms.coerceIn(0f, 1f) * 0.38f).coerceIn(0f, 1f)
                }

                override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) {
                    publishBands(fft, samplingRate)
                }
            }, Visualizer.getMaxCaptureRate() / 2, true, true)
            fx.enabled = true
            visualizer = fx
            activeSession = sessionId
        }
    }

    @Synchronized fun release() {
        users = (users - 1).coerceAtLeast(0)
        if (users == 0) releaseVisualizer()
    }

    /**
     * Turns the FFT bins into ten band levels. Each bin goes to the nearest equalizer band on a
     * log scale, its magnitude is converted to dB, and the result is smoothed so the bars move calmly.
     */
    private fun publishBands(fft: ByteArray, samplingRateMilliHz: Int) {
        val n = fft.size
        if (n < 4) return
        val sampleRateHz = samplingRateMilliHz / 1000f
        val centers = EqualizerPresets.centersHz
        val sums = DoubleArray(centers.size)
        val counts = IntArray(centers.size)
        for (k in 1 until n / 2) {
            val re = fft[2 * k].toDouble()
            val im = fft[2 * k + 1].toDouble()
            val freq = k * sampleRateHz / n
            if (freq < 20f) continue
            val band = nearestCenter(freq, centers)
            sums[band] += sqrt(re * re + im * im)
            counts[band]++
        }
        val previous = _bands.value
        _bands.value = List(centers.size) { i ->
            val avg = if (counts[i] > 0) sums[i] / counts[i] else 0.0
            val db = 20.0 * log10(avg / 128.0 + 1e-6)
            val target = ((db + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
            previous[i] * 0.6f + target * 0.4f
        }
    }

    private fun nearestCenter(freq: Float, centers: IntArray): Int {
        var best = 0
        var bestDistance = Float.MAX_VALUE
        for (i in centers.indices) {
            val distance = kotlin.math.abs(kotlin.math.log2(freq / centers[i]))
            if (distance < bestDistance) {
                bestDistance = distance
                best = i
            }
        }
        return best
    }

    @Synchronized private fun releaseVisualizer() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        activeSession = 0
        _level.value = 0f
        _bands.value = List(10) { 0f }
    }
}
