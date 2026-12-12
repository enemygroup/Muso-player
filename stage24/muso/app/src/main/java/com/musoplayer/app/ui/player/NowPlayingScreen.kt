package com.musoplayer.app.ui.player

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.ArtworkEditorDialog
import com.musoplayer.app.ui.components.NeumorphicIconButton
import com.musoplayer.app.ui.components.NeumorphicSlider
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.components.showArtworkResult
import com.musoplayer.app.ui.playlist.PickPlaylistDialog
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.theme.neumorphic
import com.musoplayer.app.utils.formatDuration

@Composable
fun NowPlayingScreen(
    vm: MusoViewModel,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val state by vm.playback.state.collectAsStateWithLifecycle()
    val favorites by vm.favoriteIds.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showArtworkEditor by remember { mutableStateOf(false) }
    // Song whose image is being picked from the gallery. Set just before the picker opens.
    var pendingSongId by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val animation by vm.animationSettings.collectAsStateWithLifecycle()
    val artworkPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = pendingSongId
        pendingSongId = null
        if (uri != null && id != null) {
            vm.setSongArtworkFromUri(id, uri) { error -> showArtworkResult(context, error) }
        }
    }
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val songId = state.songId
    val durationMs = state.durationMs.coerceAtLeast(1L)
    val shownPosition = dragFraction?.let { (it * durationMs).toLong() } ?: state.positionMs
    val isFavorite = songId != null && songId in favorites

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MusoColors.TextPrimary)
            }
            Text(
                "Now Playing",
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { if (songId != null) vm.toggleFavorite(songId) },
                enabled = songId != null,
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = MusoColors.TextPrimary,
                )
            }
        }

        if (songId == null) {
            Spacer(Modifier.height(80.dp))
            Text(
                "Nothing is playing yet. Pick a song from Home.",
                color = MusoColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            return@Column
        }

        Spacer(Modifier.height(20.dp))
        Box(modifier = Modifier.size(320.dp), contentAlignment = Alignment.Center) {
            if (animation.enabled && animation.applyNowPlaying) {
                com.musoplayer.app.ui.animation.MusoVisualizer(
                    settings = animation,
                    isPlaying = state.isPlaying,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            SongArtwork(state.artworkUri, 280.dp, shape = CircleShape)
        }
        Spacer(Modifier.height(24.dp))

        Text(
            state.title,
            color = MusoColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            state.artist,
            color = MusoColors.TextSecondary,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(20.dp))

        NeumorphicSlider(
            value = (shownPosition.toFloat() / durationMs).coerceIn(0f, 1f),
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let { vm.playback.seekTo((it * durationMs).toLong()) }
                dragFraction = null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(shownPosition), color = MusoColors.TextSecondary, fontSize = 12.sp)
            Text(formatDuration(state.durationMs), color = MusoColors.TextSecondary, fontSize = 12.sp)
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeumorphicIconButton(
                icon = Icons.Filled.Shuffle,
                contentDescription = "Shuffle",
                onClick = { vm.playback.toggleShuffle() },
                tint = if (state.shuffleEnabled) MusoColors.TextPrimary else MusoColors.TextSecondary,
            )
            IconButton(onClick = { vm.playback.previous() }) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = MusoColors.TextPrimary, modifier = Modifier.size(36.dp))
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .neumorphic(corner = 36.dp, depth = 8.dp)
                    .clip(CircleShape)
                    .clickable { vm.playback.togglePlayPause() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = MusoColors.TextPrimary,
                    modifier = Modifier.size(36.dp),
                )
            }
            IconButton(onClick = { vm.playback.next() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = MusoColors.TextPrimary, modifier = Modifier.size(36.dp))
            }
            NeumorphicIconButton(
                icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                contentDescription = "Repeat",
                onClick = { vm.playback.cycleRepeatMode() },
                tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) MusoColors.TextSecondary else MusoColors.TextPrimary,
            )
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { showPicker = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
            ) {
                Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add to Playlist")
            }
            OutlinedButton(
                onClick = onOpenQueue,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
            ) {
                Icon(Icons.Filled.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Queue")
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { showArtworkEditor = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
        ) {
            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Change Image")
        }
    }

    if (showArtworkEditor && songId != null) {
        ArtworkEditorDialog(
            title = "Song image",
            hasCustomArtwork = overrides.containsKey(songId),
            onPickFromGallery = {
                pendingSongId = songId
                showArtworkEditor = false
                artworkPicker.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onLinkSubmit = { link, onDone ->
                vm.setSongArtworkFromLink(songId, link) { error ->
                    onDone(error)
                    showArtworkResult(context, error)
                }
            },
            onReset = { vm.resetSongArtwork(songId) },
            onDismiss = { showArtworkEditor = false },
        )
    }

    if (showPicker && songId != null) {
        PickPlaylistDialog(
            playlists = playlists,
            onPick = { playlistId ->
                vm.addSongsToPlaylist(playlistId, listOf(songId))
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}
