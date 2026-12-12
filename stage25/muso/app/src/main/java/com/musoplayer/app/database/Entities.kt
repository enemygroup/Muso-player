package com.musoplayer.app.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val coverUri: String?,
    val createdAt: Long,
)

/** Join table: songs belong to a playlist in a fixed order. songId refers to MediaStore audio id. */
@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("songId")],
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: Long,
    val position: Int,
    val addedAt: Long,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val addedAt: Long,
)

/**
 * Custom artwork for one song. source is always a file:// path inside the app's artwork folder.
 * kind = LOCAL: copied from the phone gallery (Photo Picker).
 * kind = REMOTE: downloaded from a user-entered http(s) link and cached for offline use.
 */
@Entity(tableName = "song_artwork")
data class ArtworkEntity(
    @PrimaryKey val songId: Long,
    val source: String,
    val kind: String,
    val updatedAt: Long,
)

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val playedAt: Long,
)
