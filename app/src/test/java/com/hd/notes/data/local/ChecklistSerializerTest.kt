package com.hd.notes.data.local

import com.hd.notes.domain.model.ChecklistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistSerializerTest {

    @Test
    fun roundTrip_preservesItems() {
        val items = listOf(
            ChecklistItem(id = "1", text = "Buy milk", isChecked = false),
            ChecklistItem(id = "2", text = "Walk dog", isChecked = true)
        )

        val json = ChecklistSerializer.toJson(items)
        val restored = ChecklistSerializer.fromJson(json)

        assertEquals(items, restored)
    }

    @Test
    fun fromJson_handlesBlankOrInvalidJsonSafely() {
        assertTrue(ChecklistSerializer.fromJson("").isEmpty())
        assertTrue(ChecklistSerializer.fromJson("   ").isEmpty())
        assertTrue(ChecklistSerializer.fromJson("not-json").isEmpty())
    }
}

