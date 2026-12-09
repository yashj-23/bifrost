package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of src/domain/areas.order.test.ts: priority order and area management.
class AreasOrderTest {
    private val now = at(2026, 12, 8, 10)
    private fun seed() = seedAt(now)
    private fun names(s: AppState) = orderedAreas(s).map { it.name }
    private fun id(s: AppState, name: String) = s.areas.first { it.name == name }.id

    @Test fun `ranked first in rank order, unranked after in manual order`() {
        val s0 = seed()
        val s = s0.copy(priorities = listOf(Priority(id(s0, "Gym"), ""), Priority(id(s0, "Study"), "")))
        assertEquals(listOf("Gym", "Study", "Coding", "Friends"), names(s))
        assertEquals(1, rankOf(s, id(s, "Gym")))
        assertNull(rankOf(s, id(s, "Coding")))
    }

    @Test fun `archive area - gone from the list, priorities and Home, steps kept, pins trimmed`() {
        val s0 = seed()
        val study = id(s0, "Study")
        val card = s0.cards[0].copy(pinAreaIds = PinAreas.Some(listOf(study, id(s0, "Gym"))))
        val s1 = s0.copy(cards = listOf(card) + s0.cards.drop(1), priorities = listOf(Priority(study, "x")) + s0.priorities.filter { it.areaId != study })
        val stepsBefore = s1.steps.count { it.areaId == study }
        val s = archiveArea(s1, study)
        assertFalse("Study" in names(s))
        assertFalse(s.priorities.any { it.areaId == study })
        assertNotEquals(study, homeTodoArea(s)?.id)
        assertEquals(stepsBefore, s.steps.count { it.areaId == study })
        assertEquals(PinAreas.Some(listOf(id(s0, "Gym"))), s.cards[0].pinAreaIds)
    }

    @Test fun `a card pinned to all stays all after an archive`() {
        val s0 = seed()
        val s1 = s0.copy(cards = listOf(s0.cards[0].copy(pinAreaIds = PinAreas.All)))
        assertEquals(PinAreas.All, archiveArea(s1, id(s0, "Study")).cards[0].pinAreaIds)
    }

    @Test fun `homeTodoArea - priority 1, else the first area`() {
        val s = seed()
        val coding = id(s, "Coding")
        assertEquals(coding, homeTodoArea(s.copy(priorities = listOf(Priority(coding, ""))))?.id)
        assertEquals(s.areas[0].id, homeTodoArea(s.copy(priorities = emptyList()))?.id)
        assertNull(homeTodoArea(s.copy(areas = emptyList())))
    }

    @Test fun `addArea uses nextColor and seeds no steps`() {
        val s = seed()
        val after = addArea(s, "  Music  ", null, now)
        val music = after.areas.last()
        assertEquals("Music", music.name)
        assertEquals(nextColor(s), music.color)
        assertFalse(music.archived)
        assertEquals(s.steps.size, after.steps.size)
        assertEquals("Music", names(after).last())
    }

    @Test fun `name clamped to 32, a blank name adds nothing`() {
        val s = seed()
        assertEquals(32, addArea(s, "n".repeat(40), "#3B82F6", now).areas.last().name.length)
        assertSame(s, addArea(s, "  ", null, now))
    }

    @Test fun `editArea renames, recolours and sets keywords`() {
        val s = seed()
        val study = id(s, "Study")
        val kw = listOf(" PYQ ", "pyq", "") + List(12) { "k$it" }
        val a = editArea(s, study, AreaPatch(name = "Exams", color = "#22C55E", keywords = kw)).areas.first { it.id == study }
        assertEquals("Exams", a.name)
        assertEquals("#22C55E", a.color)
        assertEquals(listOf("pyq", "k0", "k1", "k2", "k3", "k4", "k5", "k6", "k7", "k8"), a.keywords)
        assertEquals("Study", editArea(s, study, AreaPatch(name = " ")).areas.first { it.id == study }.name)
        assertTrue(true)
    }
}
