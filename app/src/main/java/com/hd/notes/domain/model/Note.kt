package com.hd.notes.domain.model

/**
 * Domain model representing a user note, supporting both plain text and interactive checklists.
 */
data class Note(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val isChecklist: Boolean = false,
    val checklistItems: List<ChecklistItem> = emptyList(),
    val colorKey: String = NoteColor.DEFAULT.key,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    /**
     * Returns true if the note contains any non-blank title, text content, or checklist item.
     */
    fun hasContent(): Boolean {
        return title.isNotBlank() ||
            content.isNotBlank() ||
            checklistItems.any { it.text.isNotBlank() }
    }

    /**
     * Returns true if the editable fields differ from [other], ignoring timestamps.
     */
    fun hasSameContentAs(other: Note): Boolean {
        return title == other.title &&
            content == other.content &&
            isChecklist == other.isChecklist &&
            checklistItems == other.checklistItems &&
            colorKey == other.colorKey
    }
}

