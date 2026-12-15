package com.hd.notes.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll

/**
 * Coordinates refreshing Jetpack Glance widgets when notes change or backups are restored.
 */
object WidgetRefreshManager {

    suspend fun refreshWidgets(context: Context, noteId: Long? = null) {
        val appContext = context.applicationContext
        val widget = NoteWidget()
        if (noteId == null) {
            widget.updateAll(appContext)
            return
        }

        val manager = GlanceAppWidgetManager(appContext)
        val mappedWidgetIds = WidgetNoteMappingStore.getWidgetIdsForNote(appContext, noteId)
        for (appWidgetId in mappedWidgetIds) {
            runCatching {
                val glanceId = manager.getGlanceIdBy(appWidgetId)
                widget.update(appContext, glanceId)
            }
        }
    }

    suspend fun refreshWidgetById(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        val glanceId = manager.getGlanceIdBy(appWidgetId)
        NoteWidget().update(appContext, glanceId)
    }
}
