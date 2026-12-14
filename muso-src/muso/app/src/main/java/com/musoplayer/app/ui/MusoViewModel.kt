package com.musoplayer.app.ui

import android.app.Application
import com.musoplayer.app.widget.WidgetUpdater
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musoplayer.app.MusoApplication
import com.musoplayer.app.animation.AnimationSettings
import com.musoplayer.app.artwork.ArtworkStore
import com.musoplayer.app.ui.theme.MusoPalette
import com.musoplayer.app.ui.theme.UiSettings
import com.musoplayer.app.audio.EqualizerPresets
import com.musoplayer.app.audio.EqualizerSettings
import com.musoplayer.app.audio.UserPreset
import com.musoplayer.app.audio.MusoEqualizer
import com.musoplayer.app.artwork.ArtworkUrlValidator
import com.musoplayer.app.artwork.UrlValidation
import com.musoplayer.app.database.PlaylistEntity
import com.musoplayer.app.model.Album
import com.musoplayer.app.model.Artist
import com.musoplayer.app.model.Song
import com.musoplayer.app.model.SongMetadata
import com.musoplayer.app.player.PlaybackController
import com.musoplayer.app.repository.LibraryState
import com.musoplayer.app.utils.albumArtUri
import com.musoplayer.app.utils.toAlbums
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.musoplayer.app.utils.toArtists
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The song a long-press menu is open for. playlistId is set when the song was opened from a playlist. */
data class SongMenuTarget(val song: Song, val playlistId: Long? = null)

