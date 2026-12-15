package com.musoplayer.app.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

/**
 * Small squish when a button or card is pressed. It only watches the touch,
 * so taps still reach the clickable underneath.
 */
@Composable
fun Modifier.pressScale(pressedScale: Float = 0.96f): Modifier {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(pressedScale) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                scope.launch { scale.animateTo(pressedScale, tween(90)) }
                waitForUpOrCancellation()
                scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
            }
        }
}

/**
 * Album art motion: the art turns slowly while music plays and stops when paused.
 * The beat value (0..1, from the real audio level) gives a small pulse on each beat.
 */
@Composable
fun Modifier.artMotion(isPlaying: Boolean, beat: Float, enabled: Boolean = true): Modifier {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, enabled) {
        if (isPlaying && enabled) {
            while (true) {
                angle.animateTo(angle.value + 360f, tween(24000, easing = LinearEasing))
            }
        }
    }
    val pulse = if (enabled && isPlaying) 1f + beat.coerceIn(0f, 1f) * 0.035f else 1f
    val rotation = angle.value % 360f
    return this.graphicsLayer {
        rotationZ = rotation
        scaleX = pulse
        scaleY = pulse
    }
}
