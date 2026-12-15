package com.hd.notes.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.hd.notes.R

/**
 * Minimal native RemoteViews 2x2 widget for A/B compatibility testing in launcher widget stacks.
 */
class NativeTestWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_native_test)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

