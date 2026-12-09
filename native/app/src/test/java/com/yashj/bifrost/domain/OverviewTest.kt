package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of src/domain/overview.test.ts.
class OverviewTest {
    private val now = at(2026, 12, 8, 10)
    private fun seed() = seedAt(now)
    private fun names(s: AppState) = s.priorities.map { p -> s.areas.first { it.id == p.areaId }.name }
    private fun area(s: AppState, n: String) = s.areas.first { it.name == n }
    private fun notes(s: AppState) = s.folders.first { it.kind == FolderKind.Notes }
    private fun cardsIn(s: AppState, folderId: String) = s.cards.filter { it.folderId == folderId }.sortedBy { it.order }

    @Test fun `move up swaps with previous, no-op at 1`() {
        val s = seed()
        assertEquals(listOf("Study", "Coding", "Gym"), names(s))
        assertEquals(listOf("Study", "Gym", "Coding"), names(movePriorityUp(s, area(s, "Gym").id)))
        assertSame(s, movePriorityUp(s, area(s, "Study").id))
    }

    @Test fun `add appends last, ignores duplicates and archived areas`() {
        val s = seed()
        val friends = area(s, "Friends").id
        val added = addPriority(s, friends, "Call one friend")
        assertEquals(listOf("Study", "Coding", "Gym", "Friends"), names(added))
        assertEquals("Call one friend", added.priorities.last().line)
        assertSame(added, addPriority(added, friends))
        val gone = archiveArea(s, friends)
        assertSame(gone, addPriority(gone, friends))
    }

    @Test fun remove() {
        val s = seed()
        assertEquals(listOf("Study", "Coding"), names(removePriority(s, area(s, "Gym").id)))
    }

    @Test fun `card newest first, trimmed, clamped to 280, blank adds nothing`() {
        val s = seed()
        val f = notes(s).id
        val b = addCard(addCard(s, f, "  First  ", now), f, "x".repeat(300), now)
        val list = cardsIn(b, f)
        assertEquals(280, list[0].text.length)
        assertEquals("First", list[1].text)
        assertSame(s, addCard(s, f, "   ", now))
    }

    @Test fun `edit card text keeps the old text when blank`() {
        val s0 = seed()
        val s = addCard(s0, notes(s0).id, "hello", now)
        val id = s.cards.first { it.text == "hello" }.id
        assertEquals("bye", editCard(s, id, " bye ").cards.first { it.id == id }.text)
        assertEquals("hello", editCard(s, id, "  ").cards.first { it.id == id }.text)
    }

    @Test fun `mainLine is the first non-empty line`() {
        assertEquals("Hello", mainLine("\n  \nHello\nworld"))
        assertEquals("", mainLine(""))
    }

    @Test fun `new folder goes last in its section, built-ins cannot be renamed or removed`() {
        val s = seed()
        val made = addFolder(s, Section.Overview, "  Goals ", "#ff0000")
        val f = made.folders.last()
        assertEquals(listOf(Section.Overview, "Goals", "#ff0000", FolderKind.Cards), listOf(f.section, f.name, f.color, f.kind))
        assertEquals(s.folders.filter { it.section == Section.Overview }.maxOf { it.order } + 1, f.order)
        assertSame(s, addFolder(s, Section.Overview, "  ", "#fff"))
        assertSame(s, editFolder(s, s.folders.first { it.kind == FolderKind.Priorities }.id, FolderPatch(name = "X")))
        assertSame(s, removeFolderWithUndo(s, notes(s).id).first)
        val e = editFolder(made, f.id, FolderPatch(name = "Dreams", color = "#00ff00")).folders.last()
        assertEquals("Dreams" to "#00ff00", e.name to e.color)
    }

    @Test fun `folder undo - 12 cards come back in order, a note added meanwhile survives`() {
        var s = addFolder(seed(), Section.Overview, "Goals", "#ff0000")
        val f = s.folders.last().id
        repeat(12) { s = addCard(s, f, "g$it", now) }
        val before = cardsIn(s, f).map { it.text }
        val (state, undo) = removeFolderWithUndo(s, f)
        assertFalse(state.folders.any { it.id == f })
        assertFalse(state.cards.any { it.folderId == f })
        val back = undo(addCard(state, notes(state).id, "meanwhile", now))
        assertTrue(back.folders.any { it.id == f })
        assertEquals(before, cardsIn(back, f).map { it.text })
        assertTrue(back.cards.any { it.text == "meanwhile" })
    }

    @Test fun `card delete with undo`() {
        val s0 = seed()
        val s = addCard(s0, notes(s0).id, "bye", now)
        val id = s.cards.first { it.text == "bye" }.id
        val (state, undo) = removeCardWithUndo(s, id)
        assertFalse(state.cards.any { it.id == id })
        assertTrue(undo(state).cards.any { it.id == id })
    }
}
