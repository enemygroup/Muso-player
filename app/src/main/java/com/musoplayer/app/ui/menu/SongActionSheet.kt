package com.musoplayer.app.ui.menu

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Checkbox
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.musoplayer.app.ui.theme.neumorphic
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.result.PickVisualMediaRequest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.model.Song
import com.musoplayer.app.model.SongMetadata
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.ArtworkEditorDialog
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.components.showArtworkResult
import com.musoplayer.app.ui.playlist.PickPlaylistDialog
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.utils.formatDuration
import com.musoplayer.app.utils.formatSize

/**
 * One long-press menu for every song list. It opens after a 3-second hold and shows only the
 * options that make sense for the song and the screen it came from.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionHost(vm: MusoViewModel) {
    val target by vm.songMenu.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val favorites by vm.favoriteIds.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pickPlaylistFor by remember { mutableStateOf<Song?>(null) }
    var artworkSong by remember { mutableStateOf<Song?>(null) }
    var pendingArtworkSongId by remember { mutableStateOf<Long?>(null) }
    var detailsFor by remember { mutableStateOf<Song?>(null) }
    var editMetadataFor by remember { mutableStateOf<Song?>(null) }
    var deleteFor by remember { mutableStateOf<Song?>(null) }

    val artworkPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = pendingArtworkSongId
        pendingArtworkSongId = null
        if (uri != null && id != null) {
            vm.setSongArtworkFromUri(id, uri) { error -> showArtworkResult(context, error) }
        }
    }

    // On Android 11+ the system asks the user to confirm the delete. The result tells us if it went through.
    val deleteConfirmLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.refreshLibrary()
            Toast.makeText(context, "Song deleted", Toast.LENGTH_SHORT).show()
        }
    }

    target?.let { current ->
        val song = current.song
        val playlistId = current.playlistId
        val isFavorite = song.id in favorites
        Dialog(onDismissRequest = { vm.closeSongMenu() }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding()
                    .neumorphic(corner = 24.dp, depth = 8.dp)
                    .background(MusoColors.Background)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    song.title,
                    color = MusoColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist,
                    color = MusoColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))

                MenuOption(Icons.Filled.PlayArrow, "Play Now") {
                    vm.playback.playQueue(listOf(song), 0, false, overrides)
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.SkipNext, "Play Next") {
                    vm.playback.playNext(song, overrides[song.id])
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.QueueMusic, "Add to Queue") {
                    vm.playback.addToQueue(song, overrides[song.id])
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.PlaylistAdd, "Add to Playlist") {
                    pickPlaylistFor = song
                    vm.closeSongMenu()
                }
                MenuOption(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                ) {
                    vm.toggleFavorite(song.id)
                    vm.closeSongMenu()
                }
                if (playlistId != null) {
                    MenuOption(Icons.Filled.Image, "Set as Playlist Cover") {
                        vm.setPlaylistCoverToUri(playlistId, artworkFor(song.id, song.albumId, overrides))
                        vm.closeSongMenu()
                    }
                }
                MenuOption(Icons.Filled.AddPhotoAlternate, "Change Artwork") {
                    artworkSong = song
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.Edit, "Edit All Metadata") {
                    editMetadataFor = song
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.Info, "Song Details") {
                    detailsFor = song
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.Share, "Share Song") {
                    shareSong(context, song)
                    vm.closeSongMenu()
                }
                MenuOption(Icons.Filled.Notifications, "Set as Ringtone") {
                    setAsRingtone(context, song)
                    vm.closeSongMenu()
                }
                if (playlistId != null) {
                    MenuOption(Icons.Filled.RemoveCircleOutline, "Remove from Playlist") {
                        vm.removeSongFromPlaylist(playlistId, song.id)
                        vm.closeSongMenu()
                    }
                }
                MenuOption(Icons.Filled.Delete, "Delete Song") {
                    deleteFor = song
                    vm.closeSongMenu()
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    pickPlaylistFor?.let { song ->
        PickPlaylistDialog(
            playlists = playlists,
            onPick = { id ->
                vm.addSongsToPlaylist(id, listOf(song.id))
                pickPlaylistFor = null
            },
            onDismiss = { pickPlaylistFor = null },
        )
    }

    artworkSong?.let { song ->
        ArtworkEditorDialog(
            title = "Song image",
            hasCustomArtwork = overrides.containsKey(song.id),
            onPickFromGallery = {
                pendingArtworkSongId = song.id
                artworkSong = null
                artworkPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onLinkSubmit = { link, onDone ->
                vm.setSongArtworkFromLink(song.id, link) { error ->
                    onDone(error)
                    showArtworkResult(context, error)
                }
            },
            onReset = { vm.resetSongArtwork(song.id) },
            onDismiss = { artworkSong = null },
        )
    }

    detailsFor?.let { song ->
        AlertDialog(
            onDismissRequest = { detailsFor = null },
            containerColor = MusoColors.Background,
            title = { Text("Song details", color = MusoColors.TextPrimary) },
            text = {
                Column {
                    DetailLine("Title", song.title)
                    DetailLine("Artist", song.artist)
                    DetailLine("Album", song.album)
                    DetailLine("Album Artist", song.albumArtist.ifBlank { "Not set" })
                    DetailLine("Genre", song.genre.ifBlank { "Not set" })
                    DetailLine("Year", song.year.ifBlank { "Not set" })
                    DetailLine("Track", song.track.ifBlank { "Not set" })
                    DetailLine("Composer", song.composer.ifBlank { "Not set" })
                    DetailLine("Duration", formatDuration(song.durationMs))
                    DetailLine("Size", formatSize(song.sizeBytes))
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsFor = null }) {
                    Text("Close", color = MusoColors.TextPrimary)
                }
            },
        )
    }

    editMetadataFor?.let { song ->
        SongMetadataEditorDialog(
            song = song,
            onSave = { metadata, allArtistTracks ->
                if (allArtistTracks) vm.renameArtistEverywhere(song.artist, metadata.artist)
                vm.updateSongMetadata(song.id, metadata)
                editMetadataFor = null
            },
            onReset = { vm.resetSongMetadata(song.id); editMetadataFor = null },
            onDismiss = { editMetadataFor = null },
        )
    }

    deleteFor?.let { song ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            containerColor = MusoColors.Background,
            title = { Text("Delete song?", color = MusoColors.TextPrimary) },
            text = {
                Text(
                    "\"${song.title}\" will be deleted from your phone. The original audio file is removed and cannot be recovered.",
                    color = MusoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteOriginal(context, song, vm, deleteConfirmLauncher)
                    deleteFor = null
                }) {
                    Text("Delete", color = MusoColors.TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteFor = null }) {
                    Text("Cancel", color = MusoColors.TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SongMetadataEditorDialog(
    song: Song,
    onSave: (SongMetadata, Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(song.id) { mutableStateOf(song.title) }
    var artist by remember(song.id) { mutableStateOf(song.artist) }
    var album by remember(song.id) { mutableStateOf(song.album) }
    var albumArtist by remember(song.id) { mutableStateOf(song.albumArtist) }
    var genre by remember(song.id) { mutableStateOf(song.genre) }
    var year by remember(song.id) { mutableStateOf(song.year) }
    var track by remember(song.id) { mutableStateOf(song.track) }
    var composer by remember(song.id) { mutableStateOf(song.composer) }
    var applyArtistToAll by remember(song.id) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MusoColors.Background,
        title = { Text("Edit song metadata", color = MusoColors.TextPrimary) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                MetadataField("Title", title) { title = it }
                MetadataField("Artist", artist) { artist = it }
                MetadataField("Album", album) { album = it }
                MetadataField("Album Artist", albumArtist) { albumArtist = it }
                MetadataField("Genre", genre) { genre = it }
                MetadataField("Year", year) { year = it }
                MetadataField("Track number", track) { track = it }
                MetadataField("Composer", composer) { composer = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = applyArtistToAll, onCheckedChange = { applyArtistToAll = it })
                    Text("Rename this artist on all matching songs", color = MusoColors.TextPrimary, fontSize = 12.sp)
                }
                Text("Changes are saved in Muso Player and appear across its screens. Original audio tags are not rewritten.", color = MusoColors.TextSecondary, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(SongMetadata(title.trim(), artist.trim(), album.trim(), albumArtist.trim(), genre.trim(), year.trim(), track.trim(), composer.trim()), applyArtistToAll)
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun MetadataField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
}

@Composable
private fun MenuOption(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MusoColors.TextPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = MusoColors.TextPrimary, fontSize = 15.sp)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, color = MusoColors.TextSecondary, fontSize = 12.sp)
        Text(value, color = MusoColors.TextPrimary, fontSize = 15.sp)
    }
}

/** Sets the song as the phone's default ringtone. Needs the "Modify system settings" permission. */
private fun setAsRingtone(context: Context, song: Song) {
    if (!android.provider.Settings.System.canWrite(context)) {
        Toast.makeText(
            context,
            "Allow 'Modify system settings' for Muso, then tap Set as Ringtone again.",
            Toast.LENGTH_LONG,
        ).show()
        val intent = Intent(
            android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return
    }
    val uri = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, song.id)
    try {
        android.media.RingtoneManager.setActualDefaultRingtoneUri(
            context,
            android.media.RingtoneManager.TYPE_RINGTONE,
            uri,
        )
        Toast.makeText(context, "Ringtone set: ${song.title}", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Could not set this as ringtone.", Toast.LENGTH_SHORT).show()
    }
}

private fun shareSong(context: Context, song: Song) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, Uri.parse(song.contentUri))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share song"))
}

/**
 * Deletes the original audio file from storage.
 * Android 11+ shows the system confirmation through MediaStore.createDeleteRequest.
 * Older versions delete directly, and the app then rescans the library.
 */
private fun deleteOriginal(
    context: Context,
    song: Song,
    vm: MusoViewModel,
    launcher: androidx.activity.result.ActivityResultLauncher<androidx.activity.result.IntentSenderRequest>,
) {
    val uri = Uri.parse(song.contentUri)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val sender = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri)).intentSender
        launcher.launch(IntentSenderRequest.Builder(sender).build())
    } else {
        val rows = runCatching { context.contentResolver.delete(uri, null, null) }.getOrDefault(0)
        if (rows > 0) {
            vm.refreshLibrary()
            Toast.makeText(context, "Song deleted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Could not delete this song", Toast.LENGTH_SHORT).show()
        }
    }
}
