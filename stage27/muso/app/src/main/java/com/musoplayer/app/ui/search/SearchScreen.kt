package com.musoplayer.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.SectionHeader
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.components.SongRow
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.utils.albumArtUri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction

private const val MAX_PER_SECTION = 30

@Composable
fun SearchScreen(
    vm: MusoViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()
    val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()

    val songResults = remember(q, songs) {
        if (q.isEmpty()) emptyList() else songs.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }.take(MAX_PER_SECTION)
    }
    val albumResults = remember(q, albums) {
        if (q.isEmpty()) emptyList() else albums.filter { it.name.contains(q, ignoreCase = true) }.take(MAX_PER_SECTION)
    }
    val artistResults = remember(q, artists) {
        if (q.isEmpty()) emptyList() else artists.filter { it.name.contains(q, ignoreCase = true) }.take(MAX_PER_SECTION)
    }
    val playlistResults = remember(q, playlists) {
        if (q.isEmpty()) emptyList() else playlists.filter { it.name.contains(q, ignoreCase = true) }.take(MAX_PER_SECTION)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MusoColors.TextPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Songs, artists, albums, playlists", color = MusoColors.TextSecondary) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MusoColors.TextPrimary,
                    unfocusedTextColor = MusoColors.TextPrimary,
                    focusedBorderColor = MusoColors.TextPrimary,
                    unfocusedBorderColor = MusoColors.Border,
                    cursorColor = MusoColors.TextPrimary,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.addSearchQuery(query) }),
            )
        }

        if (q.isEmpty() && searchHistory.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Recent searches",
                    color = MusoColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { vm.clearSearchHistory() }) {
                    Text("Clear", color = MusoColors.TextSecondary)
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                searchHistory.forEach { past ->
                    FilterChip(selected = false, onClick = { query = past }, label = { Text(past) })
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (q.isEmpty()) {
            EmptyMessage("Type to search your songs, artists, albums and playlists.")
            return
        }

        val nothingFound = songResults.isEmpty() && albumResults.isEmpty() &&
            artistResults.isEmpty() && playlistResults.isEmpty()
        if (nothingFound) {
            EmptyMessage("No results for \"$q\".")
            return
        }

        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
            if (songResults.isNotEmpty()) {
                item { SectionHeader("Songs") }
                items(songResults, key = { "song-${it.id}" }) { song ->
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { vm.openSongMenu(song) },
                        isCurrent = song.id == playback.songId,
                        onClick = { vm.playback.playQueue(songs, songs.indexOfFirst { it.id == song.id }, false, overrides) },
                    )
                }
            }
            if (artistResults.isNotEmpty()) {
                item { SectionHeader("Artists") }
                items(artistResults, key = { "artist-${it.name}" }) { artist ->
                    Text(
                        "${artist.name}  •  ${artist.songCount} songs",
                        color = MusoColors.TextPrimary,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(artist.name) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }
            if (albumResults.isNotEmpty()) {
                item { SectionHeader("Albums") }
                items(albumResults, key = { "album-${it.id}" }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAlbum(album.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SongArtwork(albumArtUri(album.id), 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(album.name, color = MusoColors.TextPrimary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(album.artist, color = MusoColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (playlistResults.isNotEmpty()) {
                item { SectionHeader("Playlists") }
                items(playlistResults, key = { "playlist-${it.id}" }) { playlist ->
                    Text(
                        playlist.name,
                        color = MusoColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPlaylist(playlist.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}
