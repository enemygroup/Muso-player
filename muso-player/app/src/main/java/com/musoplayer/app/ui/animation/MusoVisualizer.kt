package com.musoplayer.app.ui.animation

import androidx.compose.foundation.Canvas
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.musoplayer.app.animation.AnimationSettings
import com.musoplayer.app.audio.BeatAudioSession
import com.musoplayer.app.audio.BeatAudioMonitor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val TWO_PI = 6.2831855f

/**
 * Animated music visualizer. When Beat Sync is enabled it reacts to the active player audio
 * session; otherwise it uses its normal time-based motion. Capture is local to the device.
 */
@Composable
fun MusoVisualizer(
    settings: AnimationSettings,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val sessionId by BeatAudioSession.sessionId.collectAsState()
    val beatLevel by BeatAudioMonitor.level.collectAsState()
    val canCapture = ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    DisposableEffect(sessionId, isPlaying, settings.beatSync, canCapture) {
        val shouldCapture = settings.beatSync && isPlaying && canCapture && sessionId > 0
        if (shouldCapture) BeatAudioMonitor.acquire(sessionId)
        onDispose { if (shouldCapture) BeatAudioMonitor.release() }
    }
    val rate = settings.speed.coerceIn(0.1f, 3f) * (if (isPlaying) 1f else 0.35f)

    LaunchedEffect(rate) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            phase += (now - last) / 1_000_000_000f * 1.6f * rate
            last = now
        }
    }

    val alpha = (1f - settings.transparency.coerceIn(0f, 1f) * 0.8f).coerceIn(0.1f, 1f)
    val base = settings.color.color.copy(alpha = alpha)
    val scaleFactor = settings.size.coerceIn(0.3f, 2f)
    val intensity = settings.intensity.coerceIn(0f, 1f)
    val glow = settings.glow.coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        val p = phase
        scale(scaleFactor, scaleFactor, pivot = Offset(size.width / 2f, size.height / 2f)) {
            val beatBoost = if (settings.beatSync && isPlaying && canCapture) beatLevel * settings.beatSensitivity.coerceIn(0f, 1f) else 0f
            drawStyle(settings.style, p + beatBoost * 0.9f, base, (intensity * (1f + beatBoost * 0.9f)).coerceIn(0f, 1.8f), (glow + beatBoost * 0.5f).coerceIn(0f, 1.5f))
        }
    }
}

private fun amp(i: Int, p: Float): Float =
    (0.5f + 0.25f * sin(p * 1.3f + i * 0.7f) + 0.25f * sin(p * 2.1f - i * 1.1f)).coerceIn(0f, 1f)

