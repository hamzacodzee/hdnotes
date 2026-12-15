package com.hd.notes.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hd.notes.domain.model.ChecklistItem
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.NoteColor
import com.hd.notes.domain.repository.NoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class NoteEditorUiState(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val isChecklist: Boolean = false,
    val checklistItems: List<ChecklistItem> = emptyList(),
    val colorKey: String = NoteColor.DEFAULT.key,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val isLoaded: Boolean = false,
    val isDeleted: Boolean = false
) {
    fun toNote(): Note = Note(
        id = id,
        title = title,
        content = content,
        isChecklist = isChecklist,
        checklistItems = checklistItems,
        colorKey = colorKey,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

/**
 * ViewModel for creating and editing notes with debounced automatic saving.
 */
class NoteEditorViewModel(
    private val noteId: Long,
    private val noteRepository: NoteRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private var lastSavedSnapshot: Note? = null
    private val saveMutex = Mutex()

    init {
        loadNote()
    }

    private fun loadNote() {
        viewModelScope.launch {
            if (noteId > 0L) {
                val existing = noteRepository.getNoteById(noteId)
                if (existing != null) {
                    lastSavedSnapshot = existing
                    _uiState.value = NoteEditorUiState(
                        id = existing.id,
                        title = existing.title,
                        content = existing.content,
                        isChecklist = existing.isChecklist,
                        checklistItems = existing.checklistItems,
                        colorKey = existing.colorKey,
                        createdAt = existing.createdAt,
                        updatedAt = existing.updatedAt,
                        isLoaded = true
                    )
                    return@launch
                }
            }
            _uiState.value = NoteEditorUiState(isLoaded = true)
        }
    }

    fun refreshFromRepository() {
        val currentId = _uiState.value.id.takeIf { it > 0L } ?: noteId
        if (currentId <= 0L) return

        autoSaveJob?.cancel()
        viewModelScope.launch {
            val refreshed = noteRepository.getNoteById(currentId) ?: return@launch
            lastSavedSnapshot = refreshed
            _uiState.value = NoteEditorUiState(
                id = refreshed.id,
                title = refreshed.title,
                content = refreshed.content,
                isChecklist = refreshed.isChecklist,
                checklistItems = refreshed.checklistItems,
                colorKey = refreshed.colorKey,
                createdAt = refreshed.createdAt,
                updatedAt = refreshed.updatedAt,
                isLoaded = true
            )
        }
    }

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle) }
        scheduleAutoSave()
    }

    fun onContentChange(newContent: String) {
        _uiState.update { it.copy(content = newContent) }
        scheduleAutoSave()
    }

    fun onColorChange(color: NoteColor) {
        _uiState.update { it.copy(colorKey = color.key) }
        scheduleAutoSave()
    }

    fun onToggleChecklistMode() {
        _uiState.update { state ->
            val targetChecklist = !state.isChecklist
            if (targetChecklist) {
                val items = if (state.checklistItems.isEmpty() && state.content.isNotBlank()) {
                    state.content.lines()
                        .filter { it.isNotBlank() }
                        .map { ChecklistItem(text = it.trim()) }
                } else if (state.checklistItems.isEmpty()) {
                    listOf(ChecklistItem())
                } else {
                    state.checklistItems
                }
                state.copy(isChecklist = true, checklistItems = items)
            } else {
                val text = if (state.content.isBlank() && state.checklistItems.isNotEmpty()) {
                    state.checklistItems
                        .filter { it.text.isNotBlank() }
                        .joinToString("\n") { it.text }
                } else {
                    state.content
                }
                state.copy(isChecklist = false, content = text)
            }
        }
        scheduleAutoSave()
    }

    fun onAddChecklistItem(): String {
        val newItem = ChecklistItem()
        _uiState.update { state ->
            state.copy(checklistItems = state.checklistItems + newItem)
        }
        scheduleAutoSave()
        return newItem.id
    }

    fun onAddChecklistItemAfter(afterItemId: String): String {
        val newItem = ChecklistItem()
        _uiState.update { state ->
            val index = state.checklistItems.indexOfFirst { it.id == afterItemId }
            val updated = if (index >= 0) {
                state.checklistItems.toMutableList().apply { add(index + 1, newItem) }
            } else {
                state.checklistItems + newItem
            }
            state.copy(checklistItems = updated)
        }
        scheduleAutoSave()
        return newItem.id
    }

    fun onChecklistItemTextChange(itemId: String, newText: String) {
        _uiState.update { state ->
            state.copy(
                checklistItems = state.checklistItems.map { item ->
                    if (item.id == itemId) item.copy(text = newText) else item
                }
            )
        }
        scheduleAutoSave()
    }

    fun onChecklistItemToggle(itemId: String) {
        _uiState.update { state ->
            state.copy(
                checklistItems = state.checklistItems.map { item ->
                    if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
                }
            )
        }
        scheduleAutoSave()
    }

    fun onRemoveChecklistItem(itemId: String) {
        _uiState.update { state ->
            state.copy(
                checklistItems = state.checklistItems.filterNot { it.id == itemId }
            )
        }
        scheduleAutoSave()
    }

    fun onMoveChecklistItem(fromId: String, toId: String) {
        if (fromId == toId) return
        _uiState.update { state ->
            val mutable = state.checklistItems.toMutableList()
            val fromIndex = mutable.indexOfFirst { it.id == fromId }
            val toIndex = mutable.indexOfFirst { it.id == toId }
            if (fromIndex < 0 || toIndex < 0) return@update state
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            state.copy(checklistItems = mutable)
        }
        scheduleAutoSave()
    }

    fun deleteNote() {
        autoSaveJob?.cancel()
        val currentId = _uiState.value.id
        _uiState.update { it.copy(isDeleted = true) }
        if (currentId > 0L) {
            CoroutineScope(ioDispatcher).launch {
                noteRepository.deleteNote(currentId)
            }
        }
    }

    fun flushSave() {
        autoSaveJob?.cancel()
        val state = _uiState.value
        if (!state.isLoaded || state.isDeleted) return

        CoroutineScope(ioDispatcher).launch {
            persistLatestNote()
        }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(AUTO_SAVE_DELAY_MS)
            persistLatestNote()
        }
    }

    private suspend fun persistLatestNote() {
        saveMutex.withLock {
            val state = _uiState.value
            if (!state.isLoaded || state.isDeleted) return

            val candidate = state.toNote()
            if (candidate.id == 0L && !candidate.hasContent()) {
                return
            }

            val snapshot = lastSavedSnapshot
            if (snapshot != null && candidate.id > 0L && candidate.hasSameContentAs(snapshot)) {
                return
            }

            val savedId = withContext(ioDispatcher + NonCancellable) {
                val id = noteRepository.saveNote(candidate)
                val savedNote = noteRepository.getNoteById(id)
                if (savedNote != null) {
                    lastSavedSnapshot = savedNote
                    _uiState.update { current ->
                        current.copy(
                            id = savedNote.id,
                            createdAt = savedNote.createdAt,
                            updatedAt = savedNote.updatedAt
                        )
                    }
                }
                id
            }
            if (state.id == 0L && savedId > 0L) {
                _uiState.update { it.copy(id = savedId) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        flushSave()
    }

    class Factory(
        private val noteId: Long,
        private val noteRepository: NoteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoteEditorViewModel(noteId, noteRepository) as T
        }
    }

    companion object {
        private const val AUTO_SAVE_DELAY_MS = 1_200L
    }
}

