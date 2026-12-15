package com.hd.notes.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hd.notes.R
import com.hd.notes.domain.model.ChecklistItem
import com.hd.notes.domain.model.NoteColor
import com.hd.notes.ui.theme.BackgroundBlack
import com.hd.notes.ui.theme.DangerRed
import com.hd.notes.ui.theme.DividerDark
import com.hd.notes.ui.theme.MutedBlueAccent
import com.hd.notes.ui.theme.PrimaryText
import com.hd.notes.ui.theme.SecondaryText
import com.hd.notes.ui.theme.SurfaceDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onNavigateBack: () -> Unit,
    onOpenVersionHistory: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val selectedColor = NoteColor.fromKey(uiState.colorKey)
    val editorBackground = if (selectedColor == NoteColor.DEFAULT) {
        BackgroundBlack
    } else {
        Color(selectedColor.surfaceHex)
    }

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
        containerColor = editorBackground,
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
                    IconButton(onClick = { showColorDialog = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_palette),
                            contentDescription = "Note color",
                            tint = SecondaryText
                        )
                    }

                    IconButton(onClick = viewModel::onToggleChecklistMode) {
                        Icon(
                            painter = painterResource(
                                if (uiState.isChecklist) {
                                    R.drawable.ic_notes
                                } else {
                                    R.drawable.ic_checkbox
                                }
                            ),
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
                                painter = painterResource(R.drawable.ic_history),
                                contentDescription = "Version history",
                                tint = SecondaryText
                            )
                        }
                    }

                    if (uiState.id > 0L || uiState.toNote().hasContent()) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = "Delete note",
                                tint = SecondaryText
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = editorBackground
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

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isChecklist) {
                ChecklistEditor(
                    items = uiState.checklistItems,
                    onItemToggle = viewModel::onChecklistItemToggle,
                    onItemTextChange = viewModel::onChecklistItemTextChange,
                    onRemoveItem = viewModel::onRemoveChecklistItem,
                    onAddItem = viewModel::onAddChecklistItem,
                    onAddItemAfter = viewModel::onAddChecklistItemAfter,
                    onMoveItem = viewModel::onMoveChecklistItem
                )
            } else {
                BasicTextField(
                    value = uiState.content,
                    onValueChange = viewModel::onContentChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = PrimaryText),
                    cursorBrush = SolidColor(MutedBlueAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 320.dp),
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

    if (showColorDialog) {
        ColorPaletteDialog(
            selectedColor = selectedColor,
            onSelectColor = { color ->
                viewModel.onColorChange(color)
                showColorDialog = false
            },
            onDismiss = { showColorDialog = false }
        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPaletteDialog(
    selectedColor: NoteColor,
    onSelectColor: (NoteColor) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = PrimaryText,
        title = { Text("Note Color") },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                NoteColor.entries.forEach { colorOption ->
                    val isSelected = colorOption == selectedColor
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(colorOption.surfaceHex))
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MutedBlueAccent else DividerDark
                                ),
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(colorOption) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = colorOption.label,
                                tint = PrimaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PrimaryText)
            }
        }
    )
}

@Composable
private fun ChecklistEditor(
    items: List<ChecklistItem>,
    onItemToggle: (String) -> Unit,
    onItemTextChange: (String, String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddItem: () -> String,
    onAddItemAfter: (String) -> String,
    onMoveItem: (String, String) -> Unit
) {
    var pendingFocusItemId by remember { mutableStateOf<String?>(null) }
    var isCheckedExpanded by remember { mutableStateOf(false) }

    val uncheckedItems = remember(items) { items.filter { !it.isChecked } }
    val checkedItems = remember(items) { items.filter { it.isChecked } }

    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        uncheckedItems.forEachIndexed { index, item ->
            val isDragging = draggedItemId == item.id
            ChecklistItemRow(
                item = item,
                shouldRequestFocus = item.id == pendingFocusItemId,
                onFocusRequested = { pendingFocusItemId = null },
                showDragHandle = uncheckedItems.size > 1,
                dragTranslationY = if (isDragging) dragOffsetY else 0f,
                isDragging = isDragging,
                onMeasuredHeight = { height -> itemHeights[item.id] = height },
                onDragStart = {
                    draggedItemId = item.id
                    dragOffsetY = 0f
                },
                onDragDelta = { deltaY ->
                    dragOffsetY += deltaY
                    val currentIndex = uncheckedItems.indexOfFirst { it.id == item.id }
                    if (currentIndex >= 0) {
                        val currentHeight = (itemHeights[item.id] ?: 120).toFloat()
                        if (dragOffsetY > currentHeight * 0.6f && currentIndex < uncheckedItems.lastIndex) {
                            val target = uncheckedItems[currentIndex + 1]
                            onMoveItem(item.id, target.id)
                            dragOffsetY -= (itemHeights[target.id] ?: currentHeight.toInt()).toFloat()
                        } else if (dragOffsetY < -currentHeight * 0.6f && currentIndex > 0) {
                            val target = uncheckedItems[currentIndex - 1]
                            onMoveItem(item.id, target.id)
                            dragOffsetY += (itemHeights[target.id] ?: currentHeight.toInt()).toFloat()
                        }
                    }
                },
                onDragEnd = {
                    draggedItemId = null
                    dragOffsetY = 0f
                },
                onToggle = { onItemToggle(item.id) },
                onTextChange = { onItemTextChange(item.id, it) },
                onEnterPressed = { pendingFocusItemId = onAddItemAfter(item.id) },
                onRemove = { onRemoveItem(item.id) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    pendingFocusItemId = onAddItem()
                }
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MutedBlueAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Add item",
                color = MutedBlueAccent,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (checkedItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = DividerDark, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isCheckedExpanded = !isCheckedExpanded }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = if (isCheckedExpanded) "Collapse checked items" else "Expand checked items",
                    tint = SecondaryText,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (isCheckedExpanded) 90f else 0f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val label = if (checkedItems.size == 1) {
                    "1 Checked Item"
                } else {
                    "${checkedItems.size} Checked Items"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            }

            if (isCheckedExpanded) {
                checkedItems.forEach { item ->
                    ChecklistItemRow(
                        item = item,
                        shouldRequestFocus = false,
                        onFocusRequested = {},
                        showDragHandle = false,
                        dragTranslationY = 0f,
                        isDragging = false,
                        onMeasuredHeight = {},
                        onDragStart = {},
                        onDragDelta = {},
                        onDragEnd = {},
                        onToggle = { onItemToggle(item.id) },
                        onTextChange = { onItemTextChange(item.id, it) },
                        onEnterPressed = { pendingFocusItemId = onAddItemAfter(item.id) },
                        onRemove = { onRemoveItem(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistItemRow(
    item: ChecklistItem,
    shouldRequestFocus: Boolean,
    onFocusRequested: () -> Unit,
    showDragHandle: Boolean,
    dragTranslationY: Float,
    isDragging: Boolean,
    onMeasuredHeight: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onEnterPressed: () -> Unit,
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
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
                alpha = if (isDragging) 0.92f else 1f
            }
            .onSizeChanged { onMeasuredHeight(it.height) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDragHandle) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.y)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_drag_handle),
                    contentDescription = "Reorder item",
                    tint = SecondaryText.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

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
            onValueChange = { updated ->
                if (updated.contains('\n')) {
                    onTextChange(updated.replace("\n", ""))
                    onEnterPressed()
                } else {
                    onTextChange(updated)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onEnterPressed() }),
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

