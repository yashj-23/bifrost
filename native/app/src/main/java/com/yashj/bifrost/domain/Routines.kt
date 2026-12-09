package com.yashj.bifrost.domain

import java.time.Instant

// Daily routines (TECH-DESIGN §3.1), port of src/domain/routines.ts. A routine is ticked per day in
// routineLog[id] (sorted, unique day keys), so it resets by itself each morning. `days` are its weekdays (0 = Sunday).

private val EVERY_DAY = (0..6).toList()

fun activeToday(r: Routine, today: DayKey): Boolean = !r.archived && weekday(today) in r.days

fun routinesForToday(s: AppState, today: DayKey): List<Routine> = s.routines.filter { activeToday(it, today) }.sortedBy { it.order }

fun isTicked(s: AppState, routineId: Id, day: DayKey): Boolean = s.routineLog[routineId]?.contains(day) ?: false

fun toggleRoutine(s: AppState, routineId: Id, today: DayKey): AppState {
    val log = (s.routineLog[routineId] ?: emptyList()).toSortedSet()
    if (!log.remove(today)) log += today
    return s.copy(routineLog = s.routineLog + (routineId to log.toList()))
}

fun routineProgress(s: AppState, today: DayKey): Progress {
    val list = routinesForToday(s, today)
    return Progress(list.count { isTicked(s, it.id, today) }, list.size)
}

private fun cleanDays(days: List<Int>) = days.filter { it in 0..6 }.distinct().sorted()

fun addRoutine(s: AppState, name: String, color: String?, now: Instant, days: List<Int> = EVERY_DAY): AppState {
    val n = cleanText(name, LIMITS.NAME) ?: return s
    val order = (s.routines.maxOfOrNull { it.order } ?: -1.0) + 1
    return s.copy(routines = s.routines + Routine(newId(), n, color ?: nextColor(s), cleanDays(days), order, false, iso(now)))
}

data class RoutinePatch(val name: String? = null, val color: String? = null, val days: List<Int>? = null)

fun editRoutine(s: AppState, id: Id, patch: RoutinePatch): AppState {
    val name = patch.name?.let { cleanText(it, LIMITS.NAME) }
    return s.copy(routines = s.routines.map { r ->
        if (r.id != id) r else r.copy(name = name ?: r.name, color = patch.color ?: r.color, days = patch.days?.let(::cleanDays) ?: r.days)
    })
}

fun archiveRoutine(s: AppState, id: Id): AppState = s.copy(routines = s.routines.map { if (it.id == id) it.copy(archived = true) else it })
