package com.hd.notes.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hd.notes.domain.model.Note
import com.hd.notes.ui.theme.BackgroundBlack
import com.hd.notes.ui.theme.DividerDark
import com.hd.notes.ui.theme.MutedBlueAccent
import com.hd.notes.ui.theme.PrimaryText
import com.hd.notes.ui.theme.SecondaryText
import com.hd.notes.ui.theme.SurfaceDark
import com.hd.notes.util.DateTimeFormatterUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    viewModel: NotesListViewModel,
    onCreateNote: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onOpenBackup: () -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "HD Notes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PrimaryText
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundBlack,
                    titleContentColor = PrimaryText
                ),
                actions = {
                    IconButton(onClick = onOpenBackup) {
                        Icon(
                            imageVector = Icons.Outlined.SettingsBackupRestore,
                            contentDescription = "Backup & Restore",
                            tint = SecondaryText
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNote,
                containerColor = MutedBlueAccent,
                contentColor = BackgroundBlack,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New note"
                )
            }
        }
    ) { innerPadding ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No notes yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap + to create a note",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = notes,
                    key = { it.id }
                ) { note ->
                    NotePreviewCard(
                        note = note,
                        onClick = { onOpenNote(note.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotePreviewCard(
    note: Note,
    onClick: () -> Unit
) {
    val titleText = note.title.ifBlank { "Untitled" }
    val previewText = buildNotePreview(note)
    val updatedText = DateTimeFormatterUtil.formatDateTime(note.updatedAt)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                color = if (note.title.isBlank()) SecondaryText else PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (previewText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (updatedText.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = updatedText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        }
    }
}

private fun buildNotePreview(note: Note): String {
    if (note.isChecklist) {
        val nonEmptyItems = note.checklistItems.filter { it.text.isNotBlank() }
        if (nonEmptyItems.isEmpty()) return ""
        val doneCount = nonEmptyItems.count { it.isChecked }
        val itemsSummary = nonEmptyItems.take(3).joinToString(" · ") { item ->
            val mark = if (item.isChecked) "✓" else "○"
            "$mark ${item.text.trim()}"
        }
        return "$doneCount/${nonEmptyItems.size} · $itemsSummary"
    }
    return note.content.trim()
}

