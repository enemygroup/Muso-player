package com.musoplayer.app.utils

import com.musoplayer.app.model.Album
import com.musoplayer.app.model.Artist
import com.musoplayer.app.model.Song

/** MediaStore's built-in album art content URI for an album id. */
fun albumArtUri(albumId: Long): String =
    "content://media/external/audio/albumart/$albumId"

fun List<Song>.toAlbums(): List<Album> =
    groupBy { it.albumId }
        .map { (albumId, songs) ->
            val first = songs.first()
            Album(
                id = albumId,
                name = first.album,
                artist = first.artist,
                songCount = songs.size,
                artworkUri = albumArtUri(albumId),
            )
        }
        .sortedBy { it.name.lowercase() }

fun List<Song>.toArtists(): List<Artist> =
    groupBy { it.artist }
        .map { (name, songs) ->
            Artist(
                name = name,
                songCount = songs.size,
                albumCount = songs.map { it.albumId }.distinct().size,
            )
        }
        .sortedBy { it.name.lowercase() }
