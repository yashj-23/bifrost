package com.yashj.bifrost.screens.home

import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.Area
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.DayLevel
import com.yashj.bifrost.domain.Identity
import com.yashj.bifrost.domain.Step
import com.yashj.bifrost.domain.Ticks
import com.yashj.bifrost.domain.homeDayN
import com.yashj.bifrost.domain.homeTodoArea
import com.yashj.bifrost.domain.identityDays
import com.yashj.bifrost.domain.mainLine
import com.yashj.bifrost.domain.nextStep
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.domain.playbookCards
import com.yashj.bifrost.domain.progress
import com.yashj.bifrost.domain.streakStats
import com.yashj.bifrost.domain.ticksOf
import com.yashj.bifrost.domain.todaysCards
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

// What Home shows (web Home.tsx + selectors.ts), worked out once per change of the document, not per frame.

private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

/** "Sunday, 6 December" for a day key. */
fun dateLine(day: DayKey): String {
    val d = LocalDate.parse(day)
    return "${d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}, ${d.dayOfMonth} ${MONTHS[d.monthValue - 1]}"
}

/** The line under an area: its next step, or what to do when there is none (web nextLine). */
fun nextLine(next: Step?, total: Int): String = next?.text ?: if (total > 0) "All done for today" else "Write your first step below"

data class RingItem(val identity: Identity, val ticks: Ticks)
data class AreaBox(val area: Area, val done: Int, val total: Int)
data class Grid(val identity: Identity, val days: List<DayLevel>)

data class HomeModel(
    val date: String,
    /** The Home identities (at most 4): the Overview dots and the Streaks grids. */
    val home: List<Identity>,
    /** The Identity card's row: the Home ones first, then every other live one. */
    val row: List<RingItem>,
    val dayN: Int,
    val todoLine: String,
    val boxes: List<AreaBox>,
    val grids: List<Grid>,
    val minTicks: Int,
    /** "N of last 35 days" for the first Home identity. */
    val counted: Int,
    val reminder: String,
)

fun homeModel(s: AppState, today: DayKey, zone: ZoneId): HomeModel {
    val home = s.identities.filter { it.onHome && !it.archived }.sortedBy { it.order }.take(4)
    val rest = s.identities.filter { !it.archived && it !in home }.sortedBy { it.order }
    val area = homeTodoArea(s)
    val todoLine = if (area == null) "Write your first step" else nextLine(nextStep(s, area.id, today), progress(s, area.id, today).total)
    val min = s.settings.streakMinTicks
    // Today's planned card; before the first plan (or with an empty plan) the first card of the Playbook.
    val card = todaysCards(s, today).firstOrNull() ?: playbookCards(s).firstOrNull()
    return HomeModel(
        date = dateLine(today),
        home = home,
        row = (home + rest).map { RingItem(it, ticksOf(s, it.id, today)) },
        dayN = homeDayN(s, today, zone),
        todoLine = todoLine,
        boxes = orderedAreas(s).map { a -> progress(s, a.id, today).let { AreaBox(a, it.done, it.total) } },
        grids = home.map { Grid(it, identityDays(s, it.id, today, zone, 28)) },
        minTicks = min,
        counted = home.firstOrNull()?.let { streakStats(identityDays(s, it.id, today, zone, 35), min, today).counted } ?: 0,
        reminder = card?.let { mainLine(it.text) } ?: "Add your first card",
    )
}
