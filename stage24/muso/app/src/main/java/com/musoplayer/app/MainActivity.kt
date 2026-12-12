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

    override fun onStart() {
        super.onStart()
        PlaybackController.get(this).connect()
    }
}
