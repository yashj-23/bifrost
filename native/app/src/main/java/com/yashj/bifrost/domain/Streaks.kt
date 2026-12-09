package com.yashj.bifrost.domain

import java.time.Instant
import java.time.ZoneId

// Streak maths (TECH-DESIGN §8.2), port of src/domain/streaks.ts. Pure.
//   A day's level: an identity = its number of ticks (0–4); a routine = 4 if ticked, else 0.
//   A day counts when level >= streakMinTicks. Days before the creation day never count and never break a run;
//   neither do a routine's days off (inactive).
//   Current streak = the run ending today, or the run ending yesterday while today doesn't count yet.
// `zone` turns a creation time into its day; it is passed in, never read here.

data class DayLevel(val day: DayKey, val level: Int, val active: Boolean, val beforeStart: Boolean)

data class StreakStats(val current: Int, val best: Int, val blooms: Int, val counted: Int, val activeDays: Int)

data class RuleChange(val id: Id, val name: String, val from: Int, val to: Int)

private fun startDay(s: AppState, createdAt: String, zone: ZoneId) = dayKey(Instant.parse(createdAt), zone, s.settings.dayStartHour)

private fun identityDay(s: AppState, id: Id, start: DayKey, day: DayKey): DayLevel {
    val before = day < start
    return DayLevel(day, if (before) 0 else ticksOf(s, id, day).count { it }, true, before)
}

private fun routineDay(days: List<Int>, log: Set<DayKey>, start: DayKey, day: DayKey): DayLevel {
    val before = day < start
    return DayLevel(day, if (!before && day in log) 4 else 0, weekday(day) in days, before)
}

/** Every day from `start` to `today` (just today if `start` is later). */
private fun span(start: DayKey, today: DayKey) = lastNDays(today, maxOf(0, daysBetween(start, today)) + 1)

fun identityDays(s: AppState, id: Id, today: DayKey, zone: ZoneId, n: Int = 31): List<DayLevel> {
    val i = s.identities.find { it.id == id } ?: return emptyList()
    val start = startDay(s, i.createdAt, zone)
    return lastNDays(today, n).map { identityDay(s, id, start, it) }
}

/** Full history, from the creation day to today. */
fun allIdentityDays(s: AppState, id: Id, today: DayKey, zone: ZoneId): List<DayLevel> {
    val i = s.identities.find { it.id == id } ?: return emptyList()
    val start = startDay(s, i.createdAt, zone)
    return span(start, today).map { identityDay(s, id, start, it) }
}

fun routineDays(s: AppState, id: Id, today: DayKey, zone: ZoneId, n: Int = 31): List<DayLevel> {
    val r = s.routines.find { it.id == id } ?: return emptyList()
    val start = startDay(s, r.createdAt, zone)
    val log = s.routineLog[id].orEmpty().toSet()
    return lastNDays(today, n).map { routineDay(r.days, log, start, it) }
}

fun allRoutineDays(s: AppState, id: Id, today: DayKey, zone: ZoneId): List<DayLevel> {
    val r = s.routines.find { it.id == id } ?: return emptyList()
    val start = startDay(s, r.createdAt, zone)
    val log = s.routineLog[id].orEmpty().toSet()
    return span(start, today).map { routineDay(r.days, log, start, it) }
}

fun streakStats(levels: List<DayLevel>, minTicks: Int, today: DayKey): StreakStats {
    val live = levels.filter { it.active && !it.beforeStart && it.day <= today }
    val counts = live.map { it.level >= minTicks }
    var best = 0
    var run = 0
    for (c in counts) { run = if (c) run + 1 else 0; best = maxOf(best, run) }
    var end = counts.lastIndex
    // Today that doesn't count yet doesn't break the run that ended yesterday.
    if (end >= 0 && live[end].day == today && !counts[end]) end--
    var current = 0
    while (end >= 0 && counts[end]) { current++; end-- }
    return StreakStats(current, best, live.count { it.level == 4 }, counts.count { it }, live.size)
}

/** How many of the last `n` days had each tick: [Thought, Choice, Behavior, Feeling]. */
fun perTickCounts(s: AppState, id: Id, today: DayKey, zone: ZoneId, n: Int = 31): List<Int> {
    val out = IntArray(4)
    for (d in identityDays(s, id, today, zone, n)) {
        if (d.beforeStart) continue
        ticksOf(s, id, d.day).forEachIndexed { k, on -> if (on) out[k]++ }
    }
    return out.toList()
}

/** "Day N" on Home: the longest current streak among the Home identities, 0 if none. */
fun homeDayN(s: AppState, today: DayKey, zone: ZoneId): Int = s.identities.filter { it.onHome && !it.archived }
    .maxOfOrNull { streakStats(allIdentityDays(s, it.id, today, zone), s.settings.streakMinTicks, today).current } ?: 0

/** The current streaks of live identities that would change if the rule became `newMin`. */
fun previewRuleChange(s: AppState, newMin: Int, today: DayKey, zone: ZoneId): List<RuleChange> =
    s.identities.filter { !it.archived }.sortedBy { it.order }.map { i ->
        val all = allIdentityDays(s, i.id, today, zone)
        RuleChange(i.id, i.name, streakStats(all, s.settings.streakMinTicks, today).current, streakStats(all, newMin, today).current)
    }.filter { it.from != it.to }
