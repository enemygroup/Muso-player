package com.musoplayer.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import com.musoplayer.app.ui.playlist.PickPlaylistDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.R
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.LibraryGate
import com.musoplayer.app.ui.components.PlayActionRow
import com.musoplayer.app.ui.components.SectionHeader
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.components.SongRow
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.theme.neumorphic
import kotlin.random.Random

import androidx.compose.runtime.setValue
@Composable
fun HomeScreen(
    vm: MusoViewModel,
    onOpenSearch: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val library by vm.library.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val recent by vm.recentSongs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val hiddenHomeIds by vm.hiddenHomeSongIds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedIds by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(setOf<Long>()) }
    var showPlaylistPicker by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var confirmBulkDelete by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var actionSong by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.musoplayer.app.model.Song?>(null) }
    val homeSongs = songs.filterNot { it.id in hiddenHomeIds }
    val selectedSongs = songs.filter { it.id in selectedIds }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedIds = emptySet()
            vm.refreshLibrary()
            Toast.makeText(context, "Selected songs deleted", Toast.LENGTH_SHORT).show()
        }
    }

    LibraryGate(library, onRequestPermission) {
        if (songs.isEmpty()) {
            EmptyMessage("No music found on this device.")
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.muso_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "MUSO PLAYER",
                            color = MusoColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .neumorphic(corner = 20.dp, depth = 4.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenSearch)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = MusoColors.TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Search", color = MusoColors.TextSecondary, fontSize = 14.sp)
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Music Never Ends",
                                    color = MusoColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                )
                                Text(
                                    "Your Music. Your World.",
                                    color = MusoColors.TextSecondary,
                                    fontSize = 13.sp,
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.headphone_hero),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(104.dp),
                            )
                        }
                        PlayActionRow(
                            enabled = songs.isNotEmpty(),
                            onPlayAll = { vm.playback.playQueue(songs, 0, false, overrides) },
                            onShuffle = {
                                vm.playback.playQueue(songs, Random.nextInt(songs.size), true, overrides)
                            },
                        )
                    }
                }

                if (recent.isNotEmpty()) {
                    item { SectionHeader("Recently Played") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(recent, key = { it.id }) { song ->
                                Column(
                                    modifier = Modifier
                                        .width(110.dp)
                                        .clickable {
                                            vm.playback.playQueue(recent, recent.indexOf(song), false, overrides)
                                        },
                                ) {
                                    SongArtwork(artworkFor(song.id, song.albumId, overrides), 110.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        song.title,
                                        color = MusoColors.TextPrimary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                item { SectionHeader("Artists") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(artists, key = { it.name }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(76.dp)
                                    .clickable { onOpenArtist(artist.name) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val artistSong = songs.firstOrNull { it.artist == artist.name }
                                SongArtwork(
                                    artistSong?.let { artworkFor(it.id, it.albumId, overrides) },
                                    64.dp,
                                    shape = CircleShape,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    artist.name,
                                    color = MusoColors.TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                item { SectionHeader("Albums") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(albums, key = { it.id }) { album ->
                            Column(
                                modifier = Modifier
                                    .width(130.dp)
                                    .clickable { onOpenAlbum(album.id) },
                            ) {
                                SongArtwork(album.artworkUri, 130.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    album.name,
                                    color = MusoColors.TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${album.songCount} songs",
                                    color = MusoColors.TextSecondary,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(if (selectedIds.isEmpty()) "All Songs" else "${selectedIds.size} selected")
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = {
                            selectedIds = if (selectedIds.size == homeSongs.size) emptySet() else homeSongs.map { it.id }.toSet()
                        }) { Text(if (selectedIds.size == homeSongs.size) "Deselect all" else "Select all") }
                    }
                }
                if (selectedIds.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = { showPlaylistPicker = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.PlaylistAdd, null); Spacer(Modifier.width(5.dp)); Text("Add to playlist")
                            }
                            OutlinedButton(onClick = { confirmBulkDelete = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(5.dp)); Text("Delete selected (${selectedIds.size})")
                            }
                            OutlinedButton(onClick = { selectedIds = emptySet() }) {
                                Icon(Icons.Filled.Close, null)
                            }
                        }
                    }
                }
                if (hiddenHomeIds.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${hiddenHomeIds.size} hidden from Home", color = MusoColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.restoreAllHomeSongs() }) { Text("Undo / Restore all") }
                        }
                    }
                }
                itemsIndexed(homeSongs, key = { _, song -> song.id }) { homeIndex, song ->
                    val index = songs.indexOfFirst { it.id == song.id }
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { actionSong = song },
                        // Only the currently playing row can be swiped away from Home.
                        // This hides the row only; playback and the original audio file stay untouched.
                        onSwipeDismiss = if (song.id == playback.songId) {
                            {
                                vm.hideSongFromHome(song.id)
                                selectedIds = selectedIds - song.id
                                Toast.makeText(context, "Now playing song removed from Home. Playback continues.", Toast.LENGTH_SHORT).show()
                            }
                        } else null,
                        entranceIndex = homeIndex,
                        isCurrent = song.id == playback.songId,
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
                            } else vm.playback.playQueue(songs, index, false, overrides)
                        },
                        trailing = {
                            if (selectedIds.isNotEmpty()) {
                                Checkbox(checked = song.id in selectedIds, onCheckedChange = {
                                    selectedIds = if (it) selectedIds + song.id else selectedIds - song.id
                                })
                            }
                        }
                    )
                }
            }
        }
    }

    actionSong?.let { heldSong ->
        AlertDialog(
            onDismissRequest = { actionSong = null },
            title = { Text(heldSong.title) },
            text = { Text("${heldSong.artist}\nChoose an action") },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        vm.openSongMenu(heldSong)
                        actionSong = null
                    }) { Text("More / Edit") }
                    TextButton(onClick = {
                        selectedIds = selectedIds + heldSong.id
                        actionSong = null
                    }) { Text("Select") }
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val index = songs.indexOfFirst { it.id == heldSong.id }
                        if (index >= 0) vm.playback.playQueue(songs, index, false, overrides)
                        actionSong = null
                    }) { Text("Play") }
                    TextButton(onClick = { actionSong = null }) { Text("Cancel") }
                }
            }
        )
    }

    if (showPlaylistPicker) {
        PickPlaylistDialog(
            playlists = playlists,
            onPick = { playlistId ->
                vm.addSongsToPlaylist(playlistId, selectedIds.toList())
                selectedIds = emptySet()
                showPlaylistPicker = false
            },
            onDismiss = { showPlaylistPicker = false }
        )
    }

    if (confirmBulkDelete) {
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            title = { Text("Delete ${selectedIds.size} songs?") },
            text = { Text("Android will ask you to confirm deleting these audio files from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmBulkDelete = false
                    val uris = selectedSongs.map { android.net.Uri.parse(it.contentUri) }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        runCatching {
                            val sender = MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
                            deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        }.onFailure {
                            Toast.makeText(context, "Could not request deletion: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        var deleted = 0
                        uris.forEach { uri -> deleted += runCatching { context.contentResolver.delete(uri, null, null) }.getOrDefault(0) }
                        selectedIds = emptySet()
                        vm.refreshLibrary()
                        Toast.makeText(context, "$deleted songs deleted", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmBulkDelete = false }) { Text("Cancel") } }
        )
    }
}
