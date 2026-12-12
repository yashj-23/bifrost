package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WidgetModelTest {
    private val now = at(2026, 12, 12, 9)
    private val today = dayKey(now, UTC, 4)
    private val seed = seedAt(now)
    private val home get() = homeIdentities(seed)

    @Test fun countAndDotsMatchHome() {
        val m = widgetModel(fillTicks(seed, home[1].id, today), today, UTC)
        assertEquals(home.map { it.color }, m.dots.map { it.color })
        assertEquals(listOf(false, true, false, false).take(home.size), m.dots.map { it.counted })
        assertFalse(m.done)
        assertEquals("Check in tonight", m.line)
    }

    @Test fun doneWhenAllCounted() {
        val m = widgetModel(home.fold(seed) { s, i -> fillTicks(s, i.id, today) }, today, UTC)
        assertTrue(m.done)
        assertEquals("Done today ✓", m.line)
    }

    @Test fun archivedOrOffHomeLeavesTheDots() {
        val gone = home[0].id
        val s = seed.copy(identities = seed.identities.map { if (it.id == gone) it.copy(archived = true) else it })
        assertFalse(widgetModel(s, today, UTC).dots.any { it.color == home[0].color })
    }

    @Test fun noHomeIdentitiesSaysOpenBifrost() {
        val s = seed.copy(identities = seed.identities.map { it.copy(onHome = false) })
        val m = widgetModel(s, today, UTC)
        assertTrue(m.dots.isEmpty()); assertFalse(m.done)
        assertEquals("Open Bifrost", m.line)
    }

    @Test fun dayNEqualsHome() {
        val s = fillTicks(seed, home[0].id, today)
        assertEquals(homeDayN(s, today, UTC), widgetModel(s, today, UTC).dayN)
        assertEquals(1, widgetModel(s, today, UTC).dayN)
    }
}
