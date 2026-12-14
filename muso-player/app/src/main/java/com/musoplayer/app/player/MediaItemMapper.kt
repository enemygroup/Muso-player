package com.musoplayer.app.player

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.musoplayer.app.model.Song
import com.musoplayer.app.utils.albumArtUri

/**
 * Converts a library song into a Media3 item.
 * artworkOverride is the user's custom artwork (content:// or https URL). When it is null,
 * the album art from MediaStore is used. The same artwork URI feeds the notification and lock screen.
 */
fun Song.toMediaItem(artworkOverride: String? = null): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(Uri.parse(artworkOverride ?: albumArtUri(albumId)))
                .build()
        )
        .build()