/** Builds a smooth wave path. If closeTo is set, the path is closed down to that y, for filled waves. */
private fun wave(w: Float, points: Int, closeTo: Float?, yOf: (Float) -> Float): Path {
    val path = Path()
    for (j in 0..points) {
        val t = j.toFloat() / points
        val x = w * t
        val y = yOf(t)
        if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (closeTo != null) {
        path.lineTo(w, closeTo)
        path.lineTo(0f, closeTo)
        path.close()
    }
    return path
}

private fun DrawScope.drawStyle(style: Int, p: Float, c: Color, k: Float, g: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val m = min(w, h)
    val stroke = m * 0.012f
    val lineStyle = Stroke(width = stroke, cap = StrokeCap.Round)

    when (style) {
        0 -> { drawBars(24, p, c, k, g * 0.3f, mirror = false, minFrac = 0.08f) }
        1 -> { drawBars(32, p, c, k, 0f, mirror = false, minFrac = 0.03f) }
        2 -> { drawRadial(40, p, c, k, m) }
        3 -> { drawVerticalPulse(p, c, k) }
        4 -> { drawBars(28, p, c, k, g * 0.3f, mirror = true, minFrac = 0.06f) }
        5 -> {
            for (j in 0 until 4) {
                val path = wave(w, 90, null) { t ->
                    cy + sin(t * TWO_PI * (2 + j) + p * (1f + j * 0.4f) + j) * h * 0.16f * k * (1f - j * 0.15f)
                }
                drawPath(path, c.copy(alpha = c.alpha * (1f - j * 0.18f)), style = lineStyle)
            }
        }
        6 -> { drawBars(20, p, c, k, max(g, 0.6f), mirror = false, minFrac = 0.1f) }
        7 -> {
            val path = wave(w, 70, null) { t ->
                cy + (sin(t * TWO_PI * 3f + p) * 0.6f + sin(t * TWO_PI * 7f - p * 1.5f) * 0.3f) * h * 0.3f * k
            }
            drawPath(path, c, style = Stroke(width = stroke * 1.5f, cap = StrokeCap.Round))
        }
        8 -> { drawVinyl(p, c, m, stroke) }
        9 -> {
            rotate(degrees = p * 57.2958f, pivot = Offset(cx, cy)) {
                drawCover(c, m * 0.5f, Offset(cx, cy), stroke * 1.5f)
            }
        }
        10 -> {
            val sx = abs(cos(p)) * 0.8f + 0.2f
            scale(sx, 1f, pivot = Offset(cx, cy)) {
                drawCover(c, m * 0.5f, Offset(cx, cy), stroke * 1.5f)
            }
        }
        11 -> { drawCover(c, m * 0.5f, Offset(cx, cy + sin(p) * h * 0.05f * k), stroke * 1.5f) }
        12 -> {
            for (j in 0 until 3) {
                val t = (p / TWO_PI + j / 3f) % 1f
                drawCover(c.copy(alpha = c.alpha * (1f - t)), m * (0.3f + 0.6f * t), Offset(cx, cy), stroke)
            }
        }
        13 -> {
            val path = wave(w, 80, h) { t -> h * 0.8f + sin(t * TWO_PI * 2f + p) * h * 0.06f * k }
            drawPath(path, c.copy(alpha = c.alpha * 0.25f))
            drawPath(path, c, style = lineStyle)
        }
        14 -> {
            for (j in 0 until 2) {
                val path = wave(w, 80, h) { t ->
                    h * 0.75f + sin(t * TWO_PI * (1.5f + j) + p * (1f + j * 0.5f)) * h * 0.1f * k
                }
                drawPath(path, c.copy(alpha = c.alpha * (0.3f - j * 0.1f)))
            }
        }
        15 -> {
            for (j in 0 until 3) {
                val t = (p * 0.25f + j / 3f) % 1f
                drawCircle(
                    c.copy(alpha = c.alpha * (1f - t)),
                    radius = m * 0.05f + m * 0.45f * t,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
            }
        }
        16 -> {
            for (j in 0 until 40) {
                val x = w * ((j * 37) % 100) / 100f
                val t = (p * 0.15f * (1 + j % 4) + j * 0.07f) % 1f
                val y = h * (1f - t)
                drawCircle(
                    c.copy(alpha = c.alpha * (1f - t * 0.6f)),
                    radius = stroke * (1f + (j % 3)),
                    center = Offset(x, y),
                )
            }
        }
        17 -> {
            val r = m * (0.28f + 0.06f * k * (0.5f + 0.5f * sin(p * 2f)))
            drawCircle(c, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke * 2f))
        }
        18 -> {
            for (j in 0 until 24) {
                val rr = m * (0.12f + (j % 6) * 0.065f)
                val a = p * (0.6f + (j % 3) * 0.4f) + j * 0.5f
                drawCircle(
                    c.copy(alpha = c.alpha * (0.5f + 0.5f * k)),
                    radius = stroke * 1.8f,
                    center = Offset(cx + cos(a) * rr, cy + sin(a) * rr),
                )
            }
        }
        19 -> {
            for (j in 0 until 6) {
                val t = (p * 0.12f + j / 6f) % 1f
                drawCircle(
                    c.copy(alpha = c.alpha * (1f - t) * (0.4f + 0.6f * k)),
                    radius = m * 0.5f * (1f - t),
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
            }
        }
        20 -> {
            val r = m * (0.3f + 0.05f * k * sin(p * 2f))
            drawCircle(c.copy(alpha = c.alpha * 0.25f * g), radius = r, center = Offset(cx, cy), style = Stroke(width = stroke * 6f))
            drawCircle(c, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke * 1.5f))
        }
        21 -> {
            val path = wave(w, 48, h) { t ->
                h * 0.8f - (0.5f + 0.5f * sin(t * TWO_PI * 2f + p)) * h * 0.5f * k
            }
            drawPath(path, c.copy(alpha = c.alpha * 0.35f))
            drawPath(path, c, style = lineStyle)
        }
        22 -> {
            val cols = 10
            val rows = 6
            val cw = w / cols
            val ch = h / rows
            val rad = min(cw, ch) * 0.3f
            for (col in 0 until cols) {
                val lit = (amp(col, p) * rows * (0.3f + 0.7f * k)).toInt().coerceIn(0, rows)
                for (row in 0 until rows) {
                    val on = rows - 1 - row < lit
                    drawCircle(
                        c.copy(alpha = c.alpha * (if (on) 1f else 0.15f)),
                        radius = rad,
                        center = Offset(cw * col + cw / 2f, ch * row + ch / 2f),
                    )
                }
            }
        }
        23 -> {
            for (j in 0 until 5) {
                val x = w * (0.1f + 0.2f * j)
                val y = h * 0.85f - abs(sin(p * 1.6f + j * 0.9f)) * h * 0.6f * k
                val r = m * 0.05f
                drawLine(c, Offset(x + r, y), Offset(x + r, y - h * 0.22f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
                drawCircle(c, radius = r, center = Offset(x, y))
            }
        }
        24 -> {
            val b = 0.5f + 0.5f * sin(p)
            drawCircle(c.copy(alpha = c.alpha * (0.12f + 0.25f * b * g)), radius = m * (0.3f + 0.08f * b), center = Offset(cx, cy))
        }
        25 -> {
            val path = wave(w, 120, null) { t -> cy + sin(t * TWO_PI * 2f + p) * h * 0.2f * k }
            drawPath(path, c, style = Stroke(width = stroke * 1.5f, cap = StrokeCap.Round))
        }
        26 -> {
            for (j in 0 until 3) {
                val rr = m * (0.15f + 0.12f * j)
                drawCircle(c.copy(alpha = c.alpha * 0.25f), radius = rr, center = Offset(cx, cy), style = Stroke(width = stroke * 0.6f))
                val a = p * (1.2f - j * 0.3f) + j * 2f
                drawCircle(c, radius = stroke * 2.5f, center = Offset(cx + cos(a) * rr, cy + sin(a) * rr))
            }
        }
        27 -> {
            val r = m * (0.18f + 0.12f * k * (0.5f + 0.5f * sin(p * 2f)))
            drawCircle(c.copy(alpha = c.alpha * 0.35f), radius = r, center = Offset(cx, cy))
            drawCircle(c, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke))
        }
        28 -> {
            for (j in 0 until 30) {
                val bx = w * ((j * 53) % 100) / 100f + sin(p + j) * w * 0.03f
                val by = h * (((j * 31) % 100) / 100f) + cos(p * 0.7f + j) * h * 0.02f
                drawCircle(
                    c.copy(alpha = c.alpha * (0.4f + 0.6f * (j % 3) / 2f)),
                    radius = stroke * (1f + j % 3),
                    center = Offset(bx, by),
                )
            }
        }
        29 -> {
            val front = wave(w, 90, null) { t -> cy - sin(t * TWO_PI * 2f + p) * h * 0.18f * k }
            val back = wave(w, 90, null) { t -> cy + sin(t * TWO_PI * 2f + p) * h * 0.18f * k }
            drawPath(back, c.copy(alpha = c.alpha * 0.4f), style = lineStyle)
            drawPath(front, c, style = lineStyle)
        }
        else -> {}
    }
}

private fun DrawScope.drawBars(n: Int, p: Float, c: Color, k: Float, glow: Float, mirror: Boolean, minFrac: Float) {
    val gap = size.width * 0.35f / n
    val barW = (size.width - gap * (n - 1)) / n
    for (i in 0 until n) {
        val f = minFrac + (1f - minFrac) * amp(i, p) * (0.35f + 0.65f * k)
        val bh = size.height * f
        val x = i * (barW + gap)
        val top = if (mirror) (size.height - bh) / 2f else size.height - bh
        val r = barW / 2f
        if (glow > 0f) {
            val pad = r * 0.8f * glow
            drawRoundRect(
                c.copy(alpha = c.alpha * 0.25f * glow),
                Offset(x - pad, top - pad),
                Size(barW + 2 * pad, bh + 2 * pad),
                CornerRadius(r + pad),
            )
        }
        drawRoundRect(c, Offset(x, top), Size(barW, bh), CornerRadius(r))
    }
}

private fun DrawScope.drawRadial(n: Int, p: Float, c: Color, k: Float, m: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val base = m * 0.22f
    val maxLen = m * 0.2f * (0.3f + 0.7f * k)
    for (i in 0 until n) {
        val a = TWO_PI * i / n
        val len = maxLen * amp(i, p)
        drawLine(
            c,
            Offset(cx + cos(a) * base, cy + sin(a) * base),
            Offset(cx + cos(a) * (base + len), cy + sin(a) * (base + len)),
            strokeWidth = m * 0.02f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawVerticalPulse(p: Float, c: Color, k: Float) {
    val n = 5
    val gap = size.width * 0.06f
    val bw = (size.width - gap * (n - 1)) / n
    for (j in 0 until n) {
        val bh = size.height * (0.2f + 0.8f * amp(j, p) * k)
        val x = j * (bw + gap)
        drawRoundRect(c, Offset(x, (size.height - bh) / 2f), Size(bw, bh), CornerRadius(bw / 2f))
    }
}

private fun DrawScope.drawVinyl(p: Float, c: Color, m: Float, stroke: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val r = m * 0.44f
    drawCircle(c.copy(alpha = c.alpha * 0.12f), radius = r, center = center)
    for (j in 1..3) {
        drawCircle(c.copy(alpha = c.alpha * 0.5f), radius = r * j / 3.2f, center = center, style = Stroke(width = stroke * 0.6f))
    }
    rotate(degrees = p * 57.2958f, pivot = center) {
        drawLine(c, center, Offset(center.x, center.y - r * 0.9f), strokeWidth = stroke * 1.5f, cap = StrokeCap.Round)
    }
    drawCircle(c, radius = m * 0.04f, center = center)
}

private fun DrawScope.drawCover(c: Color, side: Float, center: Offset, stroke: Float) {
    drawRoundRect(
        c,
        Offset(center.x - side / 2f, center.y - side / 2f),
        Size(side, side),
        CornerRadius(side * 0.12f),
        style = Stroke(width = stroke),
    )
}
