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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
    val songs by vm.songs.collectAsStateWithLifecycle()
    val favorites by vm.favoriteIds.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showArtworkEditor by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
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
    var heartDropTrigger by remember { mutableStateOf(0) }
    val heartDropProgress = remember { Animatable(0f) }
    LaunchedEffect(heartDropTrigger) {
        if (heartDropTrigger > 0) {
            heartDropProgress.snapTo(0f)
            heartDropProgress.animateTo(1f, animationSpec = tween(durationMillis = 720))
            heartDropProgress.snapTo(0f)
        }
    }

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
                onClick = {
                    if (songId != null) {
                        if (!isFavorite) heartDropTrigger++
                        vm.toggleFavorite(songId)
                    }
                },
                enabled = songId != null,
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFFFF304F) else MusoColors.TextPrimary,
                )
            }
            IconButton(
                onClick = { songs.firstOrNull { it.id == songId }?.let { song -> vm.openSongMenu(song) } },
                enabled = songId != null,
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More song options", tint = MusoColors.TextPrimary)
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
            if (heartDropProgress.value > 0f) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFFF304F),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            val progress = heartDropProgress.value
                            translationY = progress * 145.dp.toPx()
                            scaleX = 0.45f + progress * 1.45f
                            scaleY = 0.45f + progress * 1.45f
                            alpha = 1f - progress
                        }
                        .size(48.dp),
                )
            }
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { showSleepTimer = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary)) {
                Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp)); Text("Sleep Timer")
            }
        }
        LyricsSection(songId = songId, positionMs = state.positionMs)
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

    if (showSleepTimer) {
        var minutes by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            containerColor = MusoColors.CardBackground,
            title = { Text("Sleep timer", color = MusoColors.TextPrimary) },
            text = {
                Column {
                    Text("Pause music automatically after", color = MusoColors.TextSecondary)
                    OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter(Char::isDigit).take(3) }, label = { Text("Minutes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Text("Choose 1–180 minutes", color = MusoColors.TextSecondary, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { minutes.toIntOrNull()?.takeIf { it in 1..180 }?.let(vm.playback::startSleepTimer); showSleepTimer = false }) { Text("Start") } },
            dismissButton = { Row { TextButton(onClick = { vm.playback.cancelSleepTimer(); showSleepTimer = false }) { Text("Cancel timer") }; TextButton(onClick = { showSleepTimer = false }) { Text("Close") } } },
        )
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


@Composable
private fun LyricsSection(songId: Long, positionMs: Long) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("muso_lyrics", android.content.Context.MODE_PRIVATE) }
    var raw by remember(songId) { mutableStateOf(prefs.getString(songId.toString(), "").orEmpty()) }
    var editing by remember { mutableStateOf(false) }
    val lines = remember(raw) { parseLrc(raw) }
    val active = lines.indexOfLast { it.first <= positionMs }.coerceAtLeast(-1)
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("LYRICS", color = MusoColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { editing = true }) { Text(if (raw.isBlank()) "Add LRC" else "Edit lyrics", color = MusoColors.TextPrimary) }
        }
        if (lines.isEmpty()) {
            Text("No synced lyrics yet. Add timestamped .LRC text.", color = MusoColors.TextSecondary, fontSize = 13.sp)
        } else {
            val start = (active - 2).coerceAtLeast(0)
            lines.drop(start).take(5).forEachIndexed { offset, line ->
                Text(line.second, color = if (start + offset == active) MusoColors.TextPrimary else MusoColors.TextSecondary, fontSize = if (start + offset == active) 18.sp else 14.sp, fontWeight = if (start + offset == active) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
    if (editing) {
        var draft by remember { mutableStateOf(raw) }
        AlertDialog(
            onDismissRequest = { editing = false }, containerColor = MusoColors.CardBackground,
            title = { Text("Synced lyrics (.LRC)", color = MusoColors.TextPrimary) },
            text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth().height(240.dp), placeholder = { Text("[00:12.00]First lyric line") }, minLines = 6) },
            confirmButton = { TextButton(onClick = { raw = draft; prefs.edit().putString(songId.toString(), draft).apply(); editing = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
        )
    }
}

private fun parseLrc(raw: String): List<Pair<Long, String>> {
    val regex = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]\\s*(.*)")
    return raw.lineSequence().mapNotNull { line ->
        val match = regex.matchEntire(line.trim()) ?: return@mapNotNull null
        val min = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
        val sec = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
        val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        (min * 60_000L + sec * 1_000L + fraction) to match.groupValues[4]
    }.sortedBy { it.first }.toList()
}
