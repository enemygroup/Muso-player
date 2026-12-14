package com.musoplayer.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Requests from outside the Compose screens (for example a widget tap) to open a screen. */
object NavRequests {
    private val _openNowPlaying = MutableStateFlow(false)
    val openNowPlaying: StateFlow<Boolean> = _openNowPlaying.asStateFlow()

    fun requestNowPlaying() {
        _openNowPlaying.value = true
    }

    fun consume() {
        _openNowPlaying.value = false
    }
}
