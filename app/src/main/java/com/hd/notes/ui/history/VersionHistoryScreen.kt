package com.hd.notes.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hd.notes.R
import com.hd.notes.domain.model.NoteColor
import com.hd.notes.domain.model.NoteVersion
import com.hd.notes.ui.theme.BackgroundBlack
import com.hd.notes.ui.theme.DividerDark
import com.hd.notes.ui.theme.MutedBlueAccent
import com.hd.notes.ui.theme.PrimaryText
import com.hd.notes.ui.theme.SecondaryText
import com.hd.notes.ui.theme.SurfaceDark
import com.hd.notes.util.DateTimeFormatterUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VersionHistoryScreen(
    viewModel: VersionHistoryViewModel,
    onNavigateBack: () -> Unit,
    onVersionRestored: () -> Unit
) {
    val versions by viewModel.versions.collectAsStateWithLifecycle()
    val restoreCompleted by viewModel.restoreCompleted.collectAsStateWithLifecycle()

    var viewingVersion by remember { mutableStateOf<NoteVersion?>(null) }
    var confirmRestoreVersion by remember { mutableStateOf<NoteVersion?>(null) }

    LaunchedEffect(restoreCompleted) {
        if (restoreCompleted) {
            onVersionRestored()
        }
    }

    Scaffold(
        containerColor = BackgroundBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Version History",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundBlack
                )
            )
        }
    ) { innerPadding ->
        if (versions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No previous versions yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Up to 3 previous versions are saved automatically when you edit this note.",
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
                    items = versions,
                    key = { it.id }
                ) { version ->
                    VersionCard(
                        version = version,
                        onView = { viewingVersion = version },
                        onRestore = { confirmRestoreVersion = version }
                    )
                }
            }
        }
    }

    viewingVersion?.let { version ->
        VersionPreviewDialog(
            version = version,
            onDismiss = { viewingVersion = null },
            onRestore = {
                viewingVersion = null
                confirmRestoreVersion = version
            }
        )
    }

    confirmRestoreVersion?.let { version ->
        AlertDialog(
            onDismissRequest = { confirmRestoreVersion = null },
            containerColor = SurfaceDark,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText,
            title = { Text("Restore this version?") },
            text = {
                Text("Your current note content will be saved in version history before restoring.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestoreVersion = null
                        viewModel.restoreVersion(version.id)
                    }
                ) {
                    Text("Restore", color = MutedBlueAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestoreVersion = null }) {
                    Text("Cancel", color = PrimaryText)
                }
            }
        )
    }
}

@Composable
private fun VersionCard(
    version: NoteVersion,
    onView: () -> Unit,
    onRestore: () -> Unit
) {
    val timestamp = DateTimeFormatterUtil.formatDateTime(version.noteUpdatedAt)
    val title = version.title.ifBlank { "Untitled" }
    val preview = buildVersionPreview(version)
    val cardColor = Color(NoteColor.fromKey(version.colorKey).surfaceHex)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = cardColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = MutedBlueAccent
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (version.title.isBlank()) SecondaryText else PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (preview.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onView) {
                    Text("View", color = PrimaryText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onRestore) {
                    Text("Restore", color = MutedBlueAccent)
                }
            }
        }
    }
}

@Composable
private fun VersionPreviewDialog(
    version: NoteVersion,
    onDismiss: () -> Unit,
    onRestore: () -> Unit
) {
    val timestamp = DateTimeFormatterUtil.formatDateTime(version.noteUpdatedAt)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = PrimaryText,
        textContentColor = PrimaryText,
        title = {
            Column {
                Text(
                    text = version.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                HorizontalDivider(color = DividerDark, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                if (version.isChecklist) {
                    val items = version.checklistItems.filter { it.text.isNotBlank() }
                    if (items.isEmpty()) {
                        Text(
                            text = "Empty checklist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items.forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(
                                            if (item.isChecked) {
                                                R.drawable.ic_checkbox
                                            } else {
                                                R.drawable.ic_checkbox_outline
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = if (item.isChecked) MutedBlueAccent else SecondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (item.isChecked) {
                                                TextDecoration.LineThrough
                                            } else {
                                                TextDecoration.None
                                            }
                                        ),
                                        color = if (item.isChecked) SecondaryText else PrimaryText
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = version.content.ifBlank { "No content" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (version.content.isBlank()) SecondaryText else PrimaryText
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRestore) {
                Text("Restore", color = MutedBlueAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PrimaryText)
            }
        }
    )
}

private fun buildVersionPreview(version: NoteVersion): String {
    if (version.isChecklist) {
        val nonEmptyItems = version.checklistItems.filter { it.text.isNotBlank() }
        if (nonEmptyItems.isEmpty()) return ""
        val doneCount = nonEmptyItems.count { it.isChecked }
        val itemsSummary = nonEmptyItems.take(3).joinToString(" · ") { item ->
            val mark = if (item.isChecked) "✓" else "○"
            "$mark ${item.text.trim()}"
        }
        return "$doneCount/${nonEmptyItems.size} · $itemsSummary"
    }
    return version.content.trim()
}

