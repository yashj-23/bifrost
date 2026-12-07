// Streak maths (TECH-DESIGN §8.2, plan 03 Task 2). Pure.
//   A day's level: an identity = its number of ticks (0–4); a routine = 4 if ticked, else 0.
//   A day counts when level >= streakMinTicks. Days before the creation day never count and never break a run;
//   neither do a routine's days off (inactive).
//   Current streak = the run ending today, or the run ending yesterday while today doesn't count yet.
import { dayKey, daysBetween, lastNDays, weekday } from './dates'
import { ticksOf } from './identities'
import type { AppState, DayKey, Id } from './types'

export type Level = 0 | 1 | 2 | 3 | 4
export type DayLevel = { day: DayKey; level: Level; active: boolean; beforeStart: boolean }
export type DayLevels = DayLevel[]
export type StreakStats = { current: number; best: number; blooms: number; counted: number; activeDays: number }

const levelOfTicks = (t: readonly boolean[]) => t.filter(Boolean).length as Level

function startDay(s: AppState, createdAt: string): DayKey {
  return dayKey(new Date(createdAt), s.settings.dayStartHour)
}

function identityDay(s: AppState, identityId: Id, start: DayKey, day: DayKey): DayLevel {
  const beforeStart = day < start
  return { day, level: beforeStart ? 0 : levelOfTicks(ticksOf(s, identityId, day)), active: true, beforeStart }
}

function routineDay(s: AppState, days: number[], log: Set<DayKey>, start: DayKey, day: DayKey): DayLevel {
  const beforeStart = day < start
  return { day, level: !beforeStart && log.has(day) ? 4 : 0, active: days.includes(weekday(day)), beforeStart }
}

/** Every day from `start` to `today` (just today if `start` is later). */
function span(start: DayKey, today: DayKey): DayKey[] {
  const n = Math.max(0, daysBetween(start, today)) + 1
  return lastNDays(today, n)
}

export function identityDays(s: AppState, identityId: Id, today: DayKey, n = 31): DayLevels {
  const i = s.identities.find((x) => x.id === identityId)
  if (!i) return []
  const start = startDay(s, i.createdAt)
  return lastNDays(today, n).map((d) => identityDay(s, identityId, start, d))
}

/** Full history, from the creation day to today. */
export function allIdentityDays(s: AppState, identityId: Id, today: DayKey): DayLevels {
  const i = s.identities.find((x) => x.id === identityId)
  if (!i) return []
  const start = startDay(s, i.createdAt)
  return span(start, today).map((d) => identityDay(s, identityId, start, d))
}

export function routineDays(s: AppState, routineId: Id, today: DayKey, n = 31): DayLevels {
  const r = s.routines.find((x) => x.id === routineId)
  if (!r) return []
  const start = startDay(s, r.createdAt)
  const log = new Set(s.routineLog[routineId] ?? [])
  return lastNDays(today, n).map((d) => routineDay(s, r.days, log, start, d))
}

export function allRoutineDays(s: AppState, routineId: Id, today: DayKey): DayLevels {
  const r = s.routines.find((x) => x.id === routineId)
  if (!r) return []
  const start = startDay(s, r.createdAt)
  const log = new Set(s.routineLog[routineId] ?? [])
  return span(start, today).map((d) => routineDay(s, r.days, log, start, d))
}

export function streakStats(levels: DayLevels, minTicks: number, today: DayKey): StreakStats {
  const live = levels.filter((d) => d.active && !d.beforeStart && d.day <= today)
  const counts = live.map((d) => d.level >= minTicks)
  let best = 0
  let run = 0
  for (const c of counts) {
    run = c ? run + 1 : 0
    best = Math.max(best, run)
  }
  let end = counts.length - 1
  // Today that doesn't count yet doesn't break the run that ended yesterday.
  if (end >= 0 && live[end]!.day === today && !counts[end]) end--
  let current = 0
  while (end >= 0 && counts[end]) {
    current++
    end--
  }
  return {
    current,
    best,
    blooms: live.filter((d) => d.level === 4).length,
    counted: counts.filter(Boolean).length,
    activeDays: live.length,
  }
}

/** How many of the last `n` days had each tick: [Thought, Choice, Behavior, Feeling]. */
export function perTickCounts(s: AppState, identityId: Id, today: DayKey, n = 31): [number, number, number, number] {
  const out: [number, number, number, number] = [0, 0, 0, 0]
  for (const d of identityDays(s, identityId, today, n)) {
    if (d.beforeStart) continue
    ticksOf(s, identityId, d.day).forEach((on, k) => {
      if (on) out[k]!++
    })
  }
  return out
}

/** "Day N" on Home: the longest current streak among the Home identities, 0 if none. */
export function homeDayN(s: AppState, today: DayKey): number {
  const min = s.settings.streakMinTicks
  return Math.max(0, ...s.identities.filter((i) => i.onHome && !i.archived).map((i) => streakStats(allIdentityDays(s, i.id, today), min, today).current))
}


/** The current streaks of live identities that would change if the rule became `newMin`. */
export function previewRuleChange(s: AppState, newMin: number, today: DayKey): { id: Id; name: string; from: number; to: number }[] {
  return s.identities
    .filter((i) => !i.archived)
    .sort((a, b) => a.order - b.order)
    .map((i) => {
      const all = allIdentityDays(s, i.id, today)
      return { id: i.id, name: i.name, from: streakStats(all, s.settings.streakMinTicks, today).current, to: streakStats(all, newMin, today).current }
    })
    .filter((x) => x.from !== x.to)
}
