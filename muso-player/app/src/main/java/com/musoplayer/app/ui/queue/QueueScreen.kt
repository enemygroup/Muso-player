package com.musoplayer.app.ui.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.MusoTopBar
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.theme.neumorphic
import kotlin.math.roundToInt

@Composable
fun QueueScreen(vm: MusoViewModel, onBack: () -> Unit) {
    val state by vm.playback.state.collectAsStateWithLifecycle()

    // Drag state. Only the dragged row moves on screen; the queue is reordered once, on release.
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var stepPx by remember { mutableFloatStateOf(0f) }
    val spacingPx = with(LocalDensity.current) { 6.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        MusoTopBar(title = "Queue", onBack = onBack) {
            TextButton(onClick = { vm.playback.clearQueue() }, enabled = state.queue.isNotEmpty()) {
                Text("Clear", color = MusoColors.TextPrimary)
            }
        }

        if (state.queue.isEmpty()) {
            EmptyMessage("The queue is empty.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                itemsIndexed(state.queue) { index, item ->
                    if (index == state.currentIndex) {
                        SectionLabel("Currently Playing")
                    }
                    if (index == state.currentIndex + 1) {
                        SectionLabel("Next Up")
                    }
                    QueueRow(
                        item = item,
                        isCurrent = index == state.currentIndex,
                        isDragging = dragIndex == index,
                        dragOffsetPx = if (dragIndex == index) dragPx else 0f,
                        onPlay = { vm.playback.playAt(index) },
                        onRemove = { vm.playback.removeAt(index) },
                        onHeight = { heightPx -> stepPx = heightPx + spacingPx },
                        onDragStart = {
                            dragIndex = index
                            dragPx = 0f
                        },
                        onDrag = { amount -> dragPx += amount },
                        onDragEnd = {
                            val from = dragIndex
                            val steps = if (stepPx > 0f) (dragPx / stepPx).roundToInt() else 0
                            val to = (from + steps).coerceIn(0, state.queue.lastIndex)
                            dragIndex = -1
                            dragPx = 0f
                            if (from >= 0 && to != from) {
                                vm.playback.moveItem(from, to)
                            }
                        },
                        onDragCancel = {
                            dragIndex = -1
                            dragPx = 0f
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = MusoColors.TextSecondary,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun QueueRow(
    item: MediaItem,
    isCurrent: Boolean,
    isDragging: Boolean,
    dragOffsetPx: Float,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onHeight: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val metadata = item.mediaMetadata
    val currentDragStart by rememberUpdatedState(onDragStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentDragEnd by rememberUpdatedState(onDragEnd)
    val currentDragCancel by rememberUpdatedState(onDragCancel)
    val currentHeight by rememberUpdatedState(onHeight)

    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer { translationY = dragOffsetPx }
            .onSizeChanged { currentHeight(it.height.toFloat()) }
            .then(if (isCurrent) Modifier.clip(rowShape).neumorphic(corner = 14.dp, depth = 4.dp) else Modifier)
            .clip(rowShape)
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Drag handle: hold and move up or down to reorder.
        Box(
            modifier = Modifier
                .size(40.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { currentDragStart() },
                        onDragEnd = { currentDragEnd() },
                        onDragCancel = { currentDragCancel() },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            currentDrag(amount)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Menu, contentDescription = "Drag to reorder", tint = MusoColors.TextSecondary)
        }
        SongArtwork(metadata.artworkUri?.toString(), 44.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                metadata.title?.toString().orEmpty(),
                color = MusoColors.TextPrimary,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                metadata.artist?.toString().orEmpty(),
                color = MusoColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, contentDescription = "Remove from queue", tint = MusoColors.TextSecondary)
        }
    }
}
