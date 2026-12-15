package com.hd.notes.domain.model

/**
 * Snapshot of a previous version of a [Note].
 */
data class NoteVersion(
    val id: Long = 0L,
    val noteId: Long,
    val title: String,
    val content: String,
    val isChecklist: Boolean,
    val checklistItems: List<ChecklistItem>,
    val colorKey: String = NoteColor.DEFAULT.key,
    val noteCreatedAt: Long,
    val noteUpdatedAt: Long,
    val savedAt: Long
)

