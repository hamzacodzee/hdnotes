package com.hd.notes.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.hd.notes.HdNotesApplication
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.NoteColor
import com.hd.notes.ui.theme.BackgroundBlack
import com.hd.notes.ui.theme.DividerDark
import com.hd.notes.ui.theme.HdNotesTheme
import com.hd.notes.ui.theme.MutedBlueAccent
import com.hd.notes.ui.theme.PrimaryText
import com.hd.notes.ui.theme.SecondaryText
import com.hd.notes.ui.theme.SurfaceDark
import com.hd.notes.util.DateTimeFormatterUtil
import kotlinx.coroutines.launch

/**
 * Configuration activity allowing the user to select or change the note displayed by a widget.
 */
class NoteWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0F")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0F"))
        )

        val app = application as HdNotesApplication
        val currentNoteId = WidgetNoteMappingStore.getNoteId(this, appWidgetId)

        setContent {
            val notes by app.noteRepository.observeAllNotes()
                .collectAsStateWithLifecycle(initialValue = emptyList())

            HdNotesTheme {
                WidgetConfigScreen(
                    notes = notes,
                    selectedNoteId = currentNoteId,
                    onSelectNote = { note -> selectNoteAndFinish(note.id) }
                )
            }
        }
    }

    private fun selectNoteAndFinish(noteId: Long) {
        val appContext = applicationContext
        WidgetNoteMappingStore.setNoteId(appContext, appWidgetId, noteId)
        val resultValue = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultValue)
        lifecycleScope.launch {
            runCatching {
                WidgetRefreshManager.assignNoteAndRefreshWidget(appContext, appWidgetId, noteId)
            }
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigScreen(
    notes: List<Note>,
    selectedNoteId: Long?,
    onSelectNote: (Note) -> Unit
) {
    Scaffold(
        containerColor = BackgroundBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Select Note for Widget",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundBlack
                )
            )
        }
    ) { innerPadding ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Create a note in hdnotes first, then add or configure this widget.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = notes, key = { it.id }) { note ->
                    val isSelected = note.id == selectedNoteId
                    val cardColor = Color(NoteColor.fromKey(note.colorKey).surfaceHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectNote(note) },
                        color = cardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MutedBlueAccent else Color.White.copy(alpha = 0.08f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title.ifBlank { "Untitled" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (note.title.isBlank()) SecondaryText else PrimaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = DateTimeFormatterUtil.formatDateTime(note.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MutedBlueAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

