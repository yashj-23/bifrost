import type { DayKey } from './types'

// Day keys are 'YYYY-MM-DD' calendar dates. All maths below runs on the calendar date
// through Date.UTC, which has no DST, so a 23- or 25-hour local day never shifts a key.

const pad = (n: number, w = 2): string => String(n).padStart(w, '0')

function parse(day: DayKey): [number, number, number] {
  const [y, m, d] = day.split('-').map(Number) as [number, number, number]
  return [y, m, d]
}

function utcOf(day: DayKey): number {
  const [y, m, d] = parse(day)
  return Date.UTC(y, m - 1, d)
}

function keyOfUtc(ms: number): DayKey {
  const t = new Date(ms)
  return `${pad(t.getUTCFullYear(), 4)}-${pad(t.getUTCMonth() + 1)}-${pad(t.getUTCDate())}`
}

/** The local calendar day of `now`; hours before `dayStartHour` still belong to the day before. */
export function dayKey(now: Date, dayStartHour: number): DayKey {
  const local = `${pad(now.getFullYear(), 4)}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
  return now.getHours() < dayStartHour ? addDays(local, -1) : local
}

/** Calendar maths on Y-M-D, never on ms. */
export function addDays(day: DayKey, n: number): DayKey {
  const [y, m, d] = parse(day)
  return keyOfUtc(Date.UTC(y, m - 1, d + n))
}

/** b - a, in whole days. */
export function daysBetween(a: DayKey, b: DayKey): number {
  return Math.round((utcOf(b) - utcOf(a)) / 86_400_000)
}

/** 0 = Sunday. */
export function weekday(day: DayKey): number {
  return new Date(utcOf(day)).getUTCDay()
}

/** Oldest first, ends with today. */
export function lastNDays(today: DayKey, n: number): DayKey[] {
  return Array.from({ length: Math.max(0, n) }, (_, i) => addDays(today, i - n + 1))
}

/** The last `n` days (oldest first, ending today), each with its weekday, for the calendar grids. */
export function monthCells(today: DayKey, n = 31): { day: DayKey; weekday: number }[] {
  return lastNDays(today, n).map((day) => ({ day, weekday: weekday(day) }))
}
