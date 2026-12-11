package com.yashj.bifrost.domain

import java.time.ZoneId

// N9: what the W1 home-screen widget shows: Home's "Day N", a dot per Home identity (filled once it counts today),
// and one line nudging tonight's check-in.

data class WidgetDot(val color: String, val counted: Boolean)

data class WidgetModel(val dayN: Int, val dots: List<WidgetDot>, val done: Boolean, val line: String)

fun widgetModel(s: AppState, today: DayKey, zone: ZoneId): WidgetModel {
    val dots = homeIdentities(s).map { WidgetDot(it.color, countedToday(s, it.id, today)) }
    val done = dots.isNotEmpty() && dots.all { it.counted }
    val line = when { dots.isEmpty() -> "Open Bifrost"; done -> "Done today ✓"; else -> "Check in tonight" }
    return WidgetModel(homeDayN(s, today, zone), dots, done, line)
}
