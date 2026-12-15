package com.hd.notes.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hd.notes.domain.model.ChecklistItem
import com.hd.notes.ui.theme.BackgroundBlack
import com.hd.notes.ui.theme.DangerRed
import com.hd.notes.ui.theme.DividerDark
import com.hd.notes.ui.theme.MutedBlueAccent
import com.hd.notes.ui.theme.PrimaryText
import com.hd.notes.ui.theme.SecondaryText
import com.hd.notes.ui.theme.SurfaceDark
import com.hd.notes.util.DateTimeFormatterUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onNavigateBack: () -> Unit,
    onOpenVersionHistory: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onNavigateBack()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.flushSave()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.flushSave()
        }
    }

    BackHandler {
        viewModel.flushSave()
        onNavigateBack()
    }

    Scaffold(
        containerColor = BackgroundBlack,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.flushSave()
                            onNavigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryText
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::onToggleChecklistMode) {
                        Icon(
                            imageVector = if (uiState.isChecklist) {
                                Icons.AutoMirrored.Outlined.Notes
                            } else {
                                Icons.Default.CheckBox
                            },
                            contentDescription = if (uiState.isChecklist) {
                                "Switch to plain text"
                            } else {
                                "Switch to checklist"
                            },
                            tint = MutedBlueAccent
                        )
                    }

                    if (uiState.id > 0L) {
                        IconButton(
                            onClick = {
                                viewModel.flushSave()
                                onOpenVersionHistory(uiState.id)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Version history",
                                tint = SecondaryText
                            )
                        }
                    }

                    if (uiState.id > 0L || uiState.toNote().hasContent()) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = SecondaryText
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundBlack
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = PrimaryText),
                cursorBrush = SolidColor(MutedBlueAccent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    if (uiState.title.isEmpty()) {
                        Text(
                            text = "Title",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SecondaryText.copy(alpha = 0.6f)
                        )
                    }
                    innerTextField()
                }
            )

            if (uiState.createdAt > 0L || uiState.updatedAt > 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                TimestampMetadata(
                    createdAt = uiState.createdAt,
                    updatedAt = uiState.updatedAt
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DividerDark, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.isChecklist) {
                ChecklistEditor(
                    items = uiState.checklistItems,
                    onItemToggle = viewModel::onChecklistItemToggle,
                    onItemTextChange = viewModel::onChecklistItemTextChange,
                    onRemoveItem = viewModel::onRemoveChecklistItem,
                    onAddItem = viewModel::onAddChecklistItem
                )
            } else {
                BasicTextField(
                    value = uiState.content,
                    onValueChange = viewModel::onContentChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = PrimaryText),
                    cursorBrush = SolidColor(MutedBlueAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    decorationBox = { innerTextField ->
                        if (uiState.content.isEmpty()) {
                            Text(
                                text = "Start writing...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SecondaryText.copy(alpha = 0.6f)
                            )
                        }
                        innerTextField()
                    }
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SurfaceDark,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText,
            title = { Text("Delete note?") },
            text = { Text("This note will be permanently removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteNote()
                    }
                ) {
                    Text("Delete", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = PrimaryText)
                }
            }
        )
    }
}

@Composable
private fun TimestampMetadata(
    createdAt: Long,
    updatedAt: Long
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (updatedAt > 0L) {
            Text(
                text = "Updated ${DateTimeFormatterUtil.formatDateTime(updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
        if (createdAt > 0L) {
            Text(
                text = "Created ${DateTimeFormatterUtil.formatDateTime(createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun ChecklistEditor(
    items: List<ChecklistItem>,
    onItemToggle: (String) -> Unit,
    onItemTextChange: (String, String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddItem: () -> String
) {
    var pendingFocusItemId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { item ->
            ChecklistItemRow(
                item = item,
                shouldRequestFocus = item.id == pendingFocusItemId,
                onFocusRequested = { pendingFocusItemId = null },
                onToggle = { onItemToggle(item.id) },
                onTextChange = { onItemTextChange(item.id, it) },
                onRemove = { onRemoveItem(item.id) }
            )
        }

        TextButton(
            onClick = {
                pendingFocusItemId = onAddItem()
            },
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MutedBlueAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Add item",
                color = MutedBlueAccent,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ChecklistItemRow(
    item: ChecklistItem,
    shouldRequestFocus: Boolean,
    onFocusRequested: () -> Unit,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(shouldRequestFocus) {
        if (shouldRequestFocus) {
            focusRequester.requestFocus()
            onFocusRequested()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.isChecked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MutedBlueAccent,
                uncheckedColor = SecondaryText,
                checkmarkColor = BackgroundBlack
            )
        )

        BasicTextField(
            value = item.text,
            onValueChange = onTextChange,
            textStyle = TextStyle(
                color = if (item.isChecked) SecondaryText else PrimaryText,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
            ),
            cursorBrush = SolidColor(MutedBlueAccent),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .padding(vertical = 8.dp),
            decorationBox = { innerTextField ->
                if (item.text.isEmpty()) {
                    Text(
                        text = "List item",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SecondaryText.copy(alpha = 0.5f)
                    )
                }
                innerTextField()
            }
        )

        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove item",
                tint = SecondaryText.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

