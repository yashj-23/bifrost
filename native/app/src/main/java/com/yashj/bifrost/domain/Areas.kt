package com.yashj.bifrost.domain

import java.time.Instant

// The steps of one area (TECH-DESIGN §8.1), port of src/domain/areas.ts. Pure: every change returns a new AppState,
// and a change that does nothing returns the same instance.
//   NEXT  = the open step that is active (no activeFrom, or activeFrom <= today) with the lowest order.
//   Today = the steps done today, plus up to 3 open active steps, in order.
//   Later = every other open step, inactive left notes included. Steps done on earlier days are kept but not shown.

private const val TODAY_MAX = 3
private const val KEYWORDS_MAX = 10

data class Progress(val done: Int, val total: Int)

private fun Step.isOpen() = doneOn == null
private fun Step.isActive(today: DayKey) = activeFrom == null || activeFrom <= today
private fun stepsOf(s: AppState, areaId: Id) = s.steps.filter { it.areaId == areaId }.sortedBy { it.order }
private fun openActive(s: AppState, areaId: Id, today: DayKey) = stepsOf(s, areaId).filter { it.isOpen() && it.isActive(today) }

/** Trimmed and clamped to `max`; null when nothing is left. */
internal fun cleanText(text: String, max: Int): String? = clampText(text.trim(), max).text.ifEmpty { null }

private fun mapStep(s: AppState, id: Id, f: (Step) -> Step) = s.copy(steps = s.steps.map { if (it.id == id) f(it) else it })

fun nextStep(s: AppState, areaId: Id, today: DayKey): Step? = openActive(s, areaId, today).firstOrNull()

fun todaySteps(s: AppState, areaId: Id, today: DayKey): List<Step> {
    val open = openActive(s, areaId, today).take(TODAY_MAX).map { it.id }.toSet()
    return stepsOf(s, areaId).filter { it.doneOn == today || it.id in open }
}

fun laterSteps(s: AppState, areaId: Id, today: DayKey): List<Step> {
    val shown = todaySteps(s, areaId, today).map { it.id }.toSet()
    return stepsOf(s, areaId).filter { it.isOpen() && it.id !in shown }
}

fun progress(s: AppState, areaId: Id, today: DayKey): Progress {
    val list = todaySteps(s, areaId, today)
    return Progress(list.count { it.doneOn == today }, list.size)
}

fun markDone(s: AppState, stepId: Id, today: DayKey): AppState {
    val x = s.steps.find { it.id == stepId }
    return if (x != null && x.isOpen()) mapStep(s, stepId) { it.copy(doneOn = today) } else s
}

/** Open ↔ done today. A step done on another day is left alone. */
fun toggleStep(s: AppState, stepId: Id, today: DayKey): AppState {
    val x = s.steps.find { it.id == stepId } ?: return s
    return when {
        x.isOpen() -> mapStep(s, stepId) { it.copy(doneOn = today) }
        x.doneOn == today -> mapStep(s, stepId) { it.copy(doneOn = null) }
        else -> s
    }
}

private fun insert(s: AppState, areaId: Id, text: String, order: Double, origin: StepOrigin? = null, activeFrom: DayKey? = null) =
    s.copy(steps = s.steps + Step(newId(), areaId, text, order, null, origin, activeFrom))

fun addStep(s: AppState, areaId: Id, text: String, @Suppress("UNUSED_PARAMETER") today: DayKey, top: Boolean): AppState {
    val t = cleanText(text, LIMITS.LINE) ?: return s
    val orders = stepsOf(s, areaId).map { it.order }
    val order = when {
        orders.isEmpty() -> 0.0
        top -> orders.min() - 1
        else -> orders.max() + 1
    }
    return insert(s, areaId, t, order)
}

/** "Leave a next step for future you": active from tomorrow, ahead of every step except earlier notes. */
fun leaveNote(s: AppState, areaId: Id, text: String, today: DayKey): AppState {
    val t = cleanText(text, LIMITS.LINE) ?: return s
    val all = stepsOf(s, areaId)
    val notes = all.filter { it.isOpen() && it.origin == StepOrigin.LeftNote && it.activeFrom != null && it.activeFrom > today }
    val order = if (notes.isEmpty()) {
        if (all.isEmpty()) 0.0 else all[0].order - 1
    } else {
        val last = notes.last().order
        val after = all.firstOrNull { it.order > last && it !in notes }
        if (after != null) (last + after.order) / 2 else last + 1
    }
    return insert(s, areaId, t, order, StepOrigin.LeftNote, addDays(today, 1))
}

fun editStep(s: AppState, stepId: Id, text: String): AppState {
    val t = cleanText(text, LIMITS.LINE) ?: return s
    return mapStep(s, stepId) { it.copy(text = t) }
}

// ---- Areas: order and management ----

/** 1-based priority rank, or null when the area is not ranked. */
fun rankOf(s: AppState, areaId: Id): Int? = s.priorities.indexOfFirst { it.areaId == areaId }.takeIf { it >= 0 }?.plus(1)

/** Live areas: ranked by priority, then the rest in their saved order (sortedBy is stable). */
fun orderedAreas(s: AppState): List<Area> = s.areas.filter { !it.archived }.sortedBy { rankOf(s, it.id) ?: Int.MAX_VALUE }

/** The area the Home To-do card shows: priority #1, else the first area. */
fun homeTodoArea(s: AppState): Area? = orderedAreas(s).firstOrNull()

fun addArea(s: AppState, name: String, color: String?, now: Instant): AppState {
    val n = cleanText(name, LIMITS.NAME) ?: return s
    return s.copy(areas = s.areas + Area(newId(), n, color ?: nextColor(s), "star", emptyList(), false, iso(now)))
}

data class AreaPatch(val name: String? = null, val color: String? = null, val icon: String? = null, val keywords: List<String>? = null)

fun editArea(s: AppState, id: Id, patch: AreaPatch): AppState {
    val name = patch.name?.let { cleanText(it, LIMITS.NAME) }
    val keywords = patch.keywords?.mapNotNull { clampText(it.trim().lowercase(), LIMITS.NAME).text.ifEmpty { null } }?.distinct()?.take(KEYWORDS_MAX)
    return s.copy(areas = s.areas.map { a ->
        if (a.id != id) a
        else a.copy(name = name ?: a.name, color = patch.color ?: a.color, icon = patch.icon ?: a.icon, keywords = keywords ?: a.keywords)
    })
}

/** Hides the area everywhere; its steps stay stored. Its priority goes, and cards stop being pinned to it. */
fun archiveArea(s: AppState, id: Id): AppState = s.copy(
    areas = s.areas.map { if (it.id == id) it.copy(archived = true) else it },
    priorities = s.priorities.filter { it.areaId != id },
    cards = s.cards.map { c ->
        val p = c.pinAreaIds
        if (p is PinAreas.Some && id in p.ids) c.copy(pinAreaIds = PinAreas.Some(p.ids - id)) else c
    },
)
