package com.musoplayer.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A short tap calls onTap. Holding still for holdMillis calls onHold.
 * A deliberate left-to-right swipe calls onSwipe; vertical scrolling remains available.
 */
@Composable
fun Modifier.holdOrTap(holdMillis: Long, onTap: () -> Unit, onHold: () -> Unit, onSwipe: (() -> Unit)? = null): Modifier {
    val slop = LocalViewConfiguration.current.touchSlop
    return this.pointerInput(holdMillis, slop, onSwipe) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val start = System.currentTimeMillis()
            var held = false
            var lifted = false
            var moved = false
            var swipeHandled = false
            var totalX = 0f
            while (!lifted && !moved) {
                val remaining = holdMillis - (System.currentTimeMillis() - start)
                if (remaining <= 0L) {
                    held = true
                    break
                }
                val event = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                if (event == null) {
                    held = true
                    break
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                if (!change.pressed) {
                    lifted = true
                } else {
                    val delta = change.position - change.previousPosition
                    totalX += delta.x
                    val totalY = change.position.y - down.position.y
                    val swipeThreshold = 80.dp.toPx()
                    if (onSwipe != null && totalX >= swipeThreshold && abs(totalX) > abs(totalY) * 1.25f) {
                        swipeHandled = true
                        moved = true
                        onSwipe()
                    } else if (
                        abs(totalY) > slop ||
                        (onSwipe == null && abs(totalX) > slop) ||
                        (onSwipe != null && totalX < -slop)
                    ) {
                        moved = true
                    }
                }
            }
            if (held) {
                onHold()
                waitForUpOrCancellation()
            } else if (lifted && !swipeHandled) {
                onTap()
            }
        }
    }
}
