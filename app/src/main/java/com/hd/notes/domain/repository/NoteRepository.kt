package com.hd.notes.domain.repository

import com.hd.notes.domain.model.Note
import kotlinx.coroutines.flow.Flow

/**
 * Contract for local note persistence operations.
 */
interface NoteRepository {
    fun observeAllNotes(): Flow<List<Note>>
    suspend fun getNoteById(id: Long): Note?
    suspend fun saveNote(note: Note): Long
    suspend fun deleteNote(id: Long)
}

