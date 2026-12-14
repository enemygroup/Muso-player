package com.musoplayer.app.service

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.musoplayer.app.MainActivity
import com.musoplayer.app.MusoApplication
import com.musoplayer.app.audio.MusoEqualizer
import com.musoplayer.app.audio.BeatAudioSession
import com.musoplayer.app.R
import com.musoplayer.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns the ExoPlayer and the MediaSession. It keeps playing in the background, and the
 * MediaStyle notification, lock screen, Bluetooth and headset controls all use this session.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val container get() = (application as MusoApplication).container

    override fun onCreate() {
        super.onCreate()

        setMediaNotificationProvider(MusoNotificationProvider(this))

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)   // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_LOCAL)      // keep the CPU awake while playing
            .build()
        player.addListener(playerListener)
        BeatAudioSession.update(player.audioSessionId)

        // The equalizer attaches to the player's audio session and keeps the saved settings.
        ioScope.launch {
            // Read DataStore on IO, but access ExoPlayer only on its application thread.
            val settings = container.preferences.equalizerSettings.first()
            withContext(Dispatchers.Main.immediate) {
                if (::player.isInitialized) {
                    MusoEqualizer.attach(player.audioSessionId, settings)
                }
            }
        }

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openAppIntent())
            .build()

        startResumeTicker()
        startWidgetTicker()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    /** Handles the taps on the custom notification buttons. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (::player.isInitialized) {
            when (intent?.action) {
                MusoNotificationProvider.ACTION_PREVIOUS -> player.seekToPrevious()
                MusoNotificationProvider.ACTION_NEXT -> player.seekToNext()
                WidgetUpdater.ACTION_FAVORITE -> player.currentMediaItem?.mediaId?.toLongOrNull()
                    ?.let { WidgetUpdater.toggleFavorite(this, it, ioScope) }
                WidgetUpdater.ACTION_SHUFFLE -> player.shuffleModeEnabled = !player.shuffleModeEnabled
                WidgetUpdater.ACTION_REPEAT -> player.repeatMode = when (player.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                MusoNotificationProvider.ACTION_PLAY_PAUSE ->
                    if (player.playWhenReady) player.pause() else player.play()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    /** If the user swipes the app away while paused or empty, stop the service. Keep playing otherwise. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        saveResumePoint()
        WidgetUpdater.onStopped(this)
        mainScope.cancel()
        mediaSession?.release()
        mediaSession = null
        BeatAudioSession.update(0)
        MusoEqualizer.release()
        player.removeListener(playerListener)
        player.release()
        super.onDestroy()
    }

    private val playerListener = object : Player.Listener {

        override fun onEvents(player: Player, events: Player.Events) {
            WidgetUpdater.onPlayerChanged(this@PlaybackService, player, ioScope)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) saveResumePoint()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (player.playWhenReady) {
                mediaItem?.mediaId?.toLongOrNull()?.let { songId ->
                    ioScope.launch { container.userData.recordPlayed(songId) }
                }
            }
            saveResumePoint()
        }
    }

    /** Saves the resume position every 10 seconds while playing, so a crash or kill loses little. */
    private fun startResumeTicker() = mainScope.launch {
        while (isActive) {
            delay(RESUME_SAVE_INTERVAL_MS)
            if (player.isPlaying) saveResumePoint()
        }
    }

    /** Moves the widget progress bar once a second while music plays. */
    private fun startWidgetTicker() = mainScope.launch {
        while (isActive) {
            delay(2_000L)
            if (player.isPlaying) WidgetUpdater.onProgressTick(this@PlaybackService, player)
        }
    }

    private fun saveResumePoint() {
        val songId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val position = player.currentPosition
        ioScope.launch { container.preferences.saveResumePoint(songId, position) }
    }

    /** Tapping the notification or the lock screen card opens the app. */
    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val PLAYBACK_CHANNEL_ID = "muso_playback"
        const val PLAYBACK_NOTIFICATION_ID = 1001
        private const val RESUME_SAVE_INTERVAL_MS = 10_000L
    }
}
