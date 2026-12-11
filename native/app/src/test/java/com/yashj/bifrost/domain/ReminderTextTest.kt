package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReminderTextTest {
    private val now = at(2026, 12, 12, 9)
    private val today = dayKey(now, UTC, 4)
    private val seed = seedAt(now)
    private val home get() = seed.identities.filter { it.onHome && !it.archived }.sortedBy { it.order }
    private fun cards(s: AppState) = todaysCards(planDays(s, today), today)

    @Test fun morningShowsFirstStepAndCard1() {
        val r = reminderText(seed, Slot.Morning, today, UTC)!!
        val step = nextStep(seed, homeTodoArea(seed)!!.id, today)!!
        assertEquals("Next: ${step.text}", r.title)
        assertEquals(cards(seed)[0].text.trim(), r.text)
    }

    @Test fun morningWithoutStepShowsDayN() {
        val s = seed.copy(steps = emptyList())
        assertEquals("Day 0 · open Bifrost", reminderText(s, Slot.Morning, today, UTC)!!.title)
    }

    @Test fun afternoonShowsCard2() {
        val r = reminderText(seed, Slot.Afternoon, today, UTC)!!
        assertEquals("From your Playbook", r.title)
        assertEquals(cards(seed)[1].text.trim(), r.text)
    }

    @Test fun afternoonWithoutCardIsSkipped() {
        val s = seed.copy(cards = emptyList(), dailyPlan = emptyList())
        assertNull(reminderText(s, Slot.Afternoon, today, UTC))
        assertNull(reminderText(s, Slot.Morning, today, UTC)!!.text)
    }

    @Test fun nightBeforeCheckInCountsHomeIdentities() {
        val s = fillTicks(seed, home[0].id, today)
        val r = reminderText(s, Slot.Night, today, UTC)!!
        assertEquals("Tonight's check-in · 1 of ${home.size} done", r.title)
        assertEquals(cards(s)[2].text.trim(), r.text)
    }

    @Test fun nightAfterAllCountedIsPlaybook() {
        val s = home.fold(seed) { acc, i -> fillTicks(acc, i.id, today) }
        assertEquals("From your Playbook", reminderText(s, Slot.Night, today, UTC)!!.title)
    }

    @Test fun noPlanForTodayUsesTheCardsTheAppWillPlan() {
        val s = seed.copy(dailyPlan = emptyList())
        assertTrue(todaysCards(s, today).isEmpty())
        assertEquals(cards(s)[1].text.trim(), reminderText(s, Slot.Afternoon, today, UTC)!!.text)
    }

    @Test fun streakRuleAppliesToCheckedIn() {
        var s = seed.copy(settings = seed.settings.copy(streakMinTicks = 3))
        s = toggleTick(toggleTick(s, home[0].id, 0, today), home[0].id, 1, today)
        assertEquals(0 to home.size, checkedIn(s, today))
        s = toggleTick(s, home[0].id, 2, today)
        assertEquals(1 to home.size, checkedIn(s, today))
    }
}
