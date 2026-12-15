package com.hd.notes.data.repository

import com.hd.notes.data.backup.BackupSerializer
import com.hd.notes.data.local.ChecklistSerializer
import com.hd.notes.data.local.dao.NoteDao
import com.hd.notes.data.local.dao.NoteVersionDao
import com.hd.notes.data.local.entity.NoteEntity
import com.hd.notes.data.local.entity.NoteVersionEntity
import com.hd.notes.data.security.NoteCrypto
import com.hd.notes.domain.model.BackupNote
import com.hd.notes.domain.model.BackupNoteVersion
import com.hd.notes.domain.model.BackupPayload
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.NoteColor
import com.hd.notes.domain.model.NoteVersion
import com.hd.notes.domain.model.RestoreMode
import com.hd.notes.domain.model.RestorePreview
import com.hd.notes.domain.model.RestoreResult
import com.hd.notes.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [NoteRepository] that enforces creation/modification
 * timestamp rules, preserves up to 3 previous versions per note, and encrypts
 * sensitive note and version fields at rest.
 */
class NoteRepositoryImpl(
    private val noteDao: NoteDao,
    private val noteVersionDao: NoteVersionDao,
    private val crypto: NoteCrypto = NoOpNoteCrypto,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    private val onNotesChanged: suspend (noteId: Long?) -> Unit = {},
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
            val newId = noteDao.insertNote(entity)
            onNotesChanged(newId)
            return newId
        }

        val existing = noteDao.getNoteById(note.id)
        if (existing == null) {
            val createdTime = if (note.createdAt > 0L) note.createdAt else now
            val entity = note.copy(
                createdAt = createdTime,
                updatedAt = now
            ).toEntity()
            val newId = noteDao.insertNote(entity)
            onNotesChanged(newId)
            return newId
        }

        val existingDomain = existing.toDomain()
        if (note.hasSameContentAs(existingDomain)) {
            return existing.id
        }

        // Preserve original creation timestamp while archiving the previous version atomically.
        val updatedEntity = note.copy(
            id = existing.id,
            createdAt = existing.createdAt,
            updatedAt = now
        ).toEntity()

        runInTransaction {
            noteVersionDao.insertVersion(existingDomain.toVersionEntity(savedAt = now))
            noteVersionDao.pruneOldVersions(existing.id, MAX_VERSIONS_PER_NOTE)
            noteDao.updateNote(updatedEntity)
        }
        onNotesChanged(existing.id)
        return existing.id
    }

    override suspend fun deleteNote(id: Long) {
        noteDao.deleteNoteById(id)
        onNotesChanged(id)
    }

    override fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersion>> {
        return noteVersionDao.observeVersionsForNote(noteId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getVersionById(versionId: Long): NoteVersion? {
        return noteVersionDao.getVersionById(versionId)?.toDomain()
    }

    override suspend fun restoreVersion(noteId: Long, versionId: Long): Boolean {
        val existing = noteDao.getNoteById(noteId) ?: return false
        val version = noteVersionDao.getVersionById(versionId) ?: return false
        if (version.noteId != noteId) return false

        val existingDomain = existing.toDomain()
        val versionDomain = version.toDomain()
        val now = clock()

        val restoredEntity = existingDomain.copy(
            title = versionDomain.title,
            content = versionDomain.content,
            isChecklist = versionDomain.isChecklist,
            checklistItems = versionDomain.checklistItems,
            colorKey = versionDomain.colorKey,
            createdAt = existingDomain.createdAt,
            updatedAt = now
        ).toEntity()

        val contentDiffers = existingDomain.title != versionDomain.title ||
            existingDomain.content != versionDomain.content ||
            existingDomain.isChecklist != versionDomain.isChecklist ||
            existingDomain.checklistItems != versionDomain.checklistItems ||
            existingDomain.colorKey != versionDomain.colorKey

        runInTransaction {
            if (contentDiffers) {
                noteVersionDao.insertVersion(existingDomain.toVersionEntity(savedAt = now))
                noteVersionDao.pruneOldVersions(noteId, MAX_VERSIONS_PER_NOTE)
            }
            noteDao.updateNote(restoredEntity)
        }
        onNotesChanged(noteId)
        return true
    }

    override suspend fun exportBackup(): BackupPayload {
        val entities = noteDao.getAllNotesSnapshot()
        val backupNotes = entities.map { entity ->
            val domainNote = entity.toDomain()
            val versions = noteVersionDao.getVersionsForNote(entity.id)
                .take(MAX_VERSIONS_PER_NOTE)
                .map { versionEntity ->
                    val domainVersion = versionEntity.toDomain()
                    BackupNoteVersion(
                        title = domainVersion.title,
                        content = domainVersion.content,
                        isChecklist = domainVersion.isChecklist,
                        checklistItems = domainVersion.checklistItems,
                        colorKey = domainVersion.colorKey,
                        noteCreatedAt = domainVersion.noteCreatedAt,
                        noteUpdatedAt = domainVersion.noteUpdatedAt,
                        savedAt = domainVersion.savedAt
                    )
                }
            BackupNote(
                title = domainNote.title,
                content = domainNote.content,
                isChecklist = domainNote.isChecklist,
                checklistItems = domainNote.checklistItems,
                colorKey = domainNote.colorKey,
                createdAt = domainNote.createdAt,
                updatedAt = domainNote.updatedAt,
                versions = versions
            )
        }
        return BackupPayload(
            schemaVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
            exportedAt = clock(),
            notes = backupNotes
        )
    }

    override suspend fun previewRestore(payload: BackupPayload): RestorePreview {
        val existingNotes = noteDao.getAllNotesSnapshot().map { it.toDomain() }
        val duplicateCount = payload.notes.count { backupNote ->
            existingNotes.any { existing -> isDuplicate(existing, backupNote) }
        }
        return RestorePreview(
            payload = payload,
            totalNotesInBackup = payload.notes.size,
            totalVersionsInBackup = payload.notes.sumOf { it.versions.size },
            duplicateCount = duplicateCount,
            existingNoteCount = existingNotes.size
        )
    }

    override suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreResult {
        var importedCount = 0
        var skippedCount = 0

        runInTransaction {
            val existingNotes = if (mode == RestoreMode.REPLACE_ALL) {
                noteDao.deleteAllNotes()
                emptyList()
            } else {
                noteDao.getAllNotesSnapshot().map { it.toDomain() }
            }

            val now = clock()
            for (backupNote in payload.notes) {
                if (mode == RestoreMode.SKIP_DUPLICATES &&
                    existingNotes.any { existing -> isDuplicate(existing, backupNote) }
                ) {
                    skippedCount++
                    continue
                }

                val createdAt = if (backupNote.createdAt > 0L) backupNote.createdAt else now
                val updatedAt = if (backupNote.updatedAt > 0L) backupNote.updatedAt else createdAt
                val newNoteId = noteDao.insertNote(
                    NoteEntity(
                        id = 0L,
                        title = crypto.encrypt(backupNote.title),
                        content = crypto.encrypt(backupNote.content),
                        isChecklist = backupNote.isChecklist,
                        checklistJson = crypto.encrypt(ChecklistSerializer.toJson(backupNote.checklistItems)),
                        colorKey = NoteColor.fromKey(backupNote.colorKey).key,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                )

                val versionEntities = backupNote.versions
                    .take(MAX_VERSIONS_PER_NOTE)
                    .map { version ->
                        NoteVersionEntity(
                            id = 0L,
                            noteId = newNoteId,
                            title = crypto.encrypt(version.title),
                            content = crypto.encrypt(version.content),
                            isChecklist = version.isChecklist,
                            checklistJson = crypto.encrypt(ChecklistSerializer.toJson(version.checklistItems)),
                            colorKey = NoteColor.fromKey(version.colorKey).key,
                            noteCreatedAt = version.noteCreatedAt,
                            noteUpdatedAt = version.noteUpdatedAt,
                            savedAt = version.savedAt
                        )
                    }
                if (versionEntities.isNotEmpty()) {
                    noteVersionDao.insertVersions(versionEntities)
                }
                importedCount++
            }
        }

        onNotesChanged(null)
        return RestoreResult(
            importedCount = importedCount,
            skippedDuplicateCount = skippedCount
        )
    }

    /**
     * Encrypts any legacy unencrypted rows in Room so all notes and version history
     * remain encrypted at rest after upgrading from earlier versions.
     */
    suspend fun migratePlaintextDataIfNeeded() {
        runInTransaction {
            val notes = noteDao.getAllNotesSnapshot()
            for (entity in notes) {
                if (!crypto.isEncrypted(entity.title) ||
                    !crypto.isEncrypted(entity.content) ||
                    !crypto.isEncrypted(entity.checklistJson)
                ) {
                    noteDao.updateNote(
                        entity.copy(
                            title = ensureEncrypted(entity.title),
                            content = ensureEncrypted(entity.content),
                            checklistJson = ensureEncrypted(entity.checklistJson)
                        )
                    )
                }
            }

            val versions = noteVersionDao.getAllVersionsSnapshot()
            for (version in versions) {
                if (!crypto.isEncrypted(version.title) ||
                    !crypto.isEncrypted(version.content) ||
                    !crypto.isEncrypted(version.checklistJson)
                ) {
                    noteVersionDao.updateVersion(
                        version.copy(
                            title = ensureEncrypted(version.title),
                            content = ensureEncrypted(version.content),
                            checklistJson = ensureEncrypted(version.checklistJson)
                        )
                    )
                }
            }
        }
    }

    private fun ensureEncrypted(value: String): String {
        return if (crypto.isEncrypted(value)) value else crypto.encrypt(value)
    }

    private fun isDuplicate(existing: Note, backup: BackupNote): Boolean {
        if (backup.createdAt > 0L && existing.createdAt == backup.createdAt && existing.title == backup.title) {
            return true
        }
        return existing.title == backup.title &&
            existing.content == backup.content &&
            existing.isChecklist == backup.isChecklist &&
            existing.checklistItems == backup.checklistItems
    }

    private fun Note.toVersionEntity(savedAt: Long): NoteVersionEntity {
        return NoteVersionEntity(
            noteId = id,
            title = crypto.encrypt(title),
            content = crypto.encrypt(content),
            isChecklist = isChecklist,
            checklistJson = crypto.encrypt(ChecklistSerializer.toJson(checklistItems)),
            colorKey = NoteColor.fromKey(colorKey).key,
            noteCreatedAt = createdAt,
            noteUpdatedAt = updatedAt,
            savedAt = savedAt
        )
    }

    private fun NoteEntity.toDomain(): Note {
        return Note(
            id = id,
            title = crypto.decrypt(title),
            content = crypto.decrypt(content),
            isChecklist = isChecklist,
            checklistItems = ChecklistSerializer.fromJson(crypto.decrypt(checklistJson)),
            colorKey = NoteColor.fromKey(colorKey).key,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun Note.toEntity(): NoteEntity {
        return NoteEntity(
            id = id,
            title = crypto.encrypt(title),
            content = crypto.encrypt(content),
            isChecklist = isChecklist,
            checklistJson = crypto.encrypt(ChecklistSerializer.toJson(checklistItems)),
            colorKey = NoteColor.fromKey(colorKey).key,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun NoteVersionEntity.toDomain(): NoteVersion {
        return NoteVersion(
            id = id,
            noteId = noteId,
            title = crypto.decrypt(title),
            content = crypto.decrypt(content),
            isChecklist = isChecklist,
            checklistItems = ChecklistSerializer.fromJson(crypto.decrypt(checklistJson)),
            colorKey = NoteColor.fromKey(colorKey).key,
            noteCreatedAt = noteCreatedAt,
            noteUpdatedAt = noteUpdatedAt,
            savedAt = savedAt
        )
    }

    private object NoOpNoteCrypto : NoteCrypto {
        override fun encrypt(plaintext: String): String = plaintext
        override fun decrypt(storedValue: String): String = storedValue
        override fun isEncrypted(storedValue: String): Boolean = true
    }

    companion object {
        const val MAX_VERSIONS_PER_NOTE = 3
    }
}
