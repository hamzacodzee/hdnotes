package com.hd.notes.data.backup

import com.hd.notes.domain.model.BackupNote
import com.hd.notes.domain.model.BackupNoteVersion
import com.hd.notes.domain.model.BackupPayload
import com.hd.notes.domain.model.ChecklistItem
import com.hd.notes.domain.model.NoteColor
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BackupValidationException(message: String) : Exception(message)

/**
 * Serializes and validates versioned JSON backups for hdnotes.
 */
object BackupSerializer {

    const val FORMAT_IDENTIFIER = "hdnotes_backup"
    const val CURRENT_SCHEMA_VERSION = 1
    private const val MAX_VERSIONS_PER_NOTE = 3

    fun toJson(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("format", FORMAT_IDENTIFIER)
            put("schemaVersion", payload.schemaVersion)
            put("exportedAt", payload.exportedAt)
            put("notes", JSONArray().apply {
                payload.notes.forEach { note ->
                    put(noteToJson(note))
                }
            })
        }
        return root.toString(2)
    }

    fun parseAndValidate(rawJson: String): Result<BackupPayload> {
        if (rawJson.isBlank()) {
            return Result.failure(BackupValidationException("Backup file is empty."))
        }

        return try {
            val root = JSONObject(rawJson)
            val format = root.optString("format", "")
            if (format != FORMAT_IDENTIFIER) {
                return Result.failure(
                    BackupValidationException("Invalid backup format. Expected an hdnotes backup file.")
                )
            }

            if (!root.has("schemaVersion")) {
                return Result.failure(BackupValidationException("Backup file is missing schemaVersion."))
            }
            val schemaVersion = root.getInt("schemaVersion")
            if (schemaVersion != CURRENT_SCHEMA_VERSION) {
                return Result.failure(
                    BackupValidationException("Unsupported backup version ($schemaVersion).")
                )
            }

            val exportedAt = root.optLong("exportedAt", 0L)
            val notesArray = root.optJSONArray("notes")
                ?: return Result.failure(BackupValidationException("Backup file is missing notes data."))

            val notes = buildList(notesArray.length()) {
                for (i in 0 until notesArray.length()) {
                    val noteObj = notesArray.optJSONObject(i)
                        ?: return Result.failure(
                            BackupValidationException("Corrupted note entry at index $i.")
                        )
                    add(parseNote(noteObj))
                }
            }

            Result.success(
                BackupPayload(
                    schemaVersion = schemaVersion,
                    exportedAt = exportedAt,
                    notes = notes
                )
            )
        } catch (e: BackupValidationException) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(BackupValidationException("Backup file is corrupted or not valid JSON."))
        }
    }

    private fun noteToJson(note: BackupNote): JSONObject {
        return JSONObject().apply {
            put("title", note.title)
            put("content", note.content)
            put("isChecklist", note.isChecklist)
            put("checklistItems", checklistToJson(note.checklistItems))
            put("colorKey", note.colorKey)
            put("createdAt", note.createdAt)
            put("updatedAt", note.updatedAt)
            put("versions", JSONArray().apply {
                note.versions.take(MAX_VERSIONS_PER_NOTE).forEach { version ->
                    put(versionToJson(version))
                }
            })
        }
    }

    private fun versionToJson(version: BackupNoteVersion): JSONObject {
        return JSONObject().apply {
            put("title", version.title)
            put("content", version.content)
            put("isChecklist", version.isChecklist)
            put("checklistItems", checklistToJson(version.checklistItems))
            put("colorKey", version.colorKey)
            put("noteCreatedAt", version.noteCreatedAt)
            put("noteUpdatedAt", version.noteUpdatedAt)
            put("savedAt", version.savedAt)
        }
    }

    private fun checklistToJson(items: List<ChecklistItem>): JSONArray {
        return JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("isChecked", item.isChecked)
                    }
                )
            }
        }
    }

    private fun parseNote(obj: JSONObject): BackupNote {
        if (!obj.has("createdAt") || !obj.has("updatedAt")) {
            throw BackupValidationException("Note entry is missing required timestamps.")
        }
        val createdAt = obj.getLong("createdAt")
        val updatedAt = obj.getLong("updatedAt")
        if (createdAt < 0L || updatedAt < 0L) {
            throw BackupValidationException("Note entry contains invalid negative timestamps.")
        }

        val versionsArray = obj.optJSONArray("versions") ?: JSONArray()
        val versions = buildList {
            for (i in 0 until versionsArray.length()) {
                val versionObj = versionsArray.optJSONObject(i)
                    ?: throw BackupValidationException("Corrupted version entry in backup.")
                add(parseVersion(versionObj))
            }
        }.sortedByDescending { it.savedAt }.take(MAX_VERSIONS_PER_NOTE)

        return BackupNote(
            title = obj.optString("title", ""),
            content = obj.optString("content", ""),
            isChecklist = obj.optBoolean("isChecklist", false),
            checklistItems = parseChecklist(obj.optJSONArray("checklistItems")),
            colorKey = NoteColor.fromKey(obj.optString("colorKey", NoteColor.DEFAULT.key)).key,
            createdAt = createdAt,
            updatedAt = updatedAt,
            versions = versions
        )
    }

    private fun parseVersion(obj: JSONObject): BackupNoteVersion {
        return BackupNoteVersion(
            title = obj.optString("title", ""),
            content = obj.optString("content", ""),
            isChecklist = obj.optBoolean("isChecklist", false),
            checklistItems = parseChecklist(obj.optJSONArray("checklistItems")),
            colorKey = NoteColor.fromKey(obj.optString("colorKey", NoteColor.DEFAULT.key)).key,
            noteCreatedAt = obj.optLong("noteCreatedAt", 0L),
            noteUpdatedAt = obj.optLong("noteUpdatedAt", 0L),
            savedAt = obj.optLong("savedAt", 0L)
        )
    }

    private fun parseChecklist(array: JSONArray?): List<ChecklistItem> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val itemObj = array.optJSONObject(i)
                    ?: throw BackupValidationException("Corrupted checklist item in backup.")
                add(
                    ChecklistItem(
                        id = itemObj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        text = itemObj.optString("text", ""),
                        isChecked = itemObj.optBoolean("isChecked", false)
                    )
                )
            }
        }
    }
}

