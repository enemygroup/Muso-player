package com.musoplayer.app.repository

import com.musoplayer.app.data.MediaStoreScanner
import com.musoplayer.app.data.ScanResult
import com.musoplayer.app.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface LibraryState {
    data object Idle : LibraryState
    data object Loading : LibraryState
    data class Ready(val songs: List<Song>) : LibraryState
    data object PermissionDenied : LibraryState
    data class Error(val message: String) : LibraryState
}

class LibraryRepository(private val scanner: MediaStoreScanner) {

    private val _state = MutableStateFlow<LibraryState>(LibraryState.Idle)
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    /** Rescans MediaStore. Safe to call repeatedly; the previous list stays until the new one arrives. */
    suspend fun refresh() {
        _state.value = LibraryState.Loading
        _state.value = when (val result = scanner.scan()) {
            is ScanResult.Success -> LibraryState.Ready(result.songs)
            ScanResult.PermissionDenied -> LibraryState.PermissionDenied
            is ScanResult.Failure -> LibraryState.Error(result.message)
        }
    }
}
