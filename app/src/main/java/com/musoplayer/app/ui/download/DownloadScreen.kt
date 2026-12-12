package com.musoplayer.app.ui.download

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.LibraryGate
import com.musoplayer.app.ui.components.PlayActionRow
import com.musoplayer.app.ui.components.SongRow
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.utils.formatSize
import kotlin.random.Random

/**
 * Offline songs on this device, with storage info and play/pause per song.
 * Importing files and deleting songs are not in this stage yet.
 */
@Composable
fun DownloadScreen(vm: MusoViewModel, onRequestPermission: () -> Unit) {
    val library by vm.library.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()
    val totalBytes = remember(songs) { songs.sumOf { it.sizeBytes } }

    LibraryGate(library, onRequestPermission) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Downloads", color = MusoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("Offline music on this device", color = MusoColors.TextSecondary, fontSize = 13.sp)
                }
            }
            item {
                GlassCard {
                    Text("Storage", color = MusoColors.TextSecondary, fontSize = 13.sp)
                    Text(
                        "${songs.size} songs • ${formatSize(totalBytes)}",
                        color = MusoColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                    )
                }
            }
            if (songs.isEmpty()) {
                item { EmptyMessage("No offline songs found.") }
            } else {
                item {
                    PlayActionRow(
                        enabled = true,
                        onPlayAll = { vm.playback.playQueue(songs, 0, false, overrides) },
                        onShuffle = { vm.playback.playQueue(songs, Random.nextInt(songs.size), true, overrides) },
                    )
                }
                itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                    val isCurrent = song.id == playback.songId
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { vm.openSongMenu(song) },
                        isCurrent = isCurrent,
                        onClick = {
                            if (isCurrent) vm.playback.togglePlayPause()
                            else vm.playback.playQueue(songs, index, false, overrides)
                        },
                        trailing = {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatSize(song.sizeBytes), color = MusoColors.TextSecondary, fontSize = 11.sp)
                                IconButton(onClick = {
                                    if (isCurrent) vm.playback.togglePlayPause()
                                    else vm.playback.playQueue(songs, index, false, overrides)
                                }) {
                                    Icon(
                                        if (isCurrent && playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Play or pause",
                                        tint = MusoColors.TextPrimary,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
