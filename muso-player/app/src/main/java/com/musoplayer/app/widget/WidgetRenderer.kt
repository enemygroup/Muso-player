package com.musoplayer.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.media3.common.Player
import com.musoplayer.app.MainActivity
import com.musoplayer.app.R
import com.musoplayer.app.service.MusoNotificationProvider
import com.musoplayer.app.service.PlaybackService
import com.musoplayer.app.utils.formatDuration

/** The four widget sizes. Each one lists the view ids its layout really contains. */
enum class WidgetKind(
    val providerClass: Class<out AppWidgetProvider>,
    val layoutRes: Int,
    val ids: Set<Int>,
) {
    PREMIUM(
        MusoWidgetProvider::class.java,
        R.layout.widget_muso,
        setOf(R.id.widget_root, R.id.widget_logo, R.id.widget_title, R.id.widget_artist,
            R.id.widget_progress, R.id.widget_time, R.id.widget_prev, R.id.widget_play,
            R.id.widget_next, R.id.widget_fav),
    ),
    MINI(
        MiniWidgetProvider::class.java,
        R.layout.widget_mini,
        setOf(R.id.widget_root, R.id.widget_logo, R.id.widget_title, R.id.widget_artist, R.id.widget_play),
    ),
    COMPACT(
        CompactWidgetProvider::class.java,
        R.layout.widget_compact,
        setOf(R.id.widget_root, R.id.widget_logo, R.id.widget_title, R.id.widget_artist,
            R.id.widget_prev, R.id.widget_play, R.id.widget_next, R.id.widget_fav),
    ),
    EXPANDED(
        ExpandedWidgetProvider::class.java,
        R.layout.widget_expanded,
        setOf(R.id.widget_root, R.id.widget_logo, R.id.widget_title, R.id.widget_artist,
            R.id.widget_album, R.id.widget_progress, R.id.widget_time, R.id.widget_prev,
            R.id.widget_play, R.id.widget_next, R.id.widget_shuffle, R.id.widget_repeat,
            R.id.widget_fav, R.id.widget_open),
    ),
}

/** Draws any MUSO widget from the saved playback state and the saved widget settings. */
object WidgetRenderer {

