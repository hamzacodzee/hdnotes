package com.hd.notes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hd.notes.ui.navigation.NotesNavGraph
import com.hd.notes.ui.theme.HdNotesTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0F")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D0F"))
        )

        val app = application as HdNotesApplication
        setContent {
            HdNotesTheme {
                NotesNavGraph(noteRepository = app.noteRepository)
            }
        }
    }
}

