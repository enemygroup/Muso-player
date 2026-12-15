package com.musoplayer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musoplayer.app.R
import com.musoplayer.app.model.Song
import com.musoplayer.app.player.PlaybackUiState
import com.musoplayer.app.repository.LibraryState
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.animation.entranceAnimation
import com.musoplayer.app.ui.animation.pressScale
import com.musoplayer.app.ui.theme.MusoPalette
import com.musoplayer.app.ui.theme.neumorphic
import com.musoplayer.app.utils.albumArtUri
import com.musoplayer.app.utils.formatDuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer

/** Artwork for a song: the user's custom artwork if set, otherwise the album art. */
fun artworkFor(songId: Long, albumId: Long, overrides: Map<Long, String>): String =
    overrides[songId] ?: albumArtUri(albumId)

@Composable
fun SongArtwork(
    artworkUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    AsyncImage(
        model = artworkUri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        fallback = painterResource(R.drawable.muso_logo),
        error = painterResource(R.drawable.muso_logo),
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.dp, MusoColors.Border, shape),
    )
}

/** Translucent glass card with a soft white border. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // A clickable card sinks slightly when pressed, like a physical button.
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.97f else 1f,
        label = "card-press",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .neumorphic(corner = 18.dp, depth = 6.dp)
            .clip(RoundedCornerShape((18f * MusoPalette.cornerScale).dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = source, indication = null, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(if (MusoPalette.compact) 10.dp else 16.dp),
        content = content,
    )
}

@Composable
fun SectionHeader(title: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = MusoColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MusoColors.TextSecondary)
            }
        }
    }
}

@Composable
fun EmptyMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = MusoColors.TextSecondary, fontSize = 14.sp)
    }
}

/** Shows the right state for the library: permission prompt, loading, error, or the content. */
@Composable
fun LibraryGate(
    state: LibraryState,
    onRequestPermission: () -> Unit,
    content: @Composable () -> Unit,
) {
    when (state) {
        is LibraryState.Ready -> content()
        LibraryState.PermissionDenied -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MusoColors.TextPrimary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                "Allow music access to see the songs on your device.",
                color = MusoColors.TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = MusoColors.Highlight, contentColor = MusoColors.Background),
            ) {
                Text("Allow")
            }
        }
        is LibraryState.Error -> EmptyMessage("Could not load music: ${state.message}")
        LibraryState.Idle, LibraryState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MusoColors.TextPrimary)
        }
    }
}

@Composable
fun SongRow(
    song: Song,
    artworkUri: String?,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onHold: (() -> Unit)? = null,
    onSwipeDismiss: (() -> Unit)? = null,
    entranceIndex: Int = -1,
    trailing: @Composable () -> Unit = {},
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val gesture = if (onHold != null) {
        Modifier.holdOrTap(
            holdMillis = 1000L,
            onTap = onClick,
            onHold = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onHold()
            },
            onSwipe = onSwipeDismiss,
        )
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (entranceIndex >= 0) Modifier.entranceAnimation(entranceIndex) else Modifier)
            // Outer padding leaves room for the neumorphic shadow to show.
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .then(if (isCurrent) Modifier.neumorphic(corner = 14.dp, depth = 4.dp) else Modifier)
            .clip(RoundedCornerShape(14.dp))
            .then(gesture)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SongArtwork(artworkUri, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = MusoColors.TextPrimary,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${song.artist} • ${formatDuration(song.durationMs)}",
                color = MusoColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

/** Play All and Shuffle buttons, shared by Home, Album, Artist, Playlist and Downloads. */
@Composable
fun PlayActionRow(enabled: Boolean, onPlayAll: () -> Unit, onShuffle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onPlayAll,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = MusoColors.Highlight,
                contentColor = MusoColors.Background,
                disabledContainerColor = Color(0x33FFFFFF),
                disabledContentColor = MusoColors.TextSecondary,
            ),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Play All")
        }
        OutlinedButton(
            onClick = onShuffle,
            enabled = enabled,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
        ) {
            Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Shuffle")
        }
    }
}

@Composable
fun MusoTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MusoColors.TextPrimary,
                )
            }
        } else {
            Spacer(Modifier.width(48.dp))
        }
        Text(
            text = title,
            color = MusoColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(content = actions)
    }
}

@Composable
fun MiniPlayer(
    state: PlaybackUiState,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    animation: com.musoplayer.app.animation.AnimationSettings? = null,
) {
    GlassCard(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        onClick = onOpen,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                if (animation != null && animation.enabled && animation.applyMiniPlayer) {
                    com.musoplayer.app.ui.animation.MusoVisualizer(
                        settings = animation,
                        isPlaying = state.isPlaying,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                SongArtwork(state.artworkUri, 44.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    state.title,
                    color = MusoColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    state.artist,
                    color = MusoColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggle) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = MusoColors.TextPrimary,
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = MusoColors.TextPrimary)
            }
        }
    }
}

/** Single text field dialog used for create and rename. */
@Composable
fun TextInputDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = MusoColors.TextPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MusoColors.TextPrimary,
                    unfocusedTextColor = MusoColors.TextPrimary,
                    focusedBorderColor = MusoColors.TextPrimary,
                    unfocusedBorderColor = MusoColors.Border,
                    cursorColor = MusoColors.TextPrimary,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }) {
                Text(confirmLabel, color = MusoColors.TextPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MusoColors.TextSecondary)
            }
        },
    )
}
