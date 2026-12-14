package com.musoplayer.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.musoplayer.app.MainActivity
import com.musoplayer.app.R
import com.musoplayer.app.service.MusoNotificationProvider
import com.musoplayer.app.service.PlaybackService

/**
 * Home screen widget: round song art on the left, song name and a progress bar on the right,
 * and controls below (previous, play/pause, next, favorite). Buttons send commands to PlaybackService.
 */
class MusoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MusoWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val state = WidgetStateStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_muso)

            views.setTextViewText(
                R.id.widget_title,
                state.title.ifEmpty { context.getString(R.string.app_name) },
            )
            views.setTextViewText(
                R.id.widget_artist,
                state.artist.ifEmpty { context.getString(R.string.widget_idle) },
            )

            val art = WidgetArtwork.readBitmap(context)
            if (art != null) {
                views.setImageViewBitmap(R.id.widget_logo, art)
            } else {
                views.setImageViewResource(R.id.widget_logo, R.drawable.muso_logo)
            }

            views.setProgressBar(R.id.widget_progress, 1000, state.progress, false)

            views.setImageViewResource(
                R.id.widget_play,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            views.setImageViewResource(
                R.id.widget_fav,
                if (state.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart,
            )

            views.setOnClickPendingIntent(
                R.id.widget_prev,
                serviceCommand(context, MusoNotificationProvider.ACTION_PREVIOUS, 1),
            )
            views.setOnClickPendingIntent(
                R.id.widget_play,
                serviceCommand(context, MusoNotificationProvider.ACTION_PLAY_PAUSE, 2),
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                serviceCommand(context, MusoNotificationProvider.ACTION_NEXT, 3),
            )
            views.setOnClickPendingIntent(
                R.id.widget_fav,
                serviceCommand(context, WidgetUpdater.ACTION_FAVORITE, 4),
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))

            manager.updateAppWidget(widgetId, views)
        }

        private fun serviceCommand(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, PlaybackService::class.java).setAction(action)
            return PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }

        private fun openAppIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}
