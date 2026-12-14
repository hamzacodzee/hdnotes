package com.hd.notes.data.local

import com.hd.notes.domain.model.ChecklistItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Serializes and deserializes [ChecklistItem] lists to/from JSON without external dependencies.
 */
object ChecklistSerializer {

    private const val KEY_ID = "id"
    private const val KEY_TEXT = "text"
    private const val KEY_CHECKED = "isChecked"

    fun toJson(items: List<ChecklistItem>): String {
        val array = JSONArray()
        for (item in items) {
            val obj = JSONObject().apply {
                put(KEY_ID, item.id)
                put(KEY_TEXT, item.text)
                put(KEY_CHECKED, item.isChecked)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun fromJson(json: String): List<ChecklistItem> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        ChecklistItem(
                            id = obj.optString(KEY_ID).ifBlank { UUID.randomUUID().toString() },
                            text = obj.optString(KEY_TEXT, ""),
                            isChecked = obj.optBoolean(KEY_CHECKED, false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

