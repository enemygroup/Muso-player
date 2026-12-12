package com.musoplayer.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.MusoTopBar
import com.musoplayer.app.ui.components.PlayActionRow
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.components.SongRow
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.utils.toAlbums
import kotlin.random.Random

@Composable
fun AlbumDetailScreen(vm: MusoViewModel, albumId: Long, onBack: () -> Unit) {
    val albums by vm.albums.collectAsStateWithLifecycle()
    val allSongs by vm.songs.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()

    val album = albums.firstOrNull { it.id == albumId }
    val songs = remember(allSongs, albumId) { allSongs.filter { it.albumId == albumId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        MusoTopBar(title = album?.name ?: "Album", onBack = onBack)
        if (album == null) {
            EmptyMessage("This album is no longer on the device.")
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SongArtwork(album.artworkUri, 200.dp, shape = RoundedCornerShape(24.dp))
                Spacer(Modifier.height(12.dp))
                Text(album.name, color = MusoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp, textAlign = TextAlign.Center)
                Text(album.artist, color = MusoColors.TextSecondary, fontSize = 14.sp)
                Text("${songs.size} songs", color = MusoColors.TextSecondary, fontSize = 12.sp)
            }
            PlayActionRow(
                enabled = songs.isNotEmpty(),
                onPlayAll = { vm.playback.playQueue(songs, 0, false, overrides) },
                onShuffle = { vm.playback.playQueue(songs, Random.nextInt(songs.size), true, overrides) },
            )
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { vm.openSongMenu(song) },
                        isCurrent = song.id == playback.songId,
                        onClick = { vm.playback.playQueue(songs, index, false, overrides) },
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    vm: MusoViewModel,
    artistName: String,
    onBack: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
) {
    val allSongs by vm.songs.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()

    val songs = remember(allSongs, artistName) { allSongs.filter { it.artist == artistName } }
    val albums = remember(songs) { songs.toAlbums() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        MusoTopBar(title = artistName, onBack = onBack)
        if (songs.isEmpty()) {
            EmptyMessage("No songs found for this artist.")
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .border(1.dp, MusoColors.Border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        artistName.firstOrNull()?.uppercase() ?: "?",
                        color = MusoColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(artistName, color = MusoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp, textAlign = TextAlign.Center)
                Text("${songs.size} songs • ${albums.size} albums", color = MusoColors.TextSecondary, fontSize = 12.sp)
            }
            PlayActionRow(
                enabled = true,
                onPlayAll = { vm.playback.playQueue(songs, 0, false, overrides) },
                onShuffle = { vm.playback.playQueue(songs, Random.nextInt(songs.size), true, overrides) },
            )
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                if (albums.isNotEmpty()) {
                    item {
                        Text("Albums", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(albums, key = { it.id }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .clickable { onOpenAlbum(album.id) },
                                ) {
                                    SongArtwork(album.artworkUri, 120.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(album.name, color = MusoColors.TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    item {
                        Text("All Songs", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
                itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { vm.openSongMenu(song) },
                        isCurrent = song.id == playback.songId,
                        onClick = { vm.playback.playQueue(songs, index, false, overrides) },
                    )
                }
            }
        }
    }
}
