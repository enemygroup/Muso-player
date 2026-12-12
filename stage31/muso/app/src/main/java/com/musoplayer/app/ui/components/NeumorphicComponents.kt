package com.musoplayer.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.theme.neumorphic

/** A raised neumorphic pill/rounded button with a text label. */
@Composable
fun NeumorphicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .neumorphic(corner = 16.dp, depth = 5.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) MusoColors.TextPrimary else MusoColors.TextSecondary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

/** A round raised icon button, used for shuffle, repeat and similar controls. */
@Composable
fun NeumorphicIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color = MusoColors.TextPrimary,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 2))
            .neumorphic(corner = size / 2, depth = 5.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/**
 * A slider with an inset (pressed-in) track and a raised thumb.
 * [value] is 0..1. Callbacks follow the same contract as Material's Slider.
 */
@Composable
fun NeumorphicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    thumbSize: Dp = 20.dp,
    trackHeight: Dp = 8.dp,
) {
    val density = LocalDensity.current
    var widthPx by remember { mutableFloatStateOf(0f) }
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val thumbPx = with(density) { thumbSize.toPx() }

    fun fractionAt(x: Float): Float {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        return ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thumbSize)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        currentOnChange(fractionAt(offset.x))
                        currentOnFinished()
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> currentOnChange(fractionAt(offset.x)) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnChange(fractionAt(change.position.x))
                    },
                    onDragEnd = { currentOnFinished() },
                    onDragCancel = { currentOnFinished() },
                )
            },
    ) {
        val track = with(density) { trackHeight.toPx() }
        // Inset track: a darker well with a light edge along the top.
        Canvas(modifier = Modifier.fillMaxWidth().height(thumbSize)) {
            val y = (size.height - track) / 2f
            val radius = CornerRadius(track / 2f, track / 2f)
            drawRoundRect(
                color = MusoColors.DarkShadow,
                topLeft = Offset(thumbPx / 2f, y),
                size = Size(size.width - thumbPx, track),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = MusoColors.LightShadow,
                topLeft = Offset(thumbPx / 2f, y + 1f),
                size = Size(size.width - thumbPx, track - 1f),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = MusoColors.Background,
                topLeft = Offset(thumbPx / 2f, y + 1f),
                size = Size(size.width - thumbPx, track - 2f),
                cornerRadius = radius,
            )
            // Filled part of the track.
            val usable = size.width - thumbPx
            val filled = usable * value.coerceIn(0f, 1f)
            if (filled > 0f) {
                drawRoundRect(
                    color = MusoColors.TextPrimary,
                    topLeft = Offset(thumbPx / 2f, y + 2f),
                    size = Size(filled, track - 4f),
                    cornerRadius = CornerRadius((track - 4f) / 2f, (track - 4f) / 2f),
                )
            }
        }
        // Raised thumb.
        val thumbX = (widthPx - thumbPx).coerceAtLeast(0f) * value.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .padding(start = with(density) { thumbX.toDp() })
                .size(thumbSize)
                .clip(RoundedCornerShape(thumbSize / 2))
                .neumorphic(corner = thumbSize / 2, depth = 3.dp),
        )
    }
}
