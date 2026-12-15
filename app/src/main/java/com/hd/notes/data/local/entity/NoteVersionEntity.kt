package com.hd.notes.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing up to 3 previous versions per note.
 */
@Entity(
    tableName = "note_versions",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class NoteVersionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val title: String,
    val content: String,
    val isChecklist: Boolean,
    val checklistJson: String,
    val colorKey: String = "default",
    val noteCreatedAt: Long,
    val noteUpdatedAt: Long,
    val savedAt: Long
)