    const val EXTRA_OPEN_NOW_PLAYING = "com.musoplayer.app.extra.OPEN_NOW_PLAYING"
    const val ACTION_OPEN_NOW_PLAYING = "com.musoplayer.app.action.OPEN_NOW_PLAYING"
    private val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        WidgetKind.values().forEach { kind ->
            val ids = manager.getAppWidgetIds(ComponentName(context, kind.providerClass))
            ids.forEach { render(context, manager, kind, it) }
        }
    }

    fun renderIds(context: Context, manager: AppWidgetManager, kind: WidgetKind, ids: IntArray) {
        ids.forEach { render(context, manager, kind, it) }
    }

    private fun render(context: Context, manager: AppWidgetManager, kind: WidgetKind, widgetId: Int) {
        val state = WidgetStateStore.read(context)
        val settings = WidgetSettingsStore.read(context)
        val views = RemoteViews(context.packageName, kind.layoutRes)

        fun has(id: Int) = id in kind.ids
        fun show(id: Int, visible: Boolean) {
            if (has(id)) views.setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)
        }

        // Background, opacity and tap-to-open.
        if (has(R.id.widget_root)) {
            views.setInt(R.id.widget_root, "setBackgroundResource", backgroundRes(context, settings))
            views.setFloat(R.id.widget_root, "setAlpha", settings.opacity)
            views.setOnClickPendingIntent(R.id.widget_root, openNowPlayingIntent(context))
        }

        // Song text. With no music playing, the app name is shown instead of fake song info.
        if (has(R.id.widget_title)) {
            views.setTextViewText(
                R.id.widget_title,
                if (state.hasMedia) state.title.ifEmpty { context.getString(R.string.unknown_title) }
                else context.getString(R.string.app_name),
            )
            show(R.id.widget_title, settings.showTitle)
        }
        if (has(R.id.widget_artist)) {
            views.setTextViewText(
                R.id.widget_artist,
                if (state.hasMedia) state.artist.ifEmpty { context.getString(R.string.unknown_artist) }
                else context.getString(R.string.widget_idle),
            )
            show(R.id.widget_artist, settings.showArtist)
        }
        if (has(R.id.widget_album)) {
            views.setTextViewText(R.id.widget_album, if (state.hasMedia) state.album else "")
            show(R.id.widget_album, settings.showArtist)
        }

        // Artwork: the real song art when playing, otherwise the MUSO logo.
        if (has(R.id.widget_logo)) {
            val art = if (state.hasMedia) WidgetArtwork.readBitmap(context) else null
            if (art != null) views.setImageViewBitmap(R.id.widget_logo, art)
            else views.setImageViewResource(R.id.widget_logo, R.drawable.muso_logo)
            show(R.id.widget_logo, settings.showArt)
        }

        // Progress and time.
        val progress = if (state.durationMs > 0) {
            ((state.positionMs * 1000L) / state.durationMs).coerceIn(0L, 1000L).toInt()
        } else 0
        if (has(R.id.widget_progress)) {
            views.setProgressBar(R.id.widget_progress, 1000, progress, false)
            show(R.id.widget_progress, settings.showProgress)
        }
        if (has(R.id.widget_time)) {
            views.setTextViewText(
                R.id.widget_time,
                "${formatDuration(state.positionMs)} / ${formatDuration(state.durationMs)}",
            )
            show(R.id.widget_time, settings.showProgress)
        }

        // Play/pause always stays visible. With no music it opens the app instead.
        views.setImageViewResource(
            R.id.widget_play,
            if (state.hasMedia && state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        views.setOnClickPendingIntent(
            R.id.widget_play,
            if (state.hasMedia) serviceCommand(context, MusoNotificationProvider.ACTION_PLAY_PAUSE, 2)
            else openNowPlayingIntent(context),
        )

        if (has(R.id.widget_prev)) {
            views.setOnClickPendingIntent(R.id.widget_prev, serviceCommand(context, MusoNotificationProvider.ACTION_PREVIOUS, 1))
            show(R.id.widget_prev, settings.showButtons)
        }
        if (has(R.id.widget_next)) {
            views.setOnClickPendingIntent(R.id.widget_next, serviceCommand(context, MusoNotificationProvider.ACTION_NEXT, 3))
            show(R.id.widget_next, settings.showButtons)
        }
        if (has(R.id.widget_fav)) {
            views.setImageViewResource(
                R.id.widget_fav,
                if (state.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart,
            )
            views.setOnClickPendingIntent(
                R.id.widget_fav,
                if (state.hasMedia) serviceCommand(context, WidgetUpdater.ACTION_FAVORITE, 4)
                else openNowPlayingIntent(context),
            )
            show(R.id.widget_fav, settings.showButtons)
        }
        if (has(R.id.widget_shuffle)) {
            views.setFloat(R.id.widget_shuffle, "setAlpha", if (state.shuffle) 1f else 0.4f)
            views.setOnClickPendingIntent(R.id.widget_shuffle, serviceCommand(context, WidgetUpdater.ACTION_SHUFFLE, 5))
            show(R.id.widget_shuffle, settings.showButtons)
        }
        if (has(R.id.widget_repeat)) {
            val one = state.repeatMode == Player.REPEAT_MODE_ONE
            views.setImageViewResource(R.id.widget_repeat, if (one) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat)
            views.setFloat(
                R.id.widget_repeat,
                "setAlpha",
                if (state.repeatMode == Player.REPEAT_MODE_OFF) 0.4f else 1f,
            )
            views.setOnClickPendingIntent(R.id.widget_repeat, serviceCommand(context, WidgetUpdater.ACTION_REPEAT, 6))
            show(R.id.widget_repeat, settings.showButtons)
        }
        if (has(R.id.widget_open)) {
            views.setOnClickPendingIntent(R.id.widget_open, openNowPlayingIntent(context))
        }

        manager.updateAppWidget(widgetId, views)
    }

    private fun backgroundRes(context: Context, s: WidgetSettings): Int {
        val color = if (s.pureBlack) "black" else "grey"
        val border = if (s.border) "line" else "plain"
        val corner = if (s.largeCorners) "large" else "small"
        val id = context.resources.getIdentifier(
            "widget_bg_${color}_${border}_$corner", "drawable", context.packageName,
        )
        return if (id != 0) id else R.drawable.widget_background
    }

    private fun serviceCommand(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            context,
            requestCode,
            Intent(context, PlaybackService::class.java).setAction(action),
            FLAGS,
        )

    /** Opens the app on the Now Playing screen. */
    private fun openNowPlayingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION_OPEN_NOW_PLAYING)
            .putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, 11, intent, FLAGS)
    }
}
