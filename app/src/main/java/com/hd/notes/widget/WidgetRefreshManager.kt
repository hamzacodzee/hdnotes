package com.hd.notes.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll

/**
 * Coordinates refreshing Jetpack Glance widgets when notes change or backups are restored.
 */
object WidgetRefreshManager {

    suspend fun refreshWidgets(context: Context, noteId: Long? = null) {
        val widget = NoteWidget()
        if (noteId == null) {
            widget.updateAll(context)
            return
        }

        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(NoteWidget::class.java)
        for (glanceId in glanceIds) {
            val appWidgetId = manager.getAppWidgetId(glanceId)
            val mappedNoteId = WidgetNoteMappingStore.getNoteId(context, appWidgetId)
            if (mappedNoteId == noteId) {
                widget.update(context, glanceId)
            }
        }
    }

    suspend fun refreshWidgetById(context: Context, appWidgetId: Int) {
        val manager = GlanceAppWidgetManager(context)
        val glanceId = manager.getGlanceIds(NoteWidget::class.java)
            .firstOrNull { manager.getAppWidgetId(it) == appWidgetId }
            ?: return
        NoteWidget().update(context, glanceId)
    }
}

