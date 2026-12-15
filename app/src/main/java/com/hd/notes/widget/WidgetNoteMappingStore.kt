package com.hd.notes.widget

import android.content.Context

/**
 * Persists the association between Android home screen widget IDs and note IDs.
 */
object WidgetNoteMappingStore {

    private const val PREFS_NAME = "hdnotes_widget_mappings"
    private const val KEY_PREFIX = "widget_note_"

    fun getNoteId(context: Context, appWidgetId: Int): Long? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_PREFIX$appWidgetId"
        if (!prefs.contains(key)) return null
        val noteId = prefs.getLong(key, -1L)
        return if (noteId > 0L) noteId else null
    }

    fun setNoteId(context: Context, appWidgetId: Int, noteId: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong("$KEY_PREFIX$appWidgetId", noteId).commit()
    }

    fun removeWidget(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_PREFIX$appWidgetId").apply()
    }

    fun getWidgetIdsForNote(context: Context, noteId: Long): List<Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.entries.mapNotNull { (key, value) ->
            if (key.startsWith(KEY_PREFIX) && value == noteId) {
                key.removePrefix(KEY_PREFIX).toIntOrNull()
            } else {
                null
            }
        }
    }
}

