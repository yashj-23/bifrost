package com.yashj.bifrost.screens.home

import com.yashj.bifrost.domain.UTC
import com.yashj.bifrost.domain.at
import com.yashj.bifrost.domain.homeDayN
import com.yashj.bifrost.domain.seedAt
import com.yashj.bifrost.domain.toggleTick
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What Home shows, from web Home.tsx and selectors.ts (selectHomeTodo, nextLine).
class HomeModelTest {
    private val now = at(2026, 12, 10, 9)
    private val today = "2026-12-10"
    private val seed = seedAt(now)

    @Test fun `the date line`() {
        assertEquals("Thursday, 10 December", dateLine(today))
        assertEquals("Sunday, 6 December", dateLine("2026-12-06"))
    }

    @Test fun `seed shows the home identities first, then the rest`() {
        val m = homeModel(seed, today, UTC)
        val home = seed.identities.filter { it.onHome && !it.archived }.sortedBy { it.order }.take(4)
        assertEquals(home.map { it.id }, m.home.map { it.id })
        assertEquals(seed.identities.count { !it.archived }, m.row.size)
        assertEquals(home.map { it.id }, m.row.take(home.size).map { it.identity.id })
    }

    @Test fun `To-do shows priority 1's next step and every area`() {
        val m = homeModel(seed, today, UTC)
        assertEquals("Make 5 flash cards", m.todoLine) // the seed has its first step done
        assertEquals(listOf("Study", "Coding", "Gym", "Friends"), m.boxes.map { it.area.name })
    }

    @Test fun `no areas says write your first step`() {
        val m = homeModel(seed.copy(areas = emptyList(), steps = emptyList()), today, UTC)
        assertEquals("Write your first step", m.todoLine)
    }

    @Test fun `ticking an identity updates Day N`() {
        val id = seed.identities.first { it.onHome }.id
        val before = homeModel(seed, today, UTC).dayN
        val s = (0..3).fold(seed) { acc, k -> toggleTick(acc, id, k, today) }
        val after = homeModel(s, today, UTC).dayN
        assertEquals(homeDayN(s, today, UTC), after)
        assertTrue(after > before, "before $before after $after")
    }

    @Test fun `the reminder is the first playbook card before any plan`() {
        assertEquals("Work at the desk, never on the bed.", homeModel(seed, today, UTC).reminder)
    }

    @Test fun `no playbook cards shows Add your first card`() {
        val s = seed.copy(cards = emptyList())
        assertEquals("Add your first card", homeModel(s, today, UTC).reminder)
    }

    @Test fun `streaks show one grid of 28 days per home identity`() {
        val m = homeModel(seed, today, UTC)
        assertEquals(m.home.size, m.grids.size)
        assertTrue(m.grids.all { it.days.size == 28 })
    }

    @Test fun `the first section is called Compass`() {
        // Yash (2026-12-10): "Overview" is renamed "Compass" on screen; inside, it stays the overview section.
        assertEquals("Compass", lookOf(com.yashj.bifrost.nav.SectionId.Overview).title)
    }
}
