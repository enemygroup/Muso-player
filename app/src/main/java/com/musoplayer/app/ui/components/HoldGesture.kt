package com.musoplayer.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A short tap calls onTap. Holding still for holdMillis calls onHold.
 * Moving the finger too far cancels both, so scrolling a list never opens the menu.
 */
@Composable
fun Modifier.holdOrTap(holdMillis: Long, onTap: () -> Unit, onHold: () -> Unit): Modifier {
    val slop = LocalViewConfiguration.current.touchSlop
    return this.pointerInput(holdMillis, slop) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val start = System.currentTimeMillis()
            var held = false
            var lifted = false
            var moved = false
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
                } else if ((change.position - down.position).getDistance() > slop) {
                    moved = true
                }
            }
            if (held) {
                onHold()
                waitForUpOrCancellation()
            } else if (lifted) {
                onTap()
            }
        }
    }
}
