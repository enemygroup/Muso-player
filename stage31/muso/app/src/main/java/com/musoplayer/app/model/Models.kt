package com.musoplayer.app.model

/** A song read from MediaStore. Only offline local audio is represented here. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val sizeBytes: Long,
    val contentUri: String,
    val dateAdded: Long,
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val track: String = "",
    val composer: String = "",
)

data class SongMetadata(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val track: String = "",
    val composer: String = "",
)

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val artworkUri: String,
)

data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
)
