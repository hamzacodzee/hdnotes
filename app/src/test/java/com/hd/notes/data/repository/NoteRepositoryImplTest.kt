package com.hd.notes.data.repository

import com.hd.notes.data.local.dao.NoteDao
import com.hd.notes.data.local.dao.NoteVersionDao
import com.hd.notes.data.local.entity.NoteEntity
import com.hd.notes.data.local.entity.NoteVersionEntity
import com.hd.notes.data.security.AesGcmNoteCrypto
import com.hd.notes.data.security.KeyProvider
import com.hd.notes.domain.model.ChecklistItem
import com.hd.notes.domain.model.Note
import com.hd.notes.domain.model.RestoreMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class NoteRepositoryImplTest {

    @Test
    fun createAndEditNote_preservesCreatedAtAndUpdatesUpdatedAt() = runTest {
        var currentTime = 1_000L
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val repository = NoteRepositoryImpl(dao, versionDao, clock = { currentTime })

        val id = repository.saveNote(
            Note(title = "First", content = "Hello")
        )
        val created = repository.getNoteById(id)!!
        assertEquals(1_000L, created.createdAt)
        assertEquals(1_000L, created.updatedAt)
        assertTrue(repository.observeVersionsForNote(id).first().isEmpty())

        // Saving identical content should not alter updatedAt or create a version.
        currentTime = 2_000L
        repository.saveNote(created)
        val unchanged = repository.getNoteById(id)!!
        assertEquals(1_000L, unchanged.createdAt)
        assertEquals(1_000L, unchanged.updatedAt)
        assertTrue(repository.observeVersionsForNote(id).first().isEmpty())

        // Editing content should bump updatedAt while keeping createdAt fixed and archiving v1.
        currentTime = 5_000L
        repository.saveNote(created.copy(content = "Updated content"))
        val updated = repository.getNoteById(id)!!
        assertEquals(1_000L, updated.createdAt)
        assertEquals(5_000L, updated.updatedAt)
        assertEquals("Updated content", updated.content)

        val versions = repository.observeVersionsForNote(id).first()
        assertEquals(1, versions.size)
        assertEquals("Hello", versions.first().content)
        assertEquals(1_000L, versions.first().noteUpdatedAt)
    }

    @Test
    fun versionHistory_keepsAtMostThreeVersionsAndDropsOldest() = runTest {
        var currentTime = 1_000L
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val repository = NoteRepositoryImpl(dao, versionDao, clock = { currentTime })

        val id = repository.saveNote(Note(title = "T", content = "v1"))

        currentTime = 2_000L
        repository.saveNote(repository.getNoteById(id)!!.copy(content = "v2"))

        currentTime = 3_000L
        repository.saveNote(repository.getNoteById(id)!!.copy(content = "v3"))

        currentTime = 4_000L
        repository.saveNote(repository.getNoteById(id)!!.copy(content = "v4"))

        // 4th edit creates a 4th previous version ("v4" current, previous: v3, v2, v1).
        // 5th edit creates a 4th previous version -> v1 should be pruned!
        currentTime = 5_000L
        repository.saveNote(repository.getNoteById(id)!!.copy(content = "v5"))

        val versions = repository.observeVersionsForNote(id).first()
        assertEquals(3, versions.size)
        assertEquals(listOf("v4", "v3", "v2"), versions.map { it.content })
    }

    @Test
    fun restoreVersion_restoresContentAndChecklist_preservesCreatedAt_andArchivesCurrent() = runTest {
        var currentTime = 1_000L
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val repository = NoteRepositoryImpl(dao, versionDao, clock = { currentTime })

        val v1Items = listOf(ChecklistItem(id = "1", text = "Milk", isChecked = false))
        val id = repository.saveNote(
            Note(title = "List", isChecklist = true, checklistItems = v1Items)
        )

        currentTime = 2_000L
        val v2Items = listOf(ChecklistItem(id = "1", text = "Milk", isChecked = true))
        repository.saveNote(
            repository.getNoteById(id)!!.copy(title = "List v2", checklistItems = v2Items)
        )

        val versionsBeforeRestore = repository.observeVersionsForNote(id).first()
        assertEquals(1, versionsBeforeRestore.size)
        val v1Snapshot = versionsBeforeRestore.first()

        currentTime = 9_000L
        val restored = repository.restoreVersion(id, v1Snapshot.id)
        assertTrue(restored)

        val currentNote = repository.getNoteById(id)!!
        assertEquals("List", currentNote.title)
        assertEquals(v1Items, currentNote.checklistItems)
        assertEquals(1_000L, currentNote.createdAt)
        assertEquals(9_000L, currentNote.updatedAt)

        val versionsAfterRestore = repository.observeVersionsForNote(id).first()
        assertEquals(2, versionsAfterRestore.size)
        assertEquals("List v2", versionsAfterRestore.first().title)
    }

    @Test
    fun checklistNote_persistsItemsAndDeletesCleanly() = runTest {
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val repository = NoteRepositoryImpl(dao, versionDao, clock = { 10_000L })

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

    @Test
    fun exportAndRestoreBackup_preservesTimestampsChecklistsVersionsAndHandlesDuplicates() = runTest {
        var currentTime = 1_000L
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val repository = NoteRepositoryImpl(dao, versionDao, clock = { currentTime })

        val id = repository.saveNote(
            Note(
                title = "Checklist",
                isChecklist = true,
                checklistItems = listOf(ChecklistItem(id = "1", text = "Step A", isChecked = false))
            )
        )
        currentTime = 2_000L
        repository.saveNote(
            repository.getNoteById(id)!!.copy(
                checklistItems = listOf(ChecklistItem(id = "1", text = "Step A", isChecked = true))
            )
        )

        currentTime = 3_000L
        val backup = repository.exportBackup()
        assertEquals(1, backup.notes.size)
        assertEquals(1, backup.notes.first().versions.size)

        // Preview against same DB detects 1 duplicate.
        val preview = repository.previewRestore(backup)
        assertEquals(1, preview.duplicateCount)

        // Skip duplicates should not add a duplicate copy.
        val skipResult = repository.restoreBackup(backup, RestoreMode.SKIP_DUPLICATES)
        assertEquals(0, skipResult.importedCount)
        assertEquals(1, skipResult.skippedDuplicateCount)

        // Replace all into a fresh DB (or existing DB) restores note, timestamps, and version history.
        val replaceResult = repository.restoreBackup(backup, RestoreMode.REPLACE_ALL)
        assertEquals(1, replaceResult.importedCount)

        val restoredNotes = repository.observeAllNotes().first()
        assertEquals(1, restoredNotes.size)
        val restored = restoredNotes.first()
        assertEquals(1_000L, restored.createdAt)
        assertEquals(2_000L, restored.updatedAt)
        assertTrue(restored.checklistItems.first().isChecked)

        val restoredVersions = repository.observeVersionsForNote(restored.id).first()
        assertEquals(1, restoredVersions.size)
        assertEquals(false, restoredVersions.first().checklistItems.first().isChecked)
    }

    @Test
    fun encryptedRepository_storesCiphertextAndMigratesLegacyPlaintext() = runTest {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val crypto = AesGcmNoteCrypto(object : KeyProvider {
            override fun getOrCreateKey(): SecretKey = key
        })
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val repository = NoteRepositoryImpl(dao, versionDao, crypto = crypto, clock = { 5_000L })

        // Simulate legacy unencrypted rows already present in Room.
        val legacyNoteId = dao.insertNote(
            NoteEntity(
                title = "Legacy Title",
                content = "Legacy Secret",
                isChecklist = false,
                checklistJson = "[]",
                createdAt = 1_000L,
                updatedAt = 2_000L
            )
        )
        versionDao.insertVersion(
            NoteVersionEntity(
                noteId = legacyNoteId,
                title = "Older Title",
                content = "Older Secret",
                isChecklist = false,
                checklistJson = "[]",
                noteCreatedAt = 1_000L,
                noteUpdatedAt = 1_500L,
                savedAt = 2_000L
            )
        )

        repository.migratePlaintextDataIfNeeded()

        val rawNote = dao.getNoteById(legacyNoteId)!!
        assertTrue(crypto.isEncrypted(rawNote.title))
        assertTrue(crypto.isEncrypted(rawNote.content))
        assertFalse(rawNote.content.contains("Legacy Secret"))

        val rawVersion = versionDao.getAllVersionsSnapshot().first()
        assertTrue(crypto.isEncrypted(rawVersion.title))
        assertTrue(crypto.isEncrypted(rawVersion.content))

        // Decrypted domain views still match original content and timestamps.
        val domainNote = repository.getNoteById(legacyNoteId)!!
        assertEquals("Legacy Title", domainNote.title)
        assertEquals("Legacy Secret", domainNote.content)
        assertEquals(1_000L, domainNote.createdAt)
        assertEquals(2_000L, domainNote.updatedAt)

        val domainVersion = repository.observeVersionsForNote(legacyNoteId).first().first()
        assertEquals("Older Secret", domainVersion.content)
    }

    @Test
    fun repositoryCallbacks_notifyWidgetRefreshOnSaveDeleteRestoreAndBackup() = runTest {
        val dao = FakeNoteDao()
        val versionDao = FakeNoteVersionDao()
        val events = mutableListOf<Long?>()
        val repository = NoteRepositoryImpl(
            noteDao = dao,
            noteVersionDao = versionDao,
            onNotesChanged = { events.add(it) },
            clock = { 1_000L }
        )

        val id = repository.saveNote(Note(title = "Widget Note", content = "v1"))
        repository.saveNote(repository.getNoteById(id)!!.copy(content = "v2"))
        val versionId = repository.observeVersionsForNote(id).first().first().id
        repository.restoreVersion(id, versionId)
        val backup = repository.exportBackup()
        repository.restoreBackup(backup, RestoreMode.REPLACE_ALL)
        repository.deleteNote(id)

        assertEquals(listOf<Long?>(id, id, id, null, id), events)
    }

    private class FakeNoteDao : NoteDao {
        private val notesFlow = MutableStateFlow<List<NoteEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAllNotes(): Flow<List<NoteEntity>> {
            return notesFlow.map { list -> list.sortedByDescending { it.updatedAt } }
        }

        override suspend fun getAllNotesSnapshot(): List<NoteEntity> {
            return notesFlow.value.sortedByDescending { it.updatedAt }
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

        override suspend fun deleteAllNotes() {
            notesFlow.value = emptyList()
        }
    }

    private class FakeNoteVersionDao : NoteVersionDao {
        private val versionsFlow = MutableStateFlow<List<NoteVersionEntity>>(emptyList())
        private var nextId = 1L

        override fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersionEntity>> {
            return versionsFlow.map { list ->
                list.filter { it.noteId == noteId }
                    .sortedWith(compareByDescending<NoteVersionEntity> { it.savedAt }.thenByDescending { it.id })
                    .take(3)
            }
        }

        override suspend fun getVersionsForNote(noteId: Long): List<NoteVersionEntity> {
            return versionsFlow.value
                .filter { it.noteId == noteId }
                .sortedWith(compareByDescending<NoteVersionEntity> { it.savedAt }.thenByDescending { it.id })
        }

        override suspend fun getAllVersionsSnapshot(): List<NoteVersionEntity> {
            return versionsFlow.value
        }

        override suspend fun updateVersion(version: NoteVersionEntity) {
            versionsFlow.value = versionsFlow.value.map { if (it.id == version.id) version else it }
        }

        override suspend fun getVersionById(versionId: Long): NoteVersionEntity? {
            return versionsFlow.value.find { it.id == versionId }
        }

        override suspend fun insertVersion(version: NoteVersionEntity): Long {
            val assignedId = nextId++
            versionsFlow.value = versionsFlow.value + version.copy(id = assignedId)
            return assignedId
        }

        override suspend fun insertVersions(versions: List<NoteVersionEntity>) {
            versions.forEach { insertVersion(it) }
        }

        override suspend fun pruneOldVersions(noteId: Long, maxCount: Int) {
            val keepIds = getVersionsForNote(noteId).take(maxCount).map { it.id }.toSet()
            versionsFlow.value = versionsFlow.value.filterNot {
                it.noteId == noteId && it.id !in keepIds
            }
        }
    }
}
