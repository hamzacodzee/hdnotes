package com.hd.notes.data.repository

import com.hd.notes.data.local.ChecklistSerializer
import com.hd.notes.data.local.dao.NoteDao
import com.hd.notes.data.local.entity.NoteEntity
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [NoteRepository] that enforces creation/modification timestamp rules.
 */
class NoteRepositoryImpl(
    private val noteDao: NoteDao,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : NoteRepository {

    override fun observeAllNotes(): Flow<List<Note>> {
        return noteDao.observeAllNotes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getNoteById(id: Long): Note? {
        return noteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: Note): Long {
        val now = clock()
        if (note.id == 0L) {
            val createdTime = if (note.createdAt > 0L) note.createdAt else now
            val entity = note.copy(
                createdAt = createdTime,
                updatedAt = now
            ).toEntity()
            return noteDao.insertNote(entity)
        }

        val existing = noteDao.getNoteById(note.id)
        if (existing == null) {
            val createdTime = if (note.createdAt > 0L) note.createdAt else now
            val entity = note.copy(
                createdAt = createdTime,
                updatedAt = now
            ).toEntity()
            return noteDao.insertNote(entity)
        }

        val existingDomain = existing.toDomain()
        if (note.hasSameContentAs(existingDomain)) {
            return existing.id
        }

        // Preserve original creation timestamp while updating modification timestamp.
        val updatedEntity = note.copy(
            id = existing.id,
            createdAt = existing.createdAt,
            updatedAt = now
        ).toEntity()
        noteDao.updateNote(updatedEntity)
        return existing.id
    }

    override suspend fun deleteNote(id: Long) {
        noteDao.deleteNoteById(id)
    }

    private fun NoteEntity.toDomain(): Note {
        return Note(
            id = id,
            title = title,
            content = content,
            isChecklist = isChecklist,
            checklistItems = ChecklistSerializer.fromJson(checklistJson),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun Note.toEntity(): NoteEntity {
        return NoteEntity(
            id = id,
            title = title,
            content = content,
            isChecklist = isChecklist,
            checklistJson = ChecklistSerializer.toJson(checklistItems),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}

