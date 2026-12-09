package com.yashj.bifrost.domain

// The Playbook's daily plan, port of src/domain/playbook.ts: a few cards a day, every card coming back in turn.

/** Every Playbook card in folder order: a folder's own cards, then its sub-folders' cards, depth first. */
fun playbookCards(s: AppState): List<Card> = topFolders(s, Section.Playbook).flatMap { treeCards(s, it.id) }

/**
 * Keeps days already planned (minus deleted cards), drops past days, and fills each missing day from today on with
 * `settings.dailyCount` cards: never-planned first, then the longest unseen. Picked cards get that day stamped.
 */
fun planDays(s: AppState, today: DayKey, days: Int = 7): AppState {
    val live = s.cards.map { it.id }.toSet()
    val kept = s.dailyPlan.filter { it.day >= today }.map { p -> p.copy(cardIds = p.cardIds.filter { it in live }) }
    val stamp = mutableMapOf<Id, DayKey>()
    val plan = (0 until days).map { i ->
        val day = addDays(today, i)
        kept.find { it.day == day } ?: run {
            // sortedBy is stable: folder and card order holds among equally old cards.
            val picked = playbookCards(s).sortedBy { stamp[it.id] ?: it.lastPlannedOn ?: "" }.take(s.settings.dailyCount)
            for (c in picked) stamp[c.id] = day
            PlanDay(day, picked.map { it.id })
        }
    }
    return s.copy(
        dailyPlan = plan,
        cards = if (stamp.isEmpty()) s.cards else s.cards.map { c -> stamp[c.id]?.let { c.copy(lastPlannedOn = it) } ?: c },
    )
}

/** Today's planned cards, skipping any deleted since. */
fun todaysCards(s: AppState, today: DayKey): List<Card> =
    s.dailyPlan.find { it.day == today }?.cardIds.orEmpty().mapNotNull { id -> s.cards.find { it.id == id } }
