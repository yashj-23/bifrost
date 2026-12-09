package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of src/domain/playbook.test.ts: the Playbook's 7-day daily plan.
class PlaybookTest {
    private val now = at(2026, 12, 8, 10)
    private val today = "2026-12-08"

    /** The seed with its Playbook replaced by `n` cards c0..c(n-1) in one folder. */
    private fun withCards(n: Int, count: Int = 3): AppState {
        val s = seedAt(now)
        val folder = s.folders.first { it.section == Section.Playbook }
        val cards = List(n) { Card("c$it", folder.id, "c$it", null, PinAreas.Some(emptyList()), null, null, it.toDouble(), iso(now)) }
        val notes = s.cards.filter { c -> s.folders.first { it.id == c.folderId }.section == Section.Overview }
        return s.copy(cards = notes + cards, dailyPlan = emptyList(), settings = s.settings.copy(dailyCount = count))
    }
    private fun day(s: AppState, d: String) = s.dailyPlan.find { it.day == d }?.cardIds

    @Test fun `playbook cards - folder order, then card order, overview cards left out`() {
        val texts = playbookCards(seedAt(now)).map { it.text }
        assertEquals("Work at the desk, never on the bed.", texts[0])
        assertFalse("My best study time is 7 to 9 am." in texts)
    }

    @Test fun `plans 7 days with dailyCount cards each, stamping them`() {
        val s = planDays(withCards(30), today)
        assertEquals(List(7) { addDays(today, it) }, s.dailyPlan.map { it.day })
        assertTrue(s.dailyPlan.all { it.cardIds.size == 3 })
        assertEquals(listOf("c0", "c1", "c2"), day(s, today))
        assertEquals(today, s.cards.first { it.id == "c0" }.lastPlannedOn)
    }

    @Test fun `never-planned first, then the oldest planned`() {
        val base = withCards(5, 2)
        val s0 = base.copy(cards = base.cards.map {
            when (it.id) { "c0" -> it.copy(lastPlannedOn = "2026-12-01"); "c1" -> it.copy(lastPlannedOn = "2026-11-01"); else -> it }
        })
        val s = planDays(s0, today, 1)
        assertEquals(listOf("c2", "c3"), day(s, today))
        assertEquals(listOf("c4", "c1"), day(planDays(s, today, 2), addDays(today, 1)))
    }

    @Test fun `running it twice keeps planned days`() {
        val once = planDays(withCards(30), today)
        assertEquals(once, planDays(once, today))
    }

    @Test fun `prunes past days and plans the new one`() {
        val s = planDays(withCards(30), today)
        val tomorrow = planDays(s, addDays(today, 1))
        assertEquals(addDays(today, 1), tomorrow.dailyPlan[0].day)
        assertEquals(day(s, addDays(today, 1)), day(tomorrow, addDays(today, 1)))
        assertEquals(7, tomorrow.dailyPlan.size)
    }

    @Test fun `every card comes back - 9 cards, 3 a day, 3 days`() {
        assertEquals(List(9) { "c$it" }.sorted(), planDays(withCards(9), today, 3).dailyPlan.flatMap { it.cardIds }.sorted())
    }

    @Test fun `few cards - 1 card fills each day with itself, 0 cards gives empty days`() {
        assertTrue(planDays(withCards(1), today).dailyPlan.all { it.cardIds.size == 1 })
        val none = planDays(withCards(0), today)
        assertTrue(none.dailyPlan.all { it.cardIds.isEmpty() })
        assertEquals(emptyList(), todaysCards(none, today))
    }

    @Test fun `a deleted planned card is skipped, and its day isn't refilled`() {
        val s = planDays(withCards(30), today)
        val gone = s.copy(cards = s.cards.filter { it.id != "c1" })
        assertEquals(listOf("c0", "c2"), todaysCards(gone, today).map { it.id })
        assertEquals(listOf("c0", "c2"), day(planDays(gone, today), today))
    }
}
