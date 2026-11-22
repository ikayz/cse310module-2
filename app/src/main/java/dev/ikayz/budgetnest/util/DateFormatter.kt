package dev.ikayz.budgetnest.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    private val longDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)

    fun formatShortDate(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(zoneId)
            .toLocalDate()
            .format(shortDateFormatter)
    }

    fun formatLongDate(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(zoneId)
            .toLocalDate()
            .format(longDateFormatter)
    }
}
