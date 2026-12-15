package com.hd.notes.domain.repository

import com.hd.notes.domain.model.BackupPayload
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.NoteVersion
import com.hd.notes.domain.model.RestoreMode
import com.hd.notes.domain.model.RestorePreview
import com.hd.notes.domain.model.RestoreResult
import kotlinx.coroutines.flow.Flow

/**
 * Contract for local note, version history, and backup persistence operations.
 */
interface NoteRepository {
    fun observeAllNotes(): Flow<List<Note>>
    suspend fun getNoteById(id: Long): Note?
    suspend fun saveNote(note: Note): Long
    suspend fun deleteNote(id: Long)

    fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersion>>
    suspend fun getVersionById(versionId: Long): NoteVersion?
    suspend fun restoreVersion(noteId: Long, versionId: Long): Boolean

    suspend fun exportBackup(): BackupPayload
    suspend fun previewRestore(payload: BackupPayload): RestorePreview
    suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreResult
}
