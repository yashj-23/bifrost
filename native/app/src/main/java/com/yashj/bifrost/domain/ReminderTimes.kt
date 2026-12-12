package com.yashj.bifrost.domain

import java.time.LocalTime
import java.time.ZonedDateTime

// N9: the three daily reminders' times. Saved as "HH:MM" in settings.reminders; null (or anything unreadable) = off.

enum class Slot { Morning, Afternoon, Night }

private val HHMM = Regex("""^([01]\d|2[0-3]):([0-5]\d)$""")

/** The slot's time, or null when it is off or unreadable. */
fun timeOf(r: Reminders, slot: Slot): LocalTime? {
    val raw = when (slot) { Slot.Morning -> r.morning; Slot.Afternoon -> r.afternoon; Slot.Night -> r.night } ?: return null
    val m = HHMM.matchEntire(raw) ?: return null
    return LocalTime.of(m.groupValues[1].toInt(), m.groupValues[2].toInt())
}

/** `r` with the slot set to `t` ("HH:MM", zero-padded), or off when `t` is null. */
fun withTime(r: Reminders, slot: Slot, t: LocalTime?): Reminders {
    val v = t?.let { "%02d:%02d".format(it.hour, it.minute) }
    return when (slot) { Slot.Morning -> r.copy(morning = v); Slot.Afternoon -> r.copy(afternoon = v); Slot.Night -> r.copy(night = v) }
}

/** The next moment at `t` strictly after `now`: today, else tomorrow. A time in a DST gap moves forward (java.time). */
fun nextFire(now: ZonedDateTime, t: LocalTime): ZonedDateTime {
    val today = ZonedDateTime.of(now.toLocalDate(), t, now.zone)
    return if (today.isAfter(now)) today else ZonedDateTime.of(now.toLocalDate().plusDays(1), t, now.zone)
}

/** The next start of an app day (`dayStartHour`:00) strictly after `now`. */
fun nextDayStart(now: ZonedDateTime, dayStartHour: Int): ZonedDateTime = nextFire(now, LocalTime.of(dayStartHour, 0))

/** The slots whose time (or on/off) differs between `prev` and `next`: only their alarms need setting again. */
fun changedSlots(prev: Reminders, next: Reminders): List<Slot> = Slot.entries.filter { timeOf(prev, it) != timeOf(next, it) }
