package com.hd.notes.ui.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hd.notes.data.backup.BackupSerializer
import com.hd.notes.domain.model.RestoreMode
import com.hd.notes.domain.model.RestorePreview
import com.hd.notes.domain.repository.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupUiState(
    val isBusy: Boolean = false,
    val pendingRestore: RestorePreview? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel coordinating manual JSON backup export and safe transactional restore via SAF.
 */
class BackupViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun exportBackup(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            try {
                val payload = noteRepository.exportBackup()
                val json = BackupSerializer.toJson(payload)
                withContext(Dispatchers.IO) {
                    val outputStream = contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open destination file.")
                    outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(json)
                    }
                }
                val noteWord = if (payload.notes.size == 1) "note" else "notes"
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Exported ${payload.notes.size} $noteWord."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = e.message ?: "Failed to export backup."
                    )
                }
            }
        }
    }

    fun inspectBackupFile(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    val inputStream = contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Unable to open selected file.")
                    inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        reader.readText()
                    }
                }

                val parsed = BackupSerializer.parseAndValidate(rawJson)
                val payload = parsed.getOrElse { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = error.message ?: "Invalid backup file."
                        )
                    }
                    return@launch
                }

                val preview = noteRepository.previewRestore(payload)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        pendingRestore = preview
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = e.message ?: "Failed to read backup file."
                    )
                }
            }
        }
    }

    fun confirmRestore(mode: RestoreMode) {
        val preview = _uiState.value.pendingRestore ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isBusy = true, pendingRestore = null, statusMessage = null, errorMessage = null)
            }
            try {
                val result = noteRepository.restoreBackup(preview.payload, mode)
                val importedWord = if (result.importedCount == 1) "note" else "notes"
                val message = if (result.skippedDuplicateCount > 0) {
                    "Restored ${result.importedCount} $importedWord (${result.skippedDuplicateCount} duplicates skipped)."
                } else {
                    "Restored ${result.importedCount} $importedWord."
                }
                _uiState.update {
                    it.copy(isBusy = false, statusMessage = message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = e.message ?: "Restore failed. Existing notes were not modified."
                    )
                }
            }
        }
    }

    fun dismissRestorePreview() {
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    class Factory(private val noteRepository: NoteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BackupViewModel(noteRepository) as T
        }
    }
}

