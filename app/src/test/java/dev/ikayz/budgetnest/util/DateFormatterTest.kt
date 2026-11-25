package dev.ikayz.budgetnest.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class DateFormatterTest {

    @Test
    fun formatShortAndLongDate_forUtcMidnight_neverShiftsCalendarDayAcrossTimezones() {
        val utcMidnightNov22 = DateFormatter.localDateToUtcMidnightMillis(LocalDate.of(2026, 11, 22))

        // Formatting always uses UTC by default so calendar date stays 22 Nov 2026 everywhere
        assertEquals("22 Nov 2026", DateFormatter.formatShortDate(utcMidnightNov22))
        assertEquals("Sun, 22 Nov 2026", DateFormatter.formatLongDate(utcMidnightNov22))

        // Confirm UTC midnight instant is literally 2026-11-22T00:00:00Z
        assertEquals(Instant.parse("2026-11-22T00:00:00Z").toEpochMilli(), utcMidnightNov22)
    }

    @Test
    fun todayUtcMidnightMillis_inUtcPlus2EarlyMorning_returnsLocalCalendarDateAtUtcMidnight() {
        // 00:30 on 22 Nov 2026 in UTC+2 (Lusaka) is 22:30 on 21 Nov 2026 in UTC
        val instant = Instant.parse("2026-11-21T22:30:00Z")
        val lusakaZone = ZoneOffset.ofHours(2)

        val result = DateFormatter.todayUtcMidnightMillis(clockZone = lusakaZone, now = instant)

        assertEquals(Instant.parse("2026-11-22T00:00:00Z").toEpochMilli(), result)
        assertEquals("22 Nov 2026", DateFormatter.formatShortDate(result))
    }

    @Test
    fun todayUtcMidnightMillis_inNegativeTimezoneLateEvening_returnsLocalCalendarDateAtUtcMidnight() {
        // 21:00 on 22 Nov 2026 in UTC-5 is 02:00 on 23 Nov 2026 in UTC
        val instant = Instant.parse("2026-11-23T02:00:00Z")
        val negativeZone = ZoneOffset.ofHours(-5)

        val result = DateFormatter.todayUtcMidnightMillis(clockZone = negativeZone, now = instant)

        assertEquals(Instant.parse("2026-11-22T00:00:00Z").toEpochMilli(), result)
        assertEquals("22 Nov 2026", DateFormatter.formatShortDate(result))
    }

    @Test
    fun todayUtcMidnightMillis_inUtc_returnsUtcDateAtMidnight() {
        val instant = Instant.parse("2026-11-22T14:45:00Z")

        val result = DateFormatter.todayUtcMidnightMillis(clockZone = ZoneOffset.UTC, now = instant)

        assertEquals(Instant.parse("2026-11-22T00:00:00Z").toEpochMilli(), result)
        assertEquals("Sun, 22 Nov 2026", DateFormatter.formatLongDate(result))
    }

    @Test
    fun toUtcMidnightMillis_normalizesMidDayTimestampToUtcMidnight() {
        val midDayUtc = Instant.parse("2026-11-22T15:30:45Z").toEpochMilli()

        val normalized = DateFormatter.toUtcMidnightMillis(midDayUtc)

        assertEquals(Instant.parse("2026-11-22T00:00:00Z").toEpochMilli(), normalized)
    }
}
