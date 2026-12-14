package com.hd.notes.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Formats epoch millisecond timestamps into readable local date/time strings.
 */
object DateTimeFormatterUtil {

    fun formatDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(Locale.getDefault())
            .withZone(ZoneId.systemDefault())
        return formatter.format(Instant.ofEpochMilli(epochMillis))
    }
}

