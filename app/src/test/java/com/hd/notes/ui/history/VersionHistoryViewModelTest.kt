package com.hd.notes.ui.history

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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VersionHistoryViewModelTest {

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
    fun restoreVersion_updatesRestoreCompletedState() = runTest {
        val repo = FakeVersionRepo()
        val viewModel = VersionHistoryViewModel(noteId = 1L, noteRepository = repo)
        advanceUntilIdle()

        viewModel.restoreVersion(versionId = 42L)
        advanceUntilIdle()

        assertTrue(viewModel.restoreCompleted.value)
        assertTrue(repo.restoredCalled)
    }

    private class FakeVersionRepo : NoteRepository {
        var restoredCalled = false
        private val versions = MutableStateFlow(
            listOf(
                NoteVersion(
                    id = 42L,
                    noteId = 1L,
                    title = "Old",
                    content = "Previous text",
                    isChecklist = false,
                    checklistItems = emptyList(),
                    noteCreatedAt = 100L,
                    noteUpdatedAt = 200L,
                    savedAt = 300L
                )
            )
        )

        override fun observeAllNotes(): Flow<List<Note>> = MutableStateFlow(emptyList())
        override suspend fun getNoteById(id: Long): Note? = null
        override suspend fun saveNote(note: Note): Long = 1L
        override suspend fun deleteNote(id: Long) {}
        override fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersion>> = versions
        override suspend fun getVersionById(versionId: Long): NoteVersion? = versions.value.firstOrNull()
        override suspend fun restoreVersion(noteId: Long, versionId: Long): Boolean {
            restoredCalled = (noteId == 1L && versionId == 42L)
            return restoredCalled
        }

        override suspend fun exportBackup(): BackupPayload = BackupPayload(1, 0L, emptyList())
        override suspend fun previewRestore(payload: BackupPayload): RestorePreview =
            RestorePreview(payload, 0, 0, 0, 0)
        override suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreResult =
            RestoreResult(0, 0)
    }
}

