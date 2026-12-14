package com.musoplayer.app.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.musoplayer.app.model.Song
import com.musoplayer.app.permissions.AudioPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ScanResult {
    data class Success(val songs: List<Song>) : ScanResult
    data object PermissionDenied : ScanResult
    data class Failure(val message: String) : ScanResult
}

/** Reads local music files from MediaStore. Nothing is uploaded or fetched from the network. */
class MediaStoreScanner(private val context: Context) {

    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        if (!AudioPermission.isGranted(context)) return@withContext ScanResult.PermissionDenied

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ARTIST,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.COMPOSER,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        // Every audio file on the phone is a song, except ringtones, notification sounds and alarms.
        // IS_MUSIC is deliberately not required: many downloaded or shared songs are indexed with
        // IS_MUSIC = 0 and would otherwise never appear. Clips shorter than one second are skipped.
        val selection = "${MediaStore.Audio.Media.DURATION} >= ? AND " +
            "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0"
        val selectionArgs = arrayOf("1000")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            val songs = mutableListOf<Song>()
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumArtistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val composerCol = cursor.getColumnIndex(MediaStore.Audio.Media.COMPOSER)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    songs += Song(
                        id = id,
                        title = cursor.getString(titleCol)
                            ?.takeUnless { it == MediaStore.UNKNOWN_STRING || it.isBlank() }
                            ?: "Unknown title",
                        artist = (cursor.getString(artistCol)
                            ?.takeUnless { it == MediaStore.UNKNOWN_STRING || it.isBlank() }
                            ?: if (albumArtistCol >= 0) cursor.getString(albumArtistCol)
                                ?.takeUnless { it == MediaStore.UNKNOWN_STRING || it.isBlank() } else null)
                            ?: "Artist not set",
                        album = cursor.getString(albumCol)
                            ?.takeUnless { it == MediaStore.UNKNOWN_STRING || it.isBlank() }
                            ?: "Unknown album",
                        albumId = cursor.getLong(albumIdCol),
                        durationMs = cursor.getLong(durationCol),
                        sizeBytes = cursor.getLong(sizeCol),
                        contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ).toString(),
                        dateAdded = cursor.getLong(dateCol),
                        albumArtist = if (albumArtistCol >= 0) cursor.getString(albumArtistCol).orEmpty() else "",
                        year = if (yearCol >= 0 && !cursor.isNull(yearCol)) cursor.getInt(yearCol).takeIf { it > 0 }?.toString().orEmpty() else "",
                        track = if (trackCol >= 0 && !cursor.isNull(trackCol)) cursor.getInt(trackCol).toString() else "",
                        composer = if (composerCol >= 0) cursor.getString(composerCol).orEmpty() else "",
                    )
                }
            }
            ScanResult.Success(songs)
        } catch (e: SecurityException) {
            ScanResult.PermissionDenied
        } catch (e: Exception) {
            ScanResult.Failure(e.message ?: "Could not read the music library")
        }
    }
}
