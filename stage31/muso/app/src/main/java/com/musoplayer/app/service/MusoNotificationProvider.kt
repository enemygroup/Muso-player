package com.musoplayer.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.musoplayer.app.MainActivity
import com.musoplayer.app.R

/**
 * Custom playback notification: the app logo on the left, the song name on the right,
 * and previous / play-pause / next below. Buttons send intents back to [PlaybackService].
 */
@UnstableApi
class MusoNotificationProvider(private val context: Context) : MediaNotification.Provider {

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        ensureChannel()
        val player = mediaSession.player
        val isPlaying = player.playWhenReady
        val title = player.mediaMetadata.title?.toString().orEmpty()
        val artist = player.mediaMetadata.artist?.toString().orEmpty()

        val songArtwork = loadArtwork(mediaSession)
        val views = RemoteViews(context.packageName, R.layout.notification_player).apply {
            if (songArtwork != null) setImageViewBitmap(R.id.notif_logo, songArtwork)
            else setImageViewResource(R.id.notif_logo, R.drawable.muso_logo)
            setTextViewText(R.id.notif_title, title.ifBlank { "Muso" })
            setTextViewText(R.id.notif_artist, artist)
            setImageViewResource(
                R.id.notif_play,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            )
            setOnClickPendingIntent(R.id.notif_prev, serviceIntent(ACTION_PREVIOUS, 1))
            setOnClickPendingIntent(R.id.notif_play, serviceIntent(ACTION_PLAY_PAUSE, 2))
            setOnClickPendingIntent(R.id.notif_next, serviceIntent(ACTION_NEXT, 3))
        }

        val notification = NotificationCompat.Builder(context, PlaybackService.PLAYBACK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openAppIntent())
            .setLargeIcon(songArtwork)
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .build()

        return MediaNotification(PlaybackService.PLAYBACK_NOTIFICATION_ID, notification)
    }

    /** Resolve the selected song artwork for the notification and lock-screen large icon. */
    private fun loadArtwork(session: MediaSession): Bitmap? {
        val metadata = session.player.mediaMetadata
        metadata.artworkData?.let { bytes ->
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { return it }
        }
        val raw = metadata.artworkUri?.toString()?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val uri = Uri.parse(raw)
            when (uri.scheme) {
                "file" -> uri.path?.let { BitmapFactory.decodeFile(it) }
                "content", "android.resource" -> context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                else -> null // Remote artwork is cached by the app before it is assigned.
            }
        }.getOrNull()
    }

    override fun handleCustomCommand(session: MediaSession, action: String, extras: Bundle): Boolean = false

    private fun serviceIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, PlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(PlaybackService.PLAYBACK_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            PlaybackService.PLAYBACK_CHANNEL_ID,
            context.getString(R.string.playback_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_PREVIOUS = "com.musoplayer.app.action.PREVIOUS"
        const val ACTION_PLAY_PAUSE = "com.musoplayer.app.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.musoplayer.app.action.NEXT"
    }
}
