package com.hd.notes.ui.editor

import com.hd.notes.domain.model.BackupPayload
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.NoteVersion
import com.hd.notes.domain.model.RestoreMode
import com.hd.notes.domain.model.RestorePreview
import com.hd.notes.domain.model.RestoreResult
import com.hd.notes.domain.repository.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteEditorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun newNote_autoSavesAfterDebounce_andIgnoresEmptyNotes() = runTest {
        val repo = InMemoryNoteRepository()
        val viewModel = NoteEditorViewModel(0L, repo, testDispatcher)
        advanceUntilIdle()

        // Empty note should not be saved.
        viewModel.onTitleChange("   ")
        advanceTimeBy(1_300L)
        advanceUntilIdle()
        assertEquals(0, repo.count())

        // Non-empty note should be auto-saved.
        viewModel.onTitleChange("Shopping")
        viewModel.onContentChange("Apples")
        advanceTimeBy(1_300L)
        advanceUntilIdle()

        assertEquals(1, repo.count())
        assertTrue(viewModel.uiState.value.id > 0L)
        assertTrue(viewModel.uiState.value.createdAt > 0L)
    }

    @Test
    fun checklistOperations_addToggleEditRemove() = runTest {
        val repo = InMemoryNoteRepository()
        val viewModel = NoteEditorViewModel(0L, repo, testDispatcher)
        advanceUntilIdle()

        viewModel.onToggleChecklistMode()
        assertTrue(viewModel.uiState.value.isChecklist)
        assertEquals(1, viewModel.uiState.value.checklistItems.size)

        val firstId = viewModel.uiState.value.checklistItems.first().id
        viewModel.onChecklistItemTextChange(firstId, "Milk")
        viewModel.onChecklistItemToggle(firstId)
        assertTrue(viewModel.uiState.value.checklistItems.first().isChecked)

        viewModel.onAddChecklistItem()
        assertEquals(2, viewModel.uiState.value.checklistItems.size)

        viewModel.onRemoveChecklistItem(firstId)
        assertEquals(1, viewModel.uiState.value.checklistItems.size)
        assertFalse(viewModel.uiState.value.checklistItems.first().isChecked)
    }

    @Test
    fun checklist_insertAfterAndReorderItems() = runTest {
        val repo = InMemoryNoteRepository()
        val viewModel = NoteEditorViewModel(0L, repo, testDispatcher)
        advanceUntilIdle()

        viewModel.onToggleChecklistMode()
        val id1 = viewModel.uiState.value.checklistItems.first().id
        viewModel.onChecklistItemTextChange(id1, "First")
        val id3 = viewModel.onAddChecklistItem()
        viewModel.onChecklistItemTextChange(id3, "Third")
        val id2 = viewModel.onAddChecklistItemAfter(id1)
        viewModel.onChecklistItemTextChange(id2, "Second")

        assertEquals(listOf("First", "Second", "Third"), viewModel.uiState.value.checklistItems.map { it.text })

        viewModel.onMoveChecklistItem(id3, id1)
        assertEquals(listOf("Third", "First", "Second"), viewModel.uiState.value.checklistItems.map { it.text })
    }

    @Test
    fun multipleConcurrentFlushSaves_doNotCreateDuplicateNotes() = runTest {
        val repo = InMemoryNoteRepository()
        val viewModel = NoteEditorViewModel(0L, repo, testDispatcher)
        advanceUntilIdle()

        viewModel.onTitleChange("Unique Note")
        viewModel.onContentChange("Body")

        // Simulate Back + onDispose + onCleared firing back-to-back.
        viewModel.flushSave()
        viewModel.flushSave()
        viewModel.flushSave()
        advanceUntilIdle()

        assertEquals(1, repo.count())
    }

    private class InMemoryNoteRepository : NoteRepository {
        private val notes = MutableStateFlow<List<Note>>(emptyList())
        private var nextId = 1L

        fun count(): Int = notes.value.size

        override fun observeAllNotes(): Flow<List<Note>> = notes

        override suspend fun getNoteById(id: Long): Note? = notes.value.find { it.id == id }

        override suspend fun saveNote(note: Note): Long {
            val id = if (note.id == 0L) nextId++ else note.id
            val existing = getNoteById(id)
            val saved = note.copy(
                id = id,
                createdAt = existing?.createdAt ?: 1_000L,
                updatedAt = 2_000L
            )
            notes.value = notes.value.filterNot { it.id == id } + saved
            return id
        }

        override suspend fun deleteNote(id: Long) {
            notes.value = notes.value.filterNot { it.id == id }
        }

        override fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersion>> =
            MutableStateFlow(emptyList())

        override suspend fun getVersionById(versionId: Long): NoteVersion? = null

        override suspend fun restoreVersion(noteId: Long, versionId: Long): Boolean = false

        override suspend fun exportBackup(): BackupPayload = BackupPayload(1, 0L, emptyList())

        override suspend fun previewRestore(payload: BackupPayload): RestorePreview =
            RestorePreview(payload, 0, 0, 0, 0)

        override suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreResult =
            RestoreResult(0, 0)
    }
}

