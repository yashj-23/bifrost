package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of src/domain/identities.test.ts.
class IdentitiesTest {
    private val now = at(2026, 12, 8, 10)
    private val today = "2026-12-08"
    private fun seed() = seedAt(now)
    private fun first(s: AppState) = s.identities[0]
    private val none = listOf(false, false, false, false)

    @Test fun `toggle on and off`() {
        val s = seed()
        val id = first(s).id
        assertEquals(none, ticksOf(s, id, today))
        val on = toggleTick(s, id, 2, today)
        assertEquals(listOf(false, false, true, false), ticksOf(on, id, today))
        assertEquals(none, ticksOf(on, id, "2026-12-07"))
        assertEquals(none, ticksOf(toggleTick(on, id, 2, today), id, today))
    }

    @Test fun `tile lines use first lines, an empty list says Add one in Edit`() {
        val i = first(seed())
        assertEquals(listOf(i.lists.thought[0], i.lists.choice[0], i.lists.behavior[0], i.lists.feel[0]), tileLines(i))
        val lines = tileLines(i.copy(lists = i.lists.copy(choice = emptyList(), feel = listOf("  "))))
        assertEquals("Add one in Edit", lines[1]); assertEquals("Add one in Edit", lines[3])
    }

    @Test fun `edit drops empty lines, trims and clamps to 100`() {
        val s = seed()
        val id = first(s).id
        val e = editIdentity(s, id, IdentityPatch(name = "  Coder  ", lists = first(s).lists.copy(behavior = listOf("  Ship it ", "", "   ", "x".repeat(150)))))
        assertEquals("Coder", e.identities[0].name)
        assertEquals(listOf("Ship it", "x".repeat(100)), e.identities[0].lists.behavior)
        assertEquals(first(s).name, editIdentity(s, id, IdentityPatch(name = "   ")).identities[0].name)
        assertEquals(120, editIdentity(s, id, IdentityPatch(iam = "y".repeat(200))).identities[0].iam.length)
    }

    @Test fun `create uses next colour, empty lists, no history`() {
        val s = seed()
        val areaId = s.areas[0].id
        val c = createIdentity(s, NewIdentity("Reader", "I am someone who reads", areaId, null), now)
        val i = c.identities.last()
        assertEquals(s.identities.size + 1, c.identities.size)
        assertEquals(listOf("Reader", "I am someone who reads", areaId, nextColor(s)), listOf(i.name, i.iam, i.areaId, i.color))
        assertNull(i.photoId); assertFalse(i.archived); assertFalse(i.onHome)
        assertEquals(Lists(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()), i.lists)
        assertEquals(iso(now), i.createdAt)
        assertNull(c.checkins[i.id])
        assertSame(s, createIdentity(s, NewIdentity("  ", "", areaId, null), now))
    }

    @Test fun `setPhoto stores the photo id`() {
        val s = seed()
        assertEquals("p1", setPhoto(s, first(s).id, "p1").identities[0].photoId)
        assertNull(setPhoto(setPhoto(s, first(s).id, "p1"), first(s).id, null).identities[0].photoId)
    }

    @Test fun `onHome max 4 - a fifth is blocked and the state is unchanged`() {
        val s = seed()
        assertEquals(4, s.identities.count { it.onHome })
        val fifth = s.identities.first { !it.onHome }
        val (state, blocked) = setOnHome(s, fifth.id, true)
        assertTrue(blocked); assertSame(s, state)
        val (off, b1) = setOnHome(s, first(s).id, false)
        assertFalse(b1)
        val (s2, b2) = setOnHome(off, fifth.id, true)
        assertFalse(b2)
        assertTrue(s2.identities.first { it.id == fifth.id }.onHome)
    }

    @Test fun `archive removes from home`() {
        val s = seed()
        val a = archiveIdentity(s, first(s).id).identities[0]
        assertTrue(a.archived); assertFalse(a.onHome)
    }

    @Test fun `grouping puts archived-area identities in Other, drops archived identities and empty groups`() {
        val s = seed()
        val groups = identitiesByArea(s)
        assertTrue(groups.all { it.identities.isNotEmpty() })
        assertFalse(groups.any { it.area == null })
        val gone = first(s).areaId
        val g2 = identitiesByArea(archiveArea(s, gone))
        assertEquals(s.identities.filter { it.areaId == gone }.map { it.id }, g2.first { it.area == null }.identities.map { it.id })
        assertNull(g2.last().area)
        assertFalse(identitiesByArea(archiveIdentity(s, first(s).id)).flatMap { it.identities }.any { it.id == first(s).id })
    }

    @Test fun `fillTicks sets all 4 for today only`() {
        val s0 = seed()
        val id = first(s0).id
        val f = fillTicks(toggleTick(s0, id, 0, "2026-12-07"), id, today)
        assertEquals(listOf(true, true, true, true), ticksOf(f, id, today))
        assertEquals(listOf(true, false, false, false), ticksOf(f, id, "2026-12-07"))
    }

    @Test fun `clearTicks empties today only`() {
        val s0 = seed()
        val id = first(s0).id
        val f = clearTicks(fillTicks(fillTicks(s0, id, "2026-12-07"), id, today), id, today)
        assertEquals(listOf(false, false, false, false), ticksOf(f, id, today))
        assertEquals(listOf(true, true, true, true), ticksOf(f, id, "2026-12-07"))
    }

    // N8: one free-text note per identity.
    @Test fun `setNote stores the text and keeps line breaks`() {
        val s = seed(); val id = first(s).id
        assertEquals("I build.\n\nI ship.", first(setNote(s, id, "I build.\n\nI ship.")).note)
    }

    @Test fun `setNote stores a blank note as empty`() {
        val s = seed(); val id = first(s).id
        assertEquals("", first(setNote(setNote(s, id, "x"), id, "  \n ")).note)
    }

    @Test fun `setNote clamps to the note limit`() {
        val s = seed(); val id = first(s).id
        assertEquals(LIMITS.NOTE, first(setNote(s, id, "x".repeat(6000))).note.length)
    }

    @Test fun `setNote on an unknown id changes nothing`() {
        val s = seed()
        assertEquals(s, setNote(s, "nope", "hi"))
    }

    @Test fun `repair clamps a long note`() {
        val s = seed()
        val long = s.copy(identities = s.identities.mapIndexed { k, i -> if (k == 0) i.copy(note = "y".repeat(6000)) else i })
        assertEquals(LIMITS.NOTE, first(tidy(long, mutableListOf())).note.length)
    }
}
