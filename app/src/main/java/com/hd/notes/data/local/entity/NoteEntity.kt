package com.hd.notes.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room database entity storing a note and its serialized checklist data.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val content: String,
    val isChecklist: Boolean,
    val checklistJson: String,
    val colorKey: String = "default",
    val createdAt: Long,
    val updatedAt: Long
)

