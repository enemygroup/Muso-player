package com.musoplayer.app.artwork

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stores custom artwork inside the app's private files folder, so it survives restarts
 * and keeps working offline. Both sources end up here:
 *  - a gallery image is copied in when it is picked (no storage permission needed);
 *  - a link is downloaded once and cached.
 * Playback, notifications and the lock screen then read a local file:// copy only.
 */
object ArtworkStore {

    private const val FOLDER = "artwork"
    private const val MAX_BYTES = 15L * 1024 * 1024
    private const val BUFFER_SIZE = 8 * 1024

    private fun folder(context: Context): File =
        File(context.filesDir, FOLDER).apply { mkdirs() }

    /** Copies an image chosen in the Photo Picker. Returns a file:// URI string for the local copy. */
    suspend fun saveFromUri(context: Context, source: Uri, key: String): String =
        withContext(Dispatchers.IO) {
            val target = newFile(context, key)
            try {
                val input = context.contentResolver.openInputStream(source)
                    ?: throw IOException("Could not open the selected image")
                input.use { copyLimited(it, target) }
                ensureDecodable(target)
                Uri.fromFile(target).toString()
            } catch (e: Exception) {
                target.delete()
                throw e
            }
        }

    /** Downloads an image from a validated http/https link and caches it. Returns a file:// URI string. */
    suspend fun downloadFromUrl(context: Context, url: String, key: String): String =
        withContext(Dispatchers.IO) {
            val target = newFile(context, key)
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                connection.connect()
                if (connection.responseCode !in 200..299) {
                    throw IOException("The link returned an error (${connection.responseCode})")
                }
                connection.inputStream.use { copyLimited(it, target) }
                ensureDecodable(target)
                Uri.fromFile(target).toString()
            } catch (e: Exception) {
                target.delete()
                throw e
            } finally {
                connection.disconnect()
            }
        }

    /** Deletes a cached copy, but only if it really lives in our artwork folder. Links and content URIs are ignored. */
    fun delete(context: Context, source: String?) {
        if (source == null) return
        val uri = Uri.parse(source)
        if (uri.scheme != "file") return
        val file = uri.path?.let { File(it) } ?: return
        val folderPath = folder(context).canonicalPath
        if (file.canonicalPath.startsWith(folderPath + File.separator)) file.delete()
    }

    private fun newFile(context: Context, key: String): File =
        File(folder(context), "$key-${System.currentTimeMillis()}.img")

    private fun copyLimited(input: InputStream, target: File) {
        target.outputStream().use { output: OutputStream ->
            val buffer = ByteArray(BUFFER_SIZE)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_BYTES) throw IOException("That image is too large (limit 15 MB)")
                output.write(buffer, 0, read)
            }
        }
    }

    /** Rejects files that are not images (for example an HTML page behind a link). */
    private fun ensureDecodable(file: File) {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw IOException("That link does not contain a supported image")
        }
    }
}