/** One shared ViewModel for all screens. It reads from the repositories and forwards commands. */
class MusoViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as MusoApplication).container
    val playback: PlaybackController = PlaybackController.get(application)

    val library: StateFlow<LibraryState> = container.library.state

    val songs: StateFlow<List<Song>> = combine(library, container.preferences.songMetadataOverrides) { state, overrides ->
        val base = (state as? LibraryState.Ready)?.songs.orEmpty()
        base.map { song ->
            val edit = overrides[song.id] ?: return@map song
            song.copy(
                title = edit.title.ifBlank { song.title },
                artist = edit.artist.ifBlank { song.artist },
                album = edit.album.ifBlank { song.album },
                albumArtist = edit.albumArtist.ifBlank { song.albumArtist },
                genre = edit.genre.ifBlank { song.genre },
                year = edit.year.ifBlank { song.year },
                track = edit.track.ifBlank { song.track },
                composer = edit.composer.ifBlank { song.composer },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<Album>> = songs
        .map { it.toAlbums() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<Artist>> = songs
        .map { it.toArtists() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteIds: StateFlow<Set<Long>> = container.userData.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val artworkOverrides: StateFlow<Map<Long, String>> = container.userData.observeArtwork()
        .map { rows -> rows.mapValues { it.value.source } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val recentSongs: StateFlow<List<Song>> = combine(
        container.userData.observeRecentSongIds(10),
        songs,
    ) { ids, all ->
        val byId = all.associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenHomeSongIds: StateFlow<Set<Long>> = container.preferences.hiddenHomeSongIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun hideSongFromHome(songId: Long) {
        viewModelScope.launch { container.preferences.setHomeSongHidden(songId, true) }
    }

    fun restoreAllHomeSongs() {
        viewModelScope.launch { container.preferences.restoreAllHomeSongs() }
    }

    val playlists: StateFlow<List<PlaylistEntity>> = container.playlists.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val animationSettings: StateFlow<AnimationSettings> = container.preferences.animationSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AnimationSettings())

    private val songMenuState = MutableStateFlow<SongMenuTarget?>(null)
    val songMenu: StateFlow<SongMenuTarget?> = songMenuState.asStateFlow()

    fun openSongMenu(song: Song, playlistId: Long? = null) {
        songMenuState.value = SongMenuTarget(song, playlistId)
    }

    fun closeSongMenu() {
        songMenuState.value = null
    }

    fun setPlaylistCoverToUri(playlistId: Long, uri: String) {
        viewModelScope.launch { container.playlists.setCover(playlistId, uri) }
    }

    val equalizerSettings: StateFlow<EqualizerSettings> = container.preferences.equalizerSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, EqualizerSettings())

    val uiSettings: StateFlow<UiSettings> = container.preferences.uiSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiSettings())

    fun updateUiSettings(settings: UiSettings) {
        MusoPalette.apply(settings)
        viewModelScope.launch { container.preferences.saveUiSettings(settings) }
    }

    val searchHistory: StateFlow<List<String>> = container.preferences.searchHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addSearchQuery(query: String) {
        viewModelScope.launch { container.preferences.addSearch(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { container.preferences.clearSearchHistory() }
    }

    private val equalizerHistory = ArrayDeque<EqualizerSettings>()
    private val _canRestorePrevious = kotlinx.coroutines.flow.MutableStateFlow(false)
    val canRestorePrevious: StateFlow<Boolean> = _canRestorePrevious

    /** Applies and saves a change. The previous state is remembered for Restore Previous. */
    fun updateEqualizer(settings: EqualizerSettings) {
        val before = equalizerSettings.value
        if (before != settings) {
            equalizerHistory.addLast(before)
            if (equalizerHistory.size > 20) equalizerHistory.removeFirst()
            _canRestorePrevious.value = true
        }
        MusoEqualizer.apply(settings)
        viewModelScope.launch { container.preferences.saveEqualizerSettings(settings) }
    }

    fun restorePreviousEqualizer() {
        val previous = equalizerHistory.removeLastOrNull() ?: return
        _canRestorePrevious.value = equalizerHistory.isNotEmpty()
        MusoEqualizer.apply(previous)
        viewModelScope.launch { container.preferences.saveEqualizerSettings(previous) }
    }

    /** Saves the currently shown gains as a named preset and selects it. */
    fun saveUserPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val current = equalizerSettings.value
        val gains = EqualizerPresets.gainsFor(current)
        val updated = current.copy(
            preset = clean,
            userPresets = current.userPresets.filterNot { it.name == clean } + UserPreset(clean, gains),
        )
        updateEqualizer(updated)
    }

    fun deleteUserPreset(name: String) {
        val current = equalizerSettings.value
        val updated = current.copy(
            preset = if (current.preset == name) "Normal" else current.preset,
            userPresets = current.userPresets.filterNot { it.name == name },
        )
        updateEqualizer(updated)
    }

    fun updateAnimationSettings(settings: AnimationSettings) {
        viewModelScope.launch { container.preferences.saveAnimationSettings(settings) }
    }

    init {
        playback.connect()
        // Apply the saved look as soon as the app starts.
        viewModelScope.launch {
            container.preferences.uiSettings.collect { MusoPalette.apply(it) }
        }
        // Restore the last song and position once, after the library and the service are ready.
        viewModelScope.launch {
            val ready = library.first { it is LibraryState.Ready } as LibraryState.Ready
            playback.state.first { it.isConnected }
            val prefs = container.preferences.playbackPrefs.first()
            val overrides = container.userData.observeArtwork().first()
                .mapValues { it.value.source }
            playback.restoreLastSession(ready.songs, prefs.lastSongId, prefs.lastPositionMs, overrides)
        }
    }

    fun updateSongMetadata(songId: Long, metadata: SongMetadata) {
        viewModelScope.launch {
            val current = songs.value.firstOrNull { it.id == songId } ?: return@launch
            container.preferences.saveSongMetadata(songId, metadata)
            playback.updateMetadata(
                songId,
                metadata.title.ifBlank { current.title },
                metadata.artist.ifBlank { current.artist },
                metadata.album.ifBlank { current.album },
            )
        }
    }

    /** Renames an artist across every matching track in the current device library. */
    fun renameArtistEverywhere(oldName: String, newName: String) {
        if (oldName.isBlank() || newName.isBlank() || oldName == newName) return
        viewModelScope.launch {
            val existing = container.preferences.songMetadataOverrides.first()
            songs.value.filter { it.artist.equals(oldName, ignoreCase = true) }.forEach { song ->
                val prior = existing[song.id] ?: SongMetadata()
                val updated = prior.copy(artist = newName.trim())
                container.preferences.saveSongMetadata(song.id, updated)
                playback.updateMetadata(song.id, song.title, newName.trim(), song.album)
            }
        }
    }

    fun resetSongMetadata(songId: Long) {
        viewModelScope.launch {
            container.preferences.clearSongMetadata(songId)
            val original = (library.value as? LibraryState.Ready)?.songs?.firstOrNull { it.id == songId }
            if (original != null) playback.updateMetadata(songId, original.title, original.artist, original.album)
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch { container.library.refresh() }
    }

    fun toggleFavorite(songId: Long) {
        val isFavorite = songId in favoriteIds.value
        viewModelScope.launch { container.userData.setFavorite(songId, !isFavorite)
            WidgetUpdater.onFavoriteChanged(getApplication(), viewModelScope)
        }
    }

    fun createPlaylist(name: String, onCreated: (Long) -> Unit = {}) {
        if (name.isBlank()) return
        viewModelScope.launch { onCreated(container.playlists.create(name)) }
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { container.playlists.rename(playlistId, name) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { container.playlists.delete(playlistId) }
    }

    fun setPlaylistCover(playlistId: Long, coverUri: String?) {
        viewModelScope.launch { container.playlists.setCover(playlistId, coverUri) }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch { container.playlists.addSongs(playlistId, songIds) }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { container.playlists.removeSong(playlistId, songId) }
    }

    // ---- Custom artwork: gallery image or link, saved locally so it works offline. ----

    /** Song artwork from a gallery image. onDone gets an error message, or null on success. */
    fun setSongArtworkFromUri(songId: Long, source: Uri, onDone: (String?) -> Unit = {}) {
        replaceCachedImage(
            previous = artworkOverrides.value[songId],
            onDone = onDone,
            save = { ArtworkStore.saveFromUri(getApplication(), source, "song-$songId") },
            commit = { local ->
                container.userData.setArtwork(songId, local, "LOCAL")
                playback.updateArtwork(songId, local)
            },
        )
    }

    /** Song artwork from a http/https link. The image is downloaded and cached. onDone gets an error message, or null. */
    fun setSongArtworkFromLink(songId: Long, rawLink: String, onDone: (String?) -> Unit) {
        val url = validLinkOrNull(rawLink, onDone) ?: return
        replaceCachedImage(
            previous = artworkOverrides.value[songId],
            onDone = onDone,
            save = { ArtworkStore.downloadFromUrl(getApplication(), url, "song-$songId") },
            commit = { local ->
                container.userData.setArtwork(songId, local, "REMOTE")
                playback.updateArtwork(songId, local)
            },
        )
    }

    /** Puts the album art back for a song and deletes the custom copy. */
    fun resetSongArtwork(songId: Long) {
        viewModelScope.launch {
            val previous = artworkOverrides.value[songId]
            container.userData.restoreDefaultArtwork(songId)
            ArtworkStore.delete(getApplication(), previous)
            val albumId = songs.value.firstOrNull { it.id == songId }?.albumId ?: return@launch
            playback.updateArtwork(songId, albumArtUri(albumId))
        }
    }

    fun setPlaylistCoverFromUri(playlistId: Long, source: Uri, onDone: (String?) -> Unit = {}) {
        replaceCachedImage(
            previous = playlists.value.firstOrNull { it.id == playlistId }?.coverUri,
            onDone = onDone,
            save = { ArtworkStore.saveFromUri(getApplication(), source, "playlist-$playlistId") },
            commit = { local -> container.playlists.setCover(playlistId, local) },
        )
    }

    fun setPlaylistCoverFromLink(playlistId: Long, rawLink: String, onDone: (String?) -> Unit) {
        val url = validLinkOrNull(rawLink, onDone) ?: return
        replaceCachedImage(
            previous = playlists.value.firstOrNull { it.id == playlistId }?.coverUri,
            onDone = onDone,
            save = { ArtworkStore.downloadFromUrl(getApplication(), url, "playlist-$playlistId") },
            commit = { local -> container.playlists.setCover(playlistId, local) },
        )
    }

    fun resetPlaylistCover(playlistId: Long) {
        viewModelScope.launch {
            val previous = playlists.value.firstOrNull { it.id == playlistId }?.coverUri
            container.playlists.setCover(playlistId, null)
            ArtworkStore.delete(getApplication(), previous)
        }
    }

    private fun validLinkOrNull(rawLink: String, onDone: (String?) -> Unit): String? =
        when (val result = ArtworkUrlValidator.validate(rawLink)) {
            is UrlValidation.Valid -> result.url
            is UrlValidation.Invalid -> {
                onDone(result.reason)
                null
            }
        }

    /** Saves a new cached image, switches to it, then deletes the old cached copy. */
    private fun replaceCachedImage(
        previous: String?,
        onDone: (String?) -> Unit,
        save: suspend () -> String,
        commit: suspend (String) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val local = save()
                commit(local)
                ArtworkStore.delete(getApplication(), previous)
                onDone(null)
            } catch (e: Exception) {
                onDone(e.message ?: "Could not save the image")
            }
        }
    }

    /** Songs of a playlist in saved order. Ids that are no longer on the device are skipped. */
    fun playlistSongs(playlistId: Long): Flow<List<Song>> =
        combine(container.playlists.observeSongIds(playlistId), songs) { ids, all ->
            val byId = all.associateBy { it.id }
            ids.mapNotNull { byId[it] }
        }
}
