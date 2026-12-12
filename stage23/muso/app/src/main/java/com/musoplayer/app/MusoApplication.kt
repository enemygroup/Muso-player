package com.musoplayer.app

import android.app.Application

class MusoApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}
