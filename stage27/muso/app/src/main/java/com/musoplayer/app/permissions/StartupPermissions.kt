package com.musoplayer.app.permissions

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Asks for every permission the app needs as soon as it opens, in one go:
 * audio (songs), notifications (playback controls) and nearby devices (Bluetooth popup).
 * Asked once per app session. [onDone] runs after the answers come back.
 */
@Composable
fun StartupPermissions(onDone: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ -> onDone() }

    var asked by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (asked) return@LaunchedEffect
        asked = true

        val wanted = buildList {
            add(AudioPermission.required)
            NotificationPermission.required?.let { add(it) }
            // Nearby devices: needed on Android 12 and newer to read Bluetooth device names.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }

        if (wanted.isEmpty()) {
            onDone()
        } else {
            launcher.launch(wanted.toTypedArray())
        }
    }
}
