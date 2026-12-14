package com.musoplayer.app.audio

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One shared Android Visualizer per player session, used by all Compose visualizer surfaces. */
object BeatAudioMonitor {
    private val _level = MutableStateFlow(0f)
    val level = _level.asStateFlow()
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
                    val rms = kotlin.math.sqrt(sum / waveform.size.coerceAtLeast(1)).toFloat() / 72f
                    _level.value = (_level.value * 0.62f + rms.coerceIn(0f, 1f) * 0.38f).coerceIn(0f, 1f)
                }
                override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) = Unit
            }, Visualizer.getMaxCaptureRate() / 2, true, false)
            fx.enabled = true
            visualizer = fx
            activeSession = sessionId
        }
    }

    @Synchronized fun release() {
        users = (users - 1).coerceAtLeast(0)
        if (users == 0) releaseVisualizer()
    }

    @Synchronized private fun releaseVisualizer() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        activeSession = 0
        _level.value = 0f
    }
}
