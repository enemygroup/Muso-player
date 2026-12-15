package com.musoplayer.app.ui.playlist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.database.PlaylistEntity
import com.musoplayer.app.model.Song
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.ArtworkEditorDialog
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.MusoTopBar
import com.musoplayer.app.ui.components.PlayActionRow
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.components.SongRow
import com.musoplayer.app.ui.components.TextInputDialog
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.components.showArtworkResult
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.animation.entranceAnimation
import kotlin.random.Random

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
@Composable
fun PlaylistsScreen(vm: MusoViewModel, onOpenPlaylist: (Long) -> Unit) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "My Playlists",
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showCreate = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Create playlist", tint = MusoColors.TextPrimary)
            }
        }

        if (playlists.isEmpty()) {
            EmptyMessage("No playlists yet. Tap + to create one.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(playlists, key = { _, it -> it.id }) { index, playlist ->
                    GlassCard(
                        modifier = Modifier.entranceAnimation(index),
                        onClick = { onOpenPlaylist(playlist.id) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SongArtwork(playlist.coverUri, 56.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                playlist.name,
                                color = MusoColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        TextInputDialog(
            title = "Create Playlist",
            initialValue = "",
            confirmLabel = "Create",
            onConfirm = { name ->
                if (name.isNotBlank()) {
                    vm.createPlaylist(name) { id -> onOpenPlaylist(id) }
                }
                showCreate = false
            },
            onDismiss = { showCreate = false },
        )
    }
}

@Composable
fun PlaylistDetailScreen(vm: MusoViewModel, playlistId: Long, onBack: () -> Unit) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    val songsFlow = remember(playlistId) { vm.playlistSongs(playlistId) }
    val songs by songsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allSongs by vm.songs.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var menuOpen by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showAddSongs by remember { mutableStateOf(false) }
    var showCoverEditor by remember { mutableStateOf(false) }
    var artworkEditSongId by remember { mutableStateOf<Long?>(null) }
    // The song whose image is being picked from the gallery. Set just before the picker opens.
    var pendingSongId by remember { mutableStateOf<Long?>(null) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPlaylistCoverFromUri(playlistId, uri) { error -> showArtworkResult(context, error) }
    }
    val songArtworkPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = pendingSongId
        pendingSongId = null
        if (uri != null && id != null) {
            vm.setSongArtworkFromUri(id, uri) { error -> showArtworkResult(context, error) }
        }
    }

    if (playlist == null) {
        EmptyMessage("This playlist was deleted.")
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding(),
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            MusoTopBar(title = playlist.name, onBack = onBack) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = MusoColors.TextPrimary)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            onClick = {
                                menuOpen = false
                                showRename = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                menuOpen = false
                                showDelete = true
                            },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SongArtwork(
                playlist.coverUri,
                180.dp,
                modifier = Modifier.clickable { showCoverEditor = true },
                shape = RoundedCornerShape(24.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "${songs.size} songs • tap the cover to change its image",
                color = MusoColors.TextSecondary,
                fontSize = 12.sp,
            )
        }

        PlayActionRow(
            enabled = songs.isNotEmpty(),
            onPlayAll = { vm.playback.playQueue(songs, 0, false, overrides) },
            onShuffle = { vm.playback.playQueue(songs, Random.nextInt(songs.size), true, overrides) },
        )

        OutlinedButton(
            onClick = { showAddSongs = true },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Songs")
        }

        if (songs.isEmpty()) {
            EmptyMessage("No songs yet. Tap Add Songs to choose some.")
        } else {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { vm.openSongMenu(song, playlistId) },
                        isCurrent = song.id == playback.songId,
                        onClick = { vm.playback.playQueue(songs, index, false, overrides) },
                    ) {
                        IconButton(onClick = { artworkEditSongId = song.id }) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Change song image", tint = MusoColors.TextSecondary)
                        }
                        IconButton(onClick = { vm.removeSongFromPlaylist(playlistId, song.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove from playlist", tint = MusoColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showCoverEditor) {
        ArtworkEditorDialog(
            title = "Playlist image",
            hasCustomArtwork = playlist.coverUri != null,
            onPickFromGallery = {
                showCoverEditor = false
                coverPicker.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onLinkSubmit = { link, onDone ->
                vm.setPlaylistCoverFromLink(playlistId, link) { error ->
                    onDone(error)
                    showArtworkResult(context, error)
                }
            },
            onReset = { vm.resetPlaylistCover(playlistId) },
            onDismiss = { showCoverEditor = false },
        )
    }

    val editSongId = artworkEditSongId
    if (editSongId != null) {
        ArtworkEditorDialog(
            title = "Song image",
            hasCustomArtwork = overrides.containsKey(editSongId),
            onPickFromGallery = {
                pendingSongId = editSongId
                artworkEditSongId = null
                songArtworkPicker.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onLinkSubmit = { link, onDone ->
                vm.setSongArtworkFromLink(editSongId, link) { error ->
                    onDone(error)
                    showArtworkResult(context, error)
                }
            },
            onReset = { vm.resetSongArtwork(editSongId) },
            onDismiss = { artworkEditSongId = null },
        )
    }

    if (showRename) {
        TextInputDialog(
            title = "Rename Playlist",
            initialValue = playlist.name,
            confirmLabel = "Save",
            onConfirm = { name ->
                vm.renamePlaylist(playlistId, name)
                showRename = false
            },
            onDismiss = { showRename = false },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete playlist?") },
            text = { Text("The playlist will be removed. Your songs stay on the device.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePlaylist(playlistId)
                    showDelete = false
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            },
        )
    }

    if (showAddSongs) {
        val candidates = allSongs.filter { candidate -> songs.none { it.id == candidate.id } }
        AddSongsDialog(
            candidates = candidates,
            onConfirm = { ids ->
                vm.addSongsToPlaylist(playlistId, ids)
                showAddSongs = false
            },
            onDismiss = { showAddSongs = false },
        )
    }
}

@Composable
private fun AddSongsDialog(
    candidates: List<Song>,
    onConfirm: (List<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(setOf<Long>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add songs") },
        text = {
            if (candidates.isEmpty()) {
                Text("All songs are already in this playlist.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(candidates, key = { it.id }) { song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (song.id in selected) selected - song.id else selected + song.id
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = song.id in selected, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = MusoColors.TextSecondary, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected.toList()) },
                enabled = selected.isNotEmpty(),
            ) { Text("Add (${selected.size})") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** Lets the user pick a playlist to add the current song to. Used from Now Playing. */
@Composable
fun PickPlaylistDialog(
    playlists: List<PlaylistEntity>,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            if (playlists.isEmpty()) {
                Text("You have no playlists yet. Create one from the Playlist tab.", color = MusoColors.TextSecondary)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Text(
                            playlist.name,
                            color = MusoColors.TextPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(playlist.id) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
