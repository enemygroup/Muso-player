package com.musoplayer.app.repository

import com.musoplayer.app.database.ArtworkDao
import com.musoplayer.app.database.ArtworkEntity
import com.musoplayer.app.database.FavoriteDao
import com.musoplayer.app.database.FavoriteEntity
import com.musoplayer.app.database.HistoryDao
import com.musoplayer.app.database.PlaybackHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Favorites, playback history, and per-song custom artwork. */
class UserDataRepository(
    private val favorites: FavoriteDao,
    private val history: HistoryDao,
    private val artwork: ArtworkDao,
) {

    fun observeFavoriteIds(): Flow<Set<Long>> =
        favorites.observeFavoriteIds().map { it.toSet() }

    suspend fun setFavorite(songId: Long, isFavorite: Boolean) {
        if (isFavorite) {
            favorites.add(FavoriteEntity(songId = songId, addedAt = System.currentTimeMillis()))
        } else {
            favorites.remove(songId)
        }
    }

    fun observeRecentSongIds(limit: Int = 10): Flow<List<Long>> =
        history.observeRecentSongIds(limit)

    suspend fun recordPlayed(songId: Long) {
        history.insert(PlaybackHistoryEntity(songId = songId, playedAt = System.currentTimeMillis()))
    }

    fun observeArtwork(): Flow<Map<Long, ArtworkEntity>> =
        artwork.observeAll().map { rows -> rows.associateBy { it.songId } }

    /** source is a local file:// copy. kind is "LOCAL" (gallery) or "REMOTE" (downloaded from a link). */
    suspend fun setArtwork(songId: Long, source: String, kind: String) {
        artwork.upsert(
            ArtworkEntity(
                songId = songId,
                source = source,
                kind = kind,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    /** Restores the default artwork for a song. */
    suspend fun restoreDefaultArtwork(songId: Long) = artwork.delete(songId)
}
