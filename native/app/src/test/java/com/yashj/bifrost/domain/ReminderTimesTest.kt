package com.yashj.bifrost.domain

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReminderTimesTest {
    private val london = ZoneId.of("Europe/London")
    private fun at(d: Int, h: Int, m: Int = 0) = ZonedDateTime.of(2026, 12, d, h, m, 0, 0, london)

    @Test fun laterTodayFiresToday() = assertEquals(at(12, 8), nextFire(at(12, 7), LocalTime.of(8, 0)))

    @Test fun pastOrEqualGoesToTomorrow() {
        assertEquals(at(13, 8), nextFire(at(12, 8), LocalTime.of(8, 0)))
        assertEquals(at(13, 21, 30), nextFire(at(12, 22), LocalTime.of(21, 30)))
    }

    @Test fun dstSpringForwardDay() {
        val now = ZonedDateTime.of(2027, 3, 28, 0, 30, 0, 0, london)
        assertEquals(ZonedDateTime.of(2027, 3, 28, 2, 30, 0, 0, london), nextFire(now, LocalTime.of(1, 30)))
    }

    @Test fun malformedTimeIsOff() {
        assertNull(timeOf(Reminders("8am", null), Slot.Morning))
        assertNull(timeOf(Reminders("08:00", null), Slot.Night))
        assertEquals(LocalTime.of(14, 0), timeOf(DEFAULT_SETTINGS.reminders, Slot.Afternoon))
    }

    @Test fun withTimePadsAndRoundTrips() {
        val r = withTime(DEFAULT_SETTINGS.reminders, Slot.Night, LocalTime.of(7, 5))
        assertEquals("07:05", r.night)
        assertEquals(LocalTime.of(7, 5), timeOf(r, Slot.Night))
        assertNull(withTime(r, Slot.Afternoon, null).afternoon)
    }

    @Test fun nextDayStartAt4() {
        assertEquals(at(13, 4), nextDayStart(at(12, 4), 4))
        assertEquals(at(12, 4), nextDayStart(at(12, 1), 4))
    }

    @Test fun changedSlotsAreOnlyTheOnesWhoseTimeMoved() {
        val r = DEFAULT_SETTINGS.reminders
        assertEquals(emptyList<Slot>(), changedSlots(r, r))
        assertEquals(listOf(Slot.Night), changedSlots(r, r.copy(night = "22:00")))
        assertEquals(listOf(Slot.Afternoon), changedSlots(r, r.copy(afternoon = null)))
    }
}
