package com.musoplayer.app.ui.theme

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Raised neumorphic surface: a soft light shadow from the top-left and a dark shadow
 * from the bottom-right, on the same background colour. Drawn natively, so it stays light.
 */
fun Modifier.neumorphic(corner: Dp, depth: Dp = 6.dp): Modifier = this.drawBehind {
    drawIntoCanvas { canvas ->
        val r = corner.toPx() * MusoPalette.cornerScale
        val d = depth.toPx() * MusoPalette.shadowScale
        val rect = RectF(0f, 0f, size.width, size.height)
        val native = canvas.nativeCanvas
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = MusoColors.Background.toArgb()
        }
        paint.setShadowLayer(d * 1.6f, d, d, MusoColors.DarkShadow.toArgb())
        native.drawRoundRect(rect, r, r, paint)
        paint.setShadowLayer(d * 1.6f, -d, -d, MusoColors.LightShadow.toArgb())
        native.drawRoundRect(rect, r, r, paint)
    }
}
