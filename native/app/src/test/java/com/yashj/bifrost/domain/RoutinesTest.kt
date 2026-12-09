package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of src/domain/routines.test.ts.
class RoutinesTest {
    private val now = at(2026, 12, 8, 10)
    private val today = "2026-12-08" // a Tuesday
    private val sunday = "2026-12-06"
    private fun seed() = seedAt(now)
    private fun first(s: AppState) = s.routines[0].id

    @Test fun `the test days are what they say`() {
        assertEquals(2, weekday(today)); assertEquals(0, weekday(sunday))
    }

    @Test fun `toggle adds and removes today`() {
        val s = seed()
        val on = toggleRoutine(s, first(s), today)
        assertEquals(listOf(today), on.routineLog[first(s)])
        assertTrue(isTicked(on, first(s), today))
        val off = toggleRoutine(on, first(s), today)
        assertFalse(isTicked(off, first(s), today))
        assertEquals(emptyList(), off.routineLog[first(s)])
    }

    @Test fun `not active on a day off`() {
        val s = seed()
        val weekdays = editRoutine(s, first(s), RoutinePatch(days = listOf(1, 2, 3, 4, 5)))
        val r = weekdays.routines[0]
        assertTrue(activeToday(r, today))
        assertFalse(activeToday(r, sunday))
        assertFalse(r.id in routinesForToday(weekdays, sunday).map { it.id })
    }

    @Test fun `resets by itself - ticked yesterday is not ticked today`() {
        val s = seed()
        assertFalse(isTicked(toggleRoutine(s, first(s), addDays(today, -1)), first(s), today))
    }

    @Test fun `progress counts only routines active today`() {
        val s0 = seed()
        val s1 = editRoutine(s0, s0.routines[1].id, RoutinePatch(days = listOf(0)))
        val s = toggleRoutine(toggleRoutine(s1, first(s1), today), s1.routines[1].id, today)
        assertEquals(Progress(1, s0.routines.size - 1), routineProgress(s, today))
    }

    @Test fun `log stays sorted and unique`() {
        val s0 = seed()
        val s = s0.copy(routineLog = mapOf(first(s0) to listOf(today, addDays(today, -3), addDays(today, -3))))
        assertEquals(listOf(addDays(today, -3), addDays(today, -1), today), toggleRoutine(s, first(s), addDays(today, -1)).routineLog[first(s)])
    }

    @Test fun `add, edit and archive`() {
        val s0 = seed()
        val s1 = addRoutine(s0, "  Floss  ", null, now)
        val r = s1.routines.last()
        assertEquals("Floss", r.name)
        assertEquals((0..6).toList(), r.days)
        assertSame(s0, addRoutine(s0, " ", null, now))
        val s2 = editRoutine(s1, r.id, RoutinePatch(name = "Floss teeth", color = "#22C55E", days = listOf(3, 1, 1)))
        with(s2.routines.last()) { assertEquals("Floss teeth", name); assertEquals("#22C55E", color); assertEquals(listOf(1, 3), days) }
        assertFalse(r.id in routinesForToday(archiveRoutine(s2, r.id), today).map { it.id })
    }

    @Test fun `routines for today follow their order`() {
        val s0 = seed()
        assertEquals(s0.routines.map { it.name }, routinesForToday(s0.copy(routines = s0.routines.reversed()), today).map { it.name })
    }
}
