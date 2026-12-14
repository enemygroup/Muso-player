package com.musoplayer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.musoplayer.app.navigation.MusoRoot
import com.musoplayer.app.player.PlaybackController
import com.musoplayer.app.ui.bluetooth.BluetoothPopupHost
import com.musoplayer.app.ui.theme.MusoTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOpenedFile(intent)
        handleWidgetIntent(intent)
        setContent {
            MusoTheme {
                // The Bluetooth popup sits above the whole app.
                Box(modifier = Modifier.fillMaxSize()) {
                    MusoRoot()
                    BluetoothPopupHost()
                }
            }
        }
    }

    /** Called when the user opens an audio file with MUSO PLAYER from a file manager. */
    private fun handleOpenedFile(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        PlaybackController.get(this).playExternal(uri)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleOpenedFile(intent)
        handleWidgetIntent(intent)
    }

    /** A widget was tapped: open the Now Playing screen. */
    private fun handleWidgetIntent(intent: android.content.Intent?) {
        if (intent?.getBooleanExtra(com.musoplayer.app.widget.WidgetRenderer.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            com.musoplayer.app.navigation.NavRequests.requestNowPlaying()
        }
    }

    override fun onStart() {
        super.onStart()
        PlaybackController.get(this).connect()
    }
}
