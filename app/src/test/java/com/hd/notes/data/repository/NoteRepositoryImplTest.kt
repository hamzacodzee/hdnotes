package com.hd.notes.data.repository

import com.hd.notes.data.local.dao.NoteDao
import com.hd.notes.data.local.entity.NoteEntity
import com.hd.notes.domain.model.ChecklistItem
import com.hd.notes.domain.model.Note
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteRepositoryImplTest {

    @Test
    fun createAndEditNote_preservesCreatedAtAndUpdatesUpdatedAt() = runTest {
        var currentTime = 1_000L
        val dao = FakeNoteDao()
        val repository = NoteRepositoryImpl(dao) { currentTime }

        val id = repository.saveNote(
            Note(title = "First", content = "Hello")
        )
        val created = repository.getNoteById(id)!!
        assertEquals(1_000L, created.createdAt)
        assertEquals(1_000L, created.updatedAt)

        // Saving identical content should not alter updatedAt.
        currentTime = 2_000L
        repository.saveNote(created)
        val unchanged = repository.getNoteById(id)!!
        assertEquals(1_000L, unchanged.createdAt)
        assertEquals(1_000L, unchanged.updatedAt)

        // Editing content should bump updatedAt while keeping createdAt fixed.
        currentTime = 5_000L
        repository.saveNote(created.copy(content = "Updated content"))
        val updated = repository.getNoteById(id)!!
        assertEquals(1_000L, updated.createdAt)
        assertEquals(5_000L, updated.updatedAt)
        assertEquals("Updated content", updated.content)
    }

    @Test
    fun checklistNote_persistsItemsAndDeletesCleanly() = runTest {
        val dao = FakeNoteDao()
        val repository = NoteRepositoryImpl(dao) { 10_000L }

        val items = listOf(
            ChecklistItem(id = "a", text = "Task 1", isChecked = true),
            ChecklistItem(id = "b", text = "Task 2", isChecked = false)
        )
        val id = repository.saveNote(
            Note(title = "Todo", isChecklist = true, checklistItems = items)
        )

        val all = repository.observeAllNotes().first()
        assertEquals(1, all.size)
        assertEquals(items, all.first().checklistItems)

        repository.deleteNote(id)
        assertNull(repository.getNoteById(id))
        assertEquals(0, repository.observeAllNotes().first().size)
    }

    private class FakeNoteDao : NoteDao {
        private val notesFlow = MutableStateFlow<List<NoteEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAllNotes(): Flow<List<NoteEntity>> {
            return notesFlow.map { list -> list.sortedByDescending { it.updatedAt } }
        }

        override suspend fun getNoteById(id: Long): NoteEntity? {
            return notesFlow.value.find { it.id == id }
        }

        override suspend fun insertNote(note: NoteEntity): Long {
            val assignedId = if (note.id == 0L) nextId++ else note.id
            val entity = note.copy(id = assignedId)
            notesFlow.value = notesFlow.value.filterNot { it.id == assignedId } + entity
            return assignedId
        }

        override suspend fun updateNote(note: NoteEntity) {
            notesFlow.value = notesFlow.value.map { if (it.id == note.id) note else it }
        }

        override suspend fun deleteNoteById(id: Long) {
            notesFlow.value = notesFlow.value.filterNot { it.id == id }
        }
    }
}

