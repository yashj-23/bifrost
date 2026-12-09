package com.yashj.bifrost.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// Day keys are 'YYYY-MM-DD' calendar dates. All maths runs on LocalDate, which has no DST, so a 23- or 25-hour
// local day never shifts a key. Port of src/domain/dates.ts; the zone is passed in, never read here.

/** The local calendar day of `at` in `zone`; hours before `dayStartHour` still belong to the day before. */
fun dayKey(at: Instant, zone: ZoneId, dayStartHour: Int): DayKey {
    val local = at.atZone(zone)
    val day = local.toLocalDate()
    return (if (local.hour < dayStartHour) day.minusDays(1) else day).toString()
}

fun addDays(day: DayKey, n: Int): DayKey = LocalDate.parse(day).plusDays(n.toLong()).toString()

/** b - a, in whole days. */
fun daysBetween(a: DayKey, b: DayKey): Int = ChronoUnit.DAYS.between(LocalDate.parse(a), LocalDate.parse(b)).toInt()

/** 0 = Sunday, as in JS. */
fun weekday(day: DayKey): Int = LocalDate.parse(day).dayOfWeek.let { if (it == DayOfWeek.SUNDAY) 0 else it.value }

/** Oldest first, ends with today. */
fun lastNDays(today: DayKey, n: Int): List<DayKey> = List(n.coerceAtLeast(0)) { i -> addDays(today, i - n + 1) }

data class Cell(val day: DayKey, val weekday: Int)

/** The last `n` days (oldest first, ending today), each with its weekday, for the calendar grids. */
fun monthCells(today: DayKey, n: Int = 31): List<Cell> = lastNDays(today, n).map { Cell(it, weekday(it)) }

private val ISO = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(java.time.ZoneOffset.UTC)

/** Like JS `toISOString()`: UTC, always 3 digits of milliseconds. */
fun iso(at: Instant): String = ISO.format(at)
