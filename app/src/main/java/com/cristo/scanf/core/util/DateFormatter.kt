package com.cristo.scanf.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val spanish = Locale("es", "MX")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", spanish)
private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", spanish)

/** "Hoy · 10:32", "Ayer · 18:40", "Lun · 17:20" (últimos 7 días) o "05/11/2026". */
fun formatScanDate(
    epochMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    if (epochMillis <= 0L) return ""
    val date = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val days = today.toEpochDay() - date.toLocalDate().toEpochDay()
    val time = date.format(timeFormat)

    return when {
        days == 0L -> "Hoy · $time"
        days == 1L -> "Ayer · $time"
        days in 2..6 -> {
            val day = date.dayOfWeek.getDisplayName(TextStyle.SHORT, spanish)
                .replaceFirstChar { it.uppercase() }
            "$day · $time"
        }
        else -> date.format(dateFormat)
    }
}
