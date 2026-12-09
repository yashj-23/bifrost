package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame

// Port of src/domain/dump.test.ts: the brain dump and Sort it.
class DumpTest {
    private val now = at(2026, 12, 8, 10)
    private val today = "2026-12-08"
    private fun seed() = seedAt(now)
    private fun area(s: AppState, name: String) = s.areas.first { it.name == name }

    @Test fun `type colours`() = assertEquals(
        mapOf(DumpType.Task to "#3B82F6", DumpType.Idea to "#FACC15", DumpType.Worry to "#F472B6", DumpType.Note to "#A78BFA", DumpType.Question to "#34D399"),
        DUMP_COLORS,
    )

    @Test fun `add puts newest first, trimmed, typed, blank adds nothing`() {
        val s = seed()
        val after = addDump(s, "  call mum  ", DumpType.Task, now)
        with(after.dump[0]) { assertEquals("call mum", text); assertEquals(DumpType.Task, type); assertEquals(iso(now), createdAt) }
        assertEquals(s.dump.size + 1, after.dump.size)
        assertSame(s, addDump(s, "   ", DumpType.Idea, now))
        assertEquals(100, addDump(s, "q".repeat(150), DumpType.Idea, now).dump[0].text.length)
    }

    @Test fun `suggestArea matches whole words, case-insensitive`() {
        val areas = seed().areas
        assertEquals("Study", suggestArea("solve PYQ 2023", areas)?.name)
        assertNull(suggestArea("Recode the page", areas))
        assertEquals("Coding", suggestArea("fix the BUG, now", areas)?.name)
    }

    @Test fun `suggestArea ties go to the first area in the order given`() {
        val s = seed()
        val both = listOf(area(s, "Coding").copy(keywords = listOf("plan")), area(s, "Study").copy(keywords = listOf("plan")))
        assertEquals("Coding", suggestArea("plan it", both)?.name)
    }

    @Test fun `no keywords gives null, odd characters in keywords are safe`() {
        val s = seed()
        assertNull(suggestArea("study the chapter", s.areas.map { it.copy(keywords = emptyList()) }))
        assertEquals("Coding", suggestArea("c++ notes", listOf(area(s, "Coding").copy(keywords = listOf("c++"))))?.name)
        assertNull(suggestArea("a ++ b", listOf(area(s, "Coding").copy(keywords = listOf("++", ".*")))))
        assertEquals("Coding", suggestArea("learn c++ today", listOf(area(s, "Coding").copy(keywords = listOf("c"))))?.name)
    }

    @Test fun `suggestArea works in other scripts`() {
        val s = seed()
        assertEquals("Study", suggestArea("आज पढ़ाई करनी है", listOf(area(s, "Study").copy(keywords = listOf("पढ़ाई"))))?.name)
    }

    @Test fun `sort to area - a new step at the end of its Later, the item removed`() {
        val s0 = addDump(seed(), "solve PYQ 2023", DumpType.Task, now)
        val item = s0.dump[0]
        val study = area(s0, "Study")
        val s = sortItem(s0, item.id, SortTarget.Area(study.id), today)
        assertEquals("solve PYQ 2023", laterSteps(s, study.id, today).last().text)
        assertFalse(s.dump.any { it.id == item.id })
    }

    @Test fun `sort to notes - a card in the Notes folder with no identity`() {
        val s0 = seed()
        val item = s0.dump[0]
        val s = sortItem(s0, item.id, SortTarget.Notes, today)
        val notes = s.folders.first { it.kind == FolderKind.Notes }
        val card = s.cards.filter { it.folderId == notes.id }.last()
        assertEquals(item.text, card.text); assertNull(card.identityId); assertEquals(PinAreas.Some(emptyList()), card.pinAreaIds)
        assertFalse(s.dump.any { it.id == item.id })
    }

    @Test fun `bin removes the item, keep leaves it, an unknown item changes nothing`() {
        val s0 = seed()
        val item = s0.dump[0]
        assertFalse(sortItem(s0, item.id, SortTarget.Bin, today).dump.any { it.id == item.id })
        assertSame(s0, sortItem(s0, item.id, SortTarget.Keep, today))
        assertSame(s0, sortItem(s0, "nope", SortTarget.Bin, today))
    }
}
