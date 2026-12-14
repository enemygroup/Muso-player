package com.musoplayer.app.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Notification permission (Android 13+). Without it playback still works,
 * but the media notification will not be shown. Request it only when playback starts.
 */
object NotificationPermission {

    val required: String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.POST_NOTIFICATIONS
    } else {
        null
    }

    fun isGranted(context: Context): Boolean {
        val permission = required ?: return true
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
