package com.musoplayer.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import com.musoplayer.app.R
import java.io.File
import kotlin.math.min

/**
 * Makes the round song logo for the widget. The image is cropped to a circle and saved to a file,
 * because RemoteViews cannot clip images itself.
 */
object WidgetArtwork {

    private const val FILE_NAME = "widget_artwork.png"
    private const val SIZE_PX = 192

    private var loader: ImageLoader? = null

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    /** Runs on a background thread. Falls back to the MUSO logo when there is no artwork or it fails to load. */
    suspend fun render(context: Context, artworkUri: String?) {
        val source = loadSource(context, artworkUri)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.muso_logo)
        val circle = toCircle(source)
        val target = file(context)
        val temp = File(target.parentFile, "$FILE_NAME.tmp")
        temp.outputStream().use { circle.compress(Bitmap.CompressFormat.PNG, 100, it) }
        temp.renameTo(target)
    }

    fun readBitmap(context: Context): Bitmap? {
        val target = file(context)
        return if (target.exists()) BitmapFactory.decodeFile(target.absolutePath) else null
    }

    private suspend fun loadSource(context: Context, artworkUri: String?): Bitmap? {
        if (artworkUri.isNullOrBlank()) return null
        return try {
            val imageLoader = loader ?: ImageLoader(context.applicationContext).also { loader = it }
            val request = ImageRequest.Builder(context.applicationContext)
                .data(artworkUri)
                .size(SIZE_PX)
                .allowHardware(false)
                .build()
            imageLoader.execute(request).drawable?.toBitmap(SIZE_PX, SIZE_PX)
        } catch (e: Exception) {
            null
        }
    }

    private fun toCircle(source: Bitmap): Bitmap {
        val side = min(source.width, source.height)
        val square = Bitmap.createBitmap(
            source,
            (source.width - side) / 2,
            (source.height - side) / 2,
            side,
            side,
        )
        val scaled = Bitmap.createScaledBitmap(square, SIZE_PX, SIZE_PX, true)

        val output = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = SIZE_PX / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, 0f, 0f, paint)

        // Soft white ring, like the glass border used across the app.
        paint.xfermode = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.argb(140, 255, 255, 255)
        canvas.drawCircle(radius, radius, radius - 2f, paint)
        return output
    }
}
