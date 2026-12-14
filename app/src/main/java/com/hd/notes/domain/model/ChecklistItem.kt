package com.hd.notes.domain.model

import java.util.UUID

/**
 * Represents a single checkable item inside a checklist note.
 */
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isChecked: Boolean = false
)

