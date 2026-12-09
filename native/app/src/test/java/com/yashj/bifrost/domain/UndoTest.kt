package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

// Port of src/domain/undo.test.ts.
class UndoTest {
    private val today = "2026-12-07"
    private fun seed() = seedAt(at(2026, 12, 7, 9))
    private fun tick(s: AppState, id: String) = s.copy(checkins = s.checkins + (id to mapOf(today to listOf(true, false, false, false))))

    @Test fun `undo restores at the same index`() {
        val s = seed()
        val b = s.steps[1]
        val (state, undo) = removeWithUndo(s, UndoKey.Steps, b.id)
        assertEquals(s.steps.size - 1, state.steps.size)
        assertFalse(state.steps.any { it.id == b.id })
        val back = undo(state)
        assertEquals(s.steps, back.steps)
        assertEquals(b, back.steps[1])
        val (cs, cu) = removeWithUndo(s, UndoKey.Cards, s.cards[2].id)
        assertEquals(s.cards, cu(cs).cards)
        val item = s.dump[0]
        val (ds, du) = removeWithUndo(s, UndoKey.Dump, item.id)
        assertFalse(ds.dump.any { it.id == item.id })
        assertEquals(s.dump, du(ds).dump)
    }

    @Test fun `undo keeps changes made after the delete`() {
        val s = seed()
        val identity = s.identities[0]
        val (state, undo) = removeWithUndo(s, UndoKey.Steps, s.steps[1].id)
        val back = undo(tick(state, identity.id))
        assertEquals(s.steps, back.steps)
        assertEquals(listOf(true, false, false, false), back.checkins[identity.id]?.get(today))
    }

    @Test fun `undo twice is harmless`() {
        val s = seed()
        val b = s.steps[1]
        val (state, undo) = removeWithUndo(s, UndoKey.Steps, b.id)
        val once = undo(state)
        val twice = undo(once)
        assertEquals(s.steps, twice.steps)
        assertEquals(1, twice.steps.count { it.id == b.id })
        assertSame(once, twice)
    }

    @Test fun `undo after the list shrank clamps the index`() {
        val s = seed()
        val last = s.steps.last()
        val (state, undo) = removeWithUndo(s, UndoKey.Steps, last.id)
        val back = undo(state.copy(steps = state.steps.take(2)))
        assertEquals(3, back.steps.size)
        assertEquals(last, back.steps[2])
        assertEquals(s.steps.take(2), back.steps.take(2))
    }

    @Test fun `removing a missing id changes nothing and undo is a no-op`() {
        val s = seed()
        val (state, undo) = removeWithUndo(s, UndoKey.Steps, "nope")
        assertSame(s, state)
        assertSame(state, undo(state))
    }

    @Test fun `does not mutate the input state`() {
        val s = seed()
        val before = s.copy()
        val (state, undo) = removeWithUndo(s, UndoKey.Steps, s.steps[0].id)
        undo(state)
        assertEquals(before, s)
    }
}
