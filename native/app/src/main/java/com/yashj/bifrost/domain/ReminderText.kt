package com.yashj.bifrost.domain

import java.time.ZoneId

// N9: what each of the three reminders says. Each carries one of today's 3 Playbook cards. The plan is worked out in
// memory when the app wasn't opened today, the same plan the app will save when it opens.

data class ReminderText(val title: String, val text: String?)

/** The Home identities (live, on Home, by order, up to 4). */
fun homeIdentities(s: AppState): List<Identity> = s.identities.filter { it.onHome && !it.archived }.sortedBy { it.order }.take(4)

/** True when the identity's ticks today meet the streak rule. */
fun countedToday(s: AppState, id: Id, today: DayKey): Boolean = ticksOf(s, id, today).count { it } >= s.settings.streakMinTicks

/** (Home identities counted today, Home identities). */
fun checkedIn(s: AppState, today: DayKey): Pair<Int, Int> =
    homeIdentities(s).let { h -> h.count { countedToday(s, it.id, today) } to h.size }

/** The reminder for `slot`, or null when there is nothing to say (the afternoon one with no card). */
fun reminderText(s: AppState, slot: Slot, today: DayKey, zone: ZoneId): ReminderText? {
    val card = todaysCards(planDays(s, today), today).getOrNull(slot.ordinal)?.text?.trim()?.takeIf { it.isNotEmpty() }
    return when (slot) {
        Slot.Morning -> {
            val step = homeTodoArea(s)?.let { nextStep(s, it.id, today) }
            ReminderText(if (step != null) "Next: ${step.text}" else "Day ${homeDayN(s, today, zone)} · open Bifrost", card)
        }
        Slot.Afternoon -> card?.let { ReminderText(PLAYBOOK_TITLE, it) }
        Slot.Night -> {
            val (counted, n) = checkedIn(s, today)
            when {
                n > 0 && counted < n -> ReminderText("Tonight's check-in · $counted of $n done", card)
                card != null -> ReminderText(PLAYBOOK_TITLE, card)
                else -> null
            }
        }
    }
}

private const val PLAYBOOK_TITLE = "From your Playbook"
