package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of src/domain/areas.test.ts: the step logic of one area (TECH-DESIGN §8.1).
class AreasTest {
    private val today = "2026-12-08"
    private val yesterday = addDays(today, -1)
    private val a = "area-a"
    private var n = 0
    private fun step(text: String, order: Int, doneOn: String? = null, activeFrom: String? = null, origin: StepOrigin? = null, areaId: String = a) =
        Step("s${n++}", areaId, text, order.toDouble(), doneOn, origin, activeFrom)
    private fun state(steps: List<Step>) = seedAt(at(2026, 12, 8, 10)).let { it.copy(steps = steps + step("other area", -5, areaId = "area-b")) }
    private fun texts(xs: List<Step>) = xs.map { it.text }
    private fun mine(s: AppState) = s.steps.filter { it.areaId == a }

    @Test fun `next is lowest open active order`() {
        val s = state(listOf(step("c", 3), step("a", 1, doneOn = today), step("b", 2), step("note", 0, activeFrom = addDays(today, 1), origin = StepOrigin.LeftNote)))
        assertEquals("b", nextStep(s, a, today)?.text)
    }

    @Test fun `today has at most 3 open, plus the steps done today`() {
        val s = state(listOf(step("d1", 0, doneOn = today), step("a", 1), step("b", 2), step("c", 3), step("d", 4)))
        assertEquals(listOf("d1", "a", "b", "c"), texts(todaySteps(s, a, today)))
        assertEquals(Progress(1, 4), progress(s, a, today))
    }

    @Test fun `later holds the rest, inactive left notes included`() {
        val note = step("note", -1, activeFrom = addDays(today, 1), origin = StepOrigin.LeftNote)
        val s = state(listOf(step("a", 1), step("b", 2), step("c", 3), step("d", 4), note))
        assertEquals(listOf("note", "d"), texts(laterSteps(s, a, today)))
    }

    @Test fun `all done - no next, progress is full`() {
        val s = state(listOf(step("a", 1, doneOn = today), step("b", 2, doneOn = today)))
        assertNull(nextStep(s, a, today))
        assertEquals(Progress(2, 2), progress(s, a, today))
    }

    @Test fun `done yesterday is hidden from today and later, but still stored`() {
        val s = state(listOf(step("old", 0, doneOn = yesterday), step("a", 1)))
        assertEquals(listOf("a"), texts(todaySteps(s, a, today)))
        assertEquals(emptyList(), texts(laterSteps(s, a, today)))
        assertTrue("old" in texts(mine(s)))
    }

    @Test fun `markDone moves next forward`() {
        val s = state(listOf(step("a", 1), step("b", 2)))
        val after = markDone(s, nextStep(s, a, today)!!.id, today)
        assertEquals("b", nextStep(after, a, today)?.text)
        assertEquals(today, mine(after).first { it.text == "a" }.doneOn)
    }

    @Test fun `toggleStep flips open and done today only`() {
        val s = state(listOf(step("a", 1), step("old", 0, doneOn = yesterday)))
        val id = mine(s).first { it.text == "a" }.id
        val once = toggleStep(s, id, today)
        assertEquals(today, mine(once).first { it.id == id }.doneOn)
        assertNull(mine(toggleStep(once, id, today)).first { it.id == id }.doneOn)
        assertSame(s, toggleStep(s, mine(s).first { it.text == "old" }.id, today))
    }

    @Test fun `leaveNote is not next today, is next tomorrow, from past you`() {
        val s = leaveNote(state(listOf(step("a", 1), step("b", 2))), a, "start with b", today)
        assertEquals("a", nextStep(s, a, today)?.text)
        val note = nextStep(s, a, addDays(today, 1))!!
        assertEquals("start with b", note.text)
        assertEquals(StepOrigin.LeftNote, note.origin)
        assertEquals(addDays(today, 1), note.activeFrom)
    }

    @Test fun `two notes keep write order, both before the other steps`() {
        var s = state(listOf(step("a", 1)))
        s = leaveNote(s, a, "first", today)
        s = leaveNote(s, a, "second", today)
        assertEquals(listOf("first", "second", "a"), texts(todaySteps(s, a, addDays(today, 1))))
    }

    @Test fun `addStep end vs top`() {
        var s = state(listOf(step("a", 1), step("b", 2)))
        s = addStep(s, a, "last", today, top = false)
        s = addStep(s, a, "first", today, top = true)
        assertEquals(listOf("first", "a", "b"), texts(todaySteps(s, a, today)))
        assertEquals(listOf("last"), texts(laterSteps(s, a, today)))
    }

    @Test fun `blank text adds nothing, text is trimmed and clamped to 100`() {
        val s = state(listOf(step("a", 1)))
        assertSame(s, addStep(s, a, "   ", today, top = false))
        assertEquals("x".repeat(100), mine(addStep(s, a, "  ${"x".repeat(130)}  ", today, top = false)).last().text)
        assertEquals(100, mine(leaveNote(s, a, "y".repeat(120), today)).first { it.origin != null }.text.length)
    }

    @Test fun `editStep changes text, clamped, blank keeps the old text`() {
        val s = state(listOf(step("a", 1)))
        val id = mine(s)[0].id
        assertEquals("new", mine(editStep(s, id, "new"))[0].text)
        assertEquals(100, mine(editStep(s, id, "z".repeat(150)))[0].text.length)
        assertSame(s, editStep(s, id, " "))
    }
}
