package com.hd.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hd.notes.ui.navigation.NotesNavGraph
import com.hd.notes.ui.theme.HdNotesTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingOpenNoteId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0F")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0F"))
        )

        pendingOpenNoteId.value = extractNoteId(intent)

        val app = application as HdNotesApplication
        setContent {
            val openNoteId by pendingOpenNoteId.collectAsStateWithLifecycle()

            HdNotesTheme {
                NotesNavGraph(
                    noteRepository = app.noteRepository,
                    openNoteId = openNoteId,
                    onOpenNoteHandled = { pendingOpenNoteId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenNoteId.value = extractNoteId(intent)
    }

    private fun extractNoteId(intent: Intent?): Long? {
        val id = intent?.getLongExtra(EXTRA_NOTE_ID, -1L) ?: -1L
        return if (id > 0L) id else null
    }

    companion object {
        const val EXTRA_NOTE_ID = "extra_note_id"
    }
}
