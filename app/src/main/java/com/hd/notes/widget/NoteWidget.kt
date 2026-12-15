package com.hd.notes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.hd.notes.HdNotesApplication
import com.hd.notes.MainActivity
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.NoteColor
import kotlinx.coroutines.flow.first

private val WidgetBackground = Color(0xFF141418)
private val WidgetHeaderSurface = Color(0xFF1E1E24)
private val WidgetPrimaryText = Color(0xFFF5F5F7)
private val WidgetSecondaryText = Color(0xFF9E9EA7)
private val WidgetAccent = Color(0xFF5B9BD5)

class NoteWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val appWidgetId = GlanceAppWidgetManager(appContext).getAppWidgetId(id)
        val app = appContext as HdNotesApplication
        val initialNotes = app.noteRepository.observeAllNotes().first()

        provideContent {
            val prefs = currentState<Preferences>()
            val allNotes by app.noteRepository.observeAllNotes()
                .collectAsState(initial = initialNotes)
            val noteId = prefs[NOTE_ID_KEY] ?: WidgetNoteMappingStore.getNoteId(appContext, appWidgetId)
            val note = if (noteId != null && noteId > 0L) {
                allNotes.firstOrNull { it.id == noteId }
            } else {
                null
            }

            NoteWidgetContent(
                context = appContext,
                appWidgetId = appWidgetId,
                mappedNoteId = noteId,
                note = note
            )
        }
    }

    companion object {
        val NOTE_ID_KEY = longPreferencesKey("mapped_note_id")
    }
}

@Composable
private fun NoteWidgetContent(
    context: Context,
    appWidgetId: Int,
    mappedNoteId: Long?,
    note: Note?
) {
    val configIntent = Intent(context, NoteWidgetConfigActivity::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = Uri.parse("hdnotes://widget-config/$appWidgetId")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

    if (mappedNoteId == null || mappedNoteId <= 0L || note == null) {
        val title = if (mappedNoteId == null || mappedNoteId <= 0L) "Select a note" else "Note deleted"
        val subtitle = if (mappedNoteId == null || mappedNoteId <= 0L) {
            "Tap to choose a note for this widget"
        } else {
            "This note was removed. Tap to choose another note."
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(WidgetBackground))
                .cornerRadius(16.dp)
                .clickable(actionStartActivity(configIntent))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = ColorProvider(WidgetPrimaryText),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = subtitle,
                style = TextStyle(
                    color = ColorProvider(WidgetSecondaryText),
                    fontSize = 12.sp
                )
            )
        }
        return
    }

    val openNoteIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        putExtra(MainActivity.EXTRA_NOTE_ID, note.id)
        data = Uri.parse("hdnotes://note/${note.id}")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val noteColor = NoteColor.fromKey(note.colorKey)
    val cardBackground = if (noteColor == NoteColor.DEFAULT) {
        WidgetBackground
    } else {
        Color(noteColor.surfaceHex)
    }
    val headerBackground = if (noteColor == NoteColor.DEFAULT) {
        WidgetHeaderSurface
    } else {
        Color(noteColor.widgetHeaderHex)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(cardBackground))
            .cornerRadius(16.dp)
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ColorProvider(headerBackground))
                .cornerRadius(10.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = note.title.ifBlank { "Untitled" },
                style = TextStyle(
                    color = ColorProvider(
                        if (note.title.isBlank()) WidgetSecondaryText else WidgetPrimaryText
                    ),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openNoteIntent))
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "Switch",
                style = TextStyle(
                    color = ColorProvider(WidgetAccent),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier
                    .clickable(actionStartActivity(configIntent))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (note.isChecklist) {
            val items = note.checklistItems
                .filter { it.text.isNotBlank() }
                .sortedBy { it.isChecked }
            if (items.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivity(openNoteIntent)),
                    contentAlignment = Alignment.TopStart
                ) {
                    Text(
                        text = "Empty checklist",
                        style = TextStyle(
                            color = ColorProvider(WidgetSecondaryText),
                            fontSize = 13.sp
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = GlanceModifier.fillMaxSize()
                ) {
                    items(items = items, itemId = { it.id.hashCode().toLong() }) { item ->
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CheckBox(
                                checked = item.isChecked,
                                onCheckedChange = actionRunCallback<ToggleChecklistItemAction>(
                                    actionParametersOf(
                                        PARAM_NOTE_ID to note.id,
                                        PARAM_ITEM_ID to item.id
                                    )
                                ),
                                text = item.text,
                                style = TextStyle(
                                    color = ColorProvider(
                                        if (item.isChecked) WidgetSecondaryText else WidgetPrimaryText
                                    ),
                                    fontSize = 13.sp,
                                    textDecoration = if (item.isChecked) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    }
                                ),
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ColorProvider(WidgetAccent),
                                    uncheckedColor = ColorProvider(WidgetSecondaryText)
                                ),
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openNoteIntent)),
                contentAlignment = Alignment.TopStart
            ) {
                Text(
                    text = note.content.ifBlank { "Tap to edit..." },
                    style = TextStyle(
                        color = ColorProvider(
                            if (note.content.isBlank()) WidgetSecondaryText else WidgetPrimaryText
                        ),
                        fontSize = 13.sp
                    )
                )
            }
        }
    }
}

private val PARAM_NOTE_ID = ActionParameters.Key<Long>("note_id")
private val PARAM_ITEM_ID = ActionParameters.Key<String>("item_id")

class ToggleChecklistItemAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val noteId = parameters[PARAM_NOTE_ID] ?: return
        val itemId = parameters[PARAM_ITEM_ID] ?: return

        val app = context.applicationContext as HdNotesApplication
        val note = app.noteRepository.getNoteById(noteId) ?: return
        val updatedItems = note.checklistItems.map { item ->
            if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
        }
        app.noteRepository.saveNote(note.copy(checklistItems = updatedItems))
    }
}

open class NoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { appWidgetId ->
            WidgetNoteMappingStore.removeWidget(context, appWidgetId)
        }
    }
}

class NoteWidgetReceiver2 : NoteWidgetReceiver()
class NoteWidgetReceiver3 : NoteWidgetReceiver()
class NoteWidgetReceiver4 : NoteWidgetReceiver()
class NoteWidgetReceiver5 : NoteWidgetReceiver()
class NoteWidgetReceiver6 : NoteWidgetReceiver()
class NoteWidgetReceiver7 : NoteWidgetReceiver()
class NoteWidgetReceiver8 : NoteWidgetReceiver()
class NoteWidgetReceiver9 : NoteWidgetReceiver()
class NoteWidgetReceiver10 : NoteWidgetReceiver()
