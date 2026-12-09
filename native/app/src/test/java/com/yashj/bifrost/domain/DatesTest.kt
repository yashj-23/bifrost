package com.yashj.bifrost.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of src/domain/dates.test.ts and dates.london.test.ts. The zone is passed in instead of process.env.TZ.
class DatesTest {
    private val utc = ZoneOffset.UTC
    private val london = ZoneId.of("Europe/London")

    /** Like JS `new Date(y, m0, d, h, min)` in `zone` (a time in a spring-forward gap moves forward, as JS does). */
    private fun at(y: Int, m0: Int, d: Int, h: Int, min: Int, zone: ZoneId = utc): Instant =
        LocalDateTime.of(y, m0 + 1, d, h, min).atZone(zone).toInstant()

    @Test fun `before day start counts as yesterday`() {
        assertEquals("2026-12-06", dayKey(at(2026, 11, 7, 1, 0), utc, 4))
        assertEquals("2026-12-07", dayKey(at(2026, 11, 7, 4, 0), utc, 4))
        assertEquals("2026-12-06", dayKey(at(2026, 11, 7, 3, 59), utc, 4))
        assertEquals("2026-12-31", dayKey(at(2027, 0, 1, 2, 0), utc, 4))
        assertEquals("2026-12-07", dayKey(at(2026, 11, 7, 0, 0), utc, 0))
    }

    @Test fun `addDays across month and year`() {
        assertEquals("2027-01-01", addDays("2026-12-31", 1))
        assertEquals("2027-02-28", addDays("2027-03-01", -1))
        assertEquals("2028-02-29", addDays("2028-03-01", -1))
        assertEquals("2026-12-07", addDays("2026-12-07", 0))
        assertEquals("2027-12-07", addDays("2026-12-07", 365))
    }

    @Test fun `days between`() {
        assertEquals(30, daysBetween("2026-12-01", "2026-12-31"))
        assertEquals(-30, daysBetween("2026-12-31", "2026-12-01"))
        assertEquals(1, daysBetween("2026-12-31", "2027-01-01"))
    }

    @Test fun `weekday is 0 for Sunday`() {
        assertEquals(0, weekday("2026-12-06"))
        assertEquals(1, weekday("2026-12-07"))
        assertEquals(6, weekday("2027-01-02"))
    }

    @Test fun `lastNDays has length 31 and ends with today`() {
        val days = lastNDays("2026-12-07", 31)
        assertEquals(31, days.size)
        assertEquals("2026-12-07", days[30])
        assertEquals("2026-11-07", days[0])
        assertEquals(emptyList(), lastNDays("2026-12-07", 0))
    }

    @Test fun `monthCells are the last n days with their weekday`() {
        val cells = monthCells("2026-12-07")
        assertEquals(31, cells.size)
        assertEquals(Cell("2026-12-07", 1), cells[30])
        assertEquals(Cell("2026-12-06", 0), cells[29])
        assertEquals(7, monthCells("2026-12-07", 7).size)
    }

    @Test fun `london addDays across the DST change`() {
        assertEquals("2027-03-28", addDays("2027-03-27", 1))
        assertEquals("2027-03-29", addDays("2027-03-28", 1))
        assertEquals("2027-10-31", addDays("2027-10-30", 1))
        assertEquals("2027-11-01", addDays("2027-10-31", 1))
        assertEquals(2, daysBetween("2027-03-27", "2027-03-29"))
    }

    @Test fun `london dayKey on the 23-hour day before day start is the day before`() {
        assertEquals("2027-03-27", dayKey(at(2027, 2, 28, 1, 30, london), london, 4))
        assertEquals("2027-03-27", dayKey(at(2027, 2, 28, 3, 59, london), london, 4))
        assertEquals("2027-03-28", dayKey(at(2027, 2, 28, 4, 30, london), london, 4))
    }

    @Test fun `london dayKey on the 25-hour day`() {
        assertEquals("2027-10-30", dayKey(at(2027, 9, 31, 3, 30, london), london, 4))
        assertEquals("2027-10-31", dayKey(at(2027, 9, 31, 4, 0, london), london, 4))
    }

    @Test fun `same instant gives the local day of each zone`() {
        val i = Instant.parse("2026-12-07T23:30:00Z")
        assertEquals("2026-12-07", dayKey(i, utc, 4))
        assertEquals("2026-12-08", dayKey(i, ZoneId.of("Asia/Kolkata"), 4)) // 05:00 next day there
    }

    @Test fun `iso has the JS toISOString shape`() {
        assertEquals("2026-12-07T09:00:00.000Z", iso(Instant.parse("2026-12-07T09:00:00Z")))
        assertEquals("2026-12-07T09:00:00.123Z", iso(Instant.parse("2026-12-07T09:00:00.123456789Z")))
    }
}
