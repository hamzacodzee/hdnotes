package com.hd.notes.domain.model

/**
 * Curated solid dark-theme colors for notes and widgets.
 */
enum class NoteColor(
    val key: String,
    val label: String,
    val surfaceHex: Long,
    val widgetHeaderHex: Long
) {
    DEFAULT("default", "Default", 0xFF1A1A1E, 0xFF232329),
    BLUE("blue", "Blue", 0xFF1B2838, 0xFF233448),
    GREEN("green", "Green", 0xFF182C25, 0xFF203A31),
    AMBER("amber", "Amber", 0xFF2D2418, 0xFF3B2F20),
    PLUM("plum", "Plum", 0xFF271D30, 0xFF33263F),
    CRIMSON("crimson", "Crimson", 0xFF2E1A1E, 0xFF3D2328),
    TEAL("teal", "Teal", 0xFF162B2E, 0xFF1E383C),
    CHARCOAL("charcoal", "Charcoal", 0xFF26262C, 0xFF313139);

    companion object {
        fun fromKey(key: String?): NoteColor {
            return entries.firstOrNull { it.key == key } ?: DEFAULT
        }
    }
}

