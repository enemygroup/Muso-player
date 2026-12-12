package com.musoplayer.app.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Shares the active ExoPlayer audio session with the in-app visualizer (same app process). */
object BeatAudioSession {
    private val _sessionId = MutableStateFlow(0)
    val sessionId = _sessionId.asStateFlow()
    fun update(id: Int) { _sessionId.value = id.coerceAtLeast(0) }
}
