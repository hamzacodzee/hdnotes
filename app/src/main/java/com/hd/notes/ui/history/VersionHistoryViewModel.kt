package com.hd.notes.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hd.notes.domain.model.NoteVersion
import com.hd.notes.domain.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for viewing and restoring up to 3 previous versions of a note.
 */
class VersionHistoryViewModel(
    private val noteId: Long,
    private val noteRepository: NoteRepository
) : ViewModel() {

    val versions: StateFlow<List<NoteVersion>> = noteRepository.observeVersionsForNote(noteId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _restoreCompleted = MutableStateFlow(false)
    val restoreCompleted: StateFlow<Boolean> = _restoreCompleted.asStateFlow()

    fun restoreVersion(versionId: Long) {
        viewModelScope.launch {
            val restored = noteRepository.restoreVersion(noteId, versionId)
            if (restored) {
                _restoreCompleted.value = true
            }
        }
    }

    class Factory(
        private val noteId: Long,
        private val noteRepository: NoteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VersionHistoryViewModel(noteId, noteRepository) as T
        }
    }
}

