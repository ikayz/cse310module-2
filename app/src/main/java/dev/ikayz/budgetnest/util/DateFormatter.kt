package dev.ikayz.budgetnest.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Date utilities using a consistent **UTC midnight** convention for date-only transaction dates.
 *
 * Material 3's `DatePicker` emits and expects epoch milliseconds at `00:00:00Z` (UTC midnight).
 * Storing and formatting transaction dates in [ZoneOffset.UTC] ensures a transaction's calendar
 * date never shifts by a day across timezones (e.g., UTC+2 vs. UTC-5).
 */
object DateFormatter {

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    private val longDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)

    /**
     * Returns UTC midnight (`00:00:00Z`) for today's calendar date in [clockZone].
     *
     * Computing the user's local [LocalDate] first prevents late-night or early-morning
     * timestamps in non-UTC timezones (such as CAT / UTC+2) from resolving to yesterday or
     * tomorrow when passed to Material 3's UTC-based `DatePicker`.
     */
    fun todayUtcMidnightMillis(
        clockZone: ZoneId = ZoneId.systemDefault(),
        now: Instant = Instant.now()
    ): Long {
        val localToday: LocalDate = now.atZone(clockZone).toLocalDate()
        return localDateToUtcMidnightMillis(localToday)
    }

    /**
     * Normalizes [timestampMillis] to UTC midnight of its calendar date in [sourceZone].
     */
    fun toUtcMidnightMillis(
        timestampMillis: Long,
        sourceZone: ZoneId = ZoneOffset.UTC
    ): Long {
        val date = Instant.ofEpochMilli(timestampMillis).atZone(sourceZone).toLocalDate()
        return localDateToUtcMidnightMillis(date)
    }

    /**
     * Converts a calendar [LocalDate] to epoch milliseconds at `00:00:00Z` (UTC midnight).
     */
    fun localDateToUtcMidnightMillis(date: LocalDate): Long {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /**
     * Formats [timestampMillis] into a compact date label (e.g., `"22 Nov 2026"`).
     */
    fun formatShortDate(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneOffset.UTC
    ): String {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(zoneId)
            .toLocalDate()
            .format(shortDateFormatter)
    }

    /**
     * Formats [timestampMillis] into a full date label including weekday (e.g., `"Sun, 22 Nov 2026"`).
     */
    fun formatLongDate(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneOffset.UTC
    ): String {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(zoneId)
            .toLocalDate()
            .format(longDateFormatter)
    }
}
