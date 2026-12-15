package com.hd.notes.data.backup

import com.hd.notes.domain.model.BackupNote
import com.hd.notes.domain.model.BackupNoteVersion
import com.hd.notes.domain.model.BackupPayload
import com.hd.notes.domain.model.ChecklistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun roundTrip_preservesNotesChecklistsTimestampsAndVersions() {
        val payload = BackupPayload(
            schemaVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
            exportedAt = 99_000L,
            notes = listOf(
                BackupNote(
                    title = "Plain Note",
                    content = "Body text",
                    isChecklist = false,
                    checklistItems = emptyList(),
                    createdAt = 1_000L,
                    updatedAt = 2_000L,
                    versions = listOf(
                        BackupNoteVersion(
                            title = "Plain Note",
                            content = "Old body",
                            isChecklist = false,
                            checklistItems = emptyList(),
                            noteCreatedAt = 1_000L,
                            noteUpdatedAt = 1_500L,
                            savedAt = 2_000L
                        )
                    )
                ),
                BackupNote(
                    title = "Groceries",
                    content = "",
                    isChecklist = true,
                    checklistItems = listOf(
                        ChecklistItem(id = "c1", text = "Milk", isChecked = true),
                        ChecklistItem(id = "c2", text = "Bread", isChecked = false)
                    ),
                    createdAt = 3_000L,
                    updatedAt = 4_000L,
                    versions = emptyList()
                )
            )
        )

        val json = BackupSerializer.toJson(payload)
        val parsed = BackupSerializer.parseAndValidate(json)

        assertTrue(parsed.isSuccess)
        assertEquals(payload, parsed.getOrThrow())
    }

    @Test
    fun parseAndValidate_rejectsInvalidOrCorruptedPayloads() {
        assertTrue(BackupSerializer.parseAndValidate("").isFailure)
        assertTrue(BackupSerializer.parseAndValidate("{not json}").isFailure)
        assertTrue(
            BackupSerializer.parseAndValidate("""{"format":"other","schemaVersion":1,"notes":[]}""")
                .isFailure
        )
        assertTrue(
            BackupSerializer.parseAndValidate("""{"format":"hdnotes_backup","schemaVersion":99,"notes":[]}""")
                .isFailure
        )
        assertTrue(
            BackupSerializer.parseAndValidate(
                """{"format":"hdnotes_backup","schemaVersion":1,"notes":[{"title":"Missing timestamps"}]}"""
            ).isFailure
        )
    }
}

