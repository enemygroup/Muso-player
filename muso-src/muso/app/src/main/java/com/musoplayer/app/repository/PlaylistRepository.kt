package com.musoplayer.app.repository

import com.musoplayer.app.database.PlaylistDao
import com.musoplayer.app.database.PlaylistEntity
import com.musoplayer.app.database.PlaylistSongEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistRepository(private val dao: PlaylistDao) {

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()

    fun observeSongIds(playlistId: Long): Flow<List<Long>> = dao.observeSongIds(playlistId)

    suspend fun create(name: String): Long =
        dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                coverUri = null,
                createdAt = System.currentTimeMillis(),
            )
        )

    suspend fun rename(playlistId: Long, name: String) =
        dao.rename(playlistId, name.trim())

    suspend fun setCover(playlistId: Long, coverUri: String?) =
        dao.updateCover(playlistId, coverUri)

    /** Deleting a playlist also removes its song links (foreign key cascade). */
    suspend fun delete(playlistId: Long) = dao.deletePlaylist(playlistId)

    suspend fun addSongs(playlistId: Long, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        val start = dao.nextPosition(playlistId)
        val now = System.currentTimeMillis()
        dao.addSongs(
            songIds.mapIndexed { index, songId ->
                PlaylistSongEntity(
                    playlistId = playlistId,
                    songId = songId,
                    position = start + index,
                    addedAt = now,
                )
            }
        )
    }

    suspend fun removeSong(playlistId: Long, songId: Long) =
        dao.removeSong(playlistId, songId)
}
