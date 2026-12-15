package com.musoplayer.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/** Premium Player: art, title, artist, progress with time, and controls. 4 x 2 cells. */
class MusoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.renderIds(context, appWidgetManager, WidgetKind.PREMIUM, appWidgetIds)
    }
}

/** Mini Player: square, art, title, artist and play/pause. 2 x 2 cells. */
class MiniWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.renderIds(context, appWidgetManager, WidgetKind.MINI, appWidgetIds)
    }
}

/** Compact Player: wide, art, title, artist, previous, play/pause, next and favorite. 4 x 1 cells. */
class CompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.renderIds(context, appWidgetManager, WidgetKind.COMPACT, appWidgetIds)
    }
}

/** Expanded Player: large art, album, progress, shuffle, repeat, favorite and open button. 4 x 4 cells. */
class ExpandedWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.renderIds(context, appWidgetManager, WidgetKind.EXPANDED, appWidgetIds)
    }
}
