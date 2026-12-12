package com.musoplayer.app

import android.content.Context
import com.musoplayer.app.data.MediaStoreScanner
import com.musoplayer.app.data.UserPreferences
import com.musoplayer.app.database.MusoDatabase
import com.musoplayer.app.repository.LibraryRepository
import com.musoplayer.app.repository.PlaylistRepository
import com.musoplayer.app.repository.UserDataRepository

/** Manual dependency container. Holds the data layer for the whole app process. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database = MusoDatabase.getInstance(appContext)

    val preferences = UserPreferences(appContext)

    val library = LibraryRepository(MediaStoreScanner(appContext))

    val playlists = PlaylistRepository(database.playlistDao())

    val userData = UserDataRepository(
        favorites = database.favoriteDao(),
        history = database.historyDao(),
        artwork = database.artworkDao(),
    )
}
