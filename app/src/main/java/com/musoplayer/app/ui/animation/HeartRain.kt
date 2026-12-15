package com.musoplayer.app.ui.animation

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.sin
import kotlin.random.Random

private val HEART_COLORS = listOf(
    Color(0xFFFF304F), // red
    Color(0xFFFF5DA8), // pink
    Color(0xFFFFA53F), // orange
    Color(0xFFFFD84A), // yellow
    Color(0xFF3DE0FF), // cyan
    Color(0xFFB56CFF), // purple
    Color(0xFF5CFF9D), // green
    Color(0xFFFFFFFF), // white
)

private class Heart(
    val spawnMs: Long,
    val durationMs: Long,
    val startX: Float,
    val driftDp: Float,
    val sizeDp: Float,
    val color: Color,
    val phase: Float,
)

/** Holds the falling hearts. Each tap calls burst(). */
class HeartRainState {

    private val hearts = mutableStateListOf<Heart>()

    val count: Int get() = hearts.size

    /** One big heart plus a shower of small ones, all in random colors. */
    fun burst() {
        val now = System.currentTimeMillis()
        hearts += Heart(
            spawnMs = now,
            durationMs = Random.nextLong(5200L, 6400L),
            startX = Random.nextFloat() * 0.8f + 0.1f,
            driftDp = Random.nextFloat() * 26f + 8f,
            sizeDp = Random.nextFloat() * 26f + 50f,
            color = HEART_COLORS.random(),
            phase = Random.nextFloat() * 6.28f,
        )
        repeat(Random.nextInt(8, 13)) {
            hearts += Heart(
                spawnMs = now + Random.nextLong(0L, 260L),
                durationMs = Random.nextLong(3800L, 5200L),
                startX = Random.nextFloat() * 0.9f + 0.05f,
                driftDp = Random.nextFloat() * 22f + 4f,
                sizeDp = Random.nextFloat() * 12f + 12f,
                color = HEART_COLORS.random(),
                phase = Random.nextFloat() * 6.28f,
            )
        }
    }

    internal fun cleanup(now: Long) {
        hearts.removeAll { now - it.spawnMs > it.durationMs }
    }

    internal fun drawHearts(scope: DrawScope, now: Long) {
        hearts.forEach { h ->
            val t = now - h.spawnMs
            if (t < 0L || t > h.durationMs) return@forEach
            val p = t.toFloat() / h.durationMs.toFloat()

            val px = scope.run { h.sizeDp.dp.toPx() }
            val scale = 0.75f + 0.85f * p              // grows as it falls
            val side = px * scale
            val driftPx = scope.run { h.driftDp.dp.toPx() }

            val x = scope.size.width * h.startX + sin(p * 9.4f + h.phase) * driftPx - side / 2f
            val y = -side + (scope.size.height + side) * p   // slow fall, top to bottom
            val alpha = if (p > 0.8f) ((1f - p) / 0.2f).coerceIn(0f, 1f) else 1f

            scope.drawPath(
                path = heartPath(x, y, side),
                color = h.color,
                alpha = alpha,
            )
        }
    }
}

private fun heartPath(left: Float, top: Float, s: Float): Path {
    fun x(n: Float) = left + n * s
    fun y(n: Float) = top + n * s
    return Path().apply {
        moveTo(x(0.5f), y(0.9f))
        cubicTo(x(0.15f), y(0.65f), x(0.0f), y(0.45f), x(0.0f), y(0.3f))
        cubicTo(x(0.0f), y(0.12f), x(0.15f), y(0.0f), x(0.3f), y(0.0f))
        cubicTo(x(0.4f), y(0.0f), x(0.47f), y(0.05f), x(0.5f), y(0.15f))
        cubicTo(x(0.53f), y(0.05f), x(0.6f), y(0.0f), x(0.7f), y(0.0f))
        cubicTo(x(0.85f), y(0.0f), x(1.0f), y(0.12f), x(1.0f), y(0.3f))
        cubicTo(x(1.0f), y(0.45f), x(0.85f), y(0.65f), x(0.5f), y(0.9f))
        close()
    }
}

@Composable
fun rememberHeartRainState(): HeartRainState = remember { HeartRainState() }

/**
 * Full-screen overlay that draws the falling hearts. It does not block touches.
 * The frame loop runs only while hearts are on screen, to save battery.
 */
@Composable
fun HeartRainOverlay(state: HeartRainState, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state) {
        snapshotFlow { state.count }.collectLatest { count ->
            while (state.count > 0) {
                withFrameMillis { }
                now = System.currentTimeMillis()
                state.cleanup(now)
            }
        }
    }

    Canvas(modifier = modifier) {
        state.drawHearts(this, now)
    }
}
