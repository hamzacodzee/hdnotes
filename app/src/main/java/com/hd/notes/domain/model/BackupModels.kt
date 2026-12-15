package com.hd.notes.domain.model

/**
 * Portable backup representation of a note and its up to 3 previous versions.
 */
data class BackupNoteVersion(
    val title: String,
    val content: String,
    val isChecklist: Boolean,
    val checklistItems: List<ChecklistItem>,
    val colorKey: String = NoteColor.DEFAULT.key,
    val noteCreatedAt: Long,
    val noteUpdatedAt: Long,
    val savedAt: Long
)

data class BackupNote(
    val title: String,
    val content: String,
    val isChecklist: Boolean,
    val checklistItems: List<ChecklistItem>,
    val colorKey: String = NoteColor.DEFAULT.key,
    val createdAt: Long,
    val updatedAt: Long,
    val versions: List<BackupNoteVersion>
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val notes: List<BackupNote>
)

enum class RestoreMode {
    SKIP_DUPLICATES,
    REPLACE_ALL
}

data class RestorePreview(
    val payload: BackupPayload,
    val totalNotesInBackup: Int,
    val totalVersionsInBackup: Int,
    val duplicateCount: Int,
    val existingNoteCount: Int
)

data class RestoreResult(
    val importedCount: Int,
    val skippedDuplicateCount: Int
)

