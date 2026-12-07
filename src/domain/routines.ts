// Daily routines (TECH-DESIGN §3.1, plan 02 Task 3). A routine is ticked per day in routineLog[id] (sorted, unique
// day keys), so it resets by itself each morning. `days` are the weekdays it is on (0 = Sunday).
import { weekday } from './dates'
import { newId } from './ids'
import { clampText, LIMITS } from './limits'
import { nextColor } from './palette'
import type { AppState, DayKey, Id, Routine } from './types'

const EVERY_DAY = [0, 1, 2, 3, 4, 5, 6]

export function activeToday(r: Routine, today: DayKey): boolean {
  return !r.archived && r.days.includes(weekday(today))
}

export function routinesForToday(s: AppState, today: DayKey): Routine[] {
  return s.routines.filter((r) => activeToday(r, today)).sort((a, b) => a.order - b.order)
}

export function isTicked(s: AppState, routineId: Id, day: DayKey): boolean {
  return s.routineLog[routineId]?.includes(day) ?? false
}

export function toggleRoutine(s: AppState, routineId: Id, today: DayKey): AppState {
  const log = new Set(s.routineLog[routineId] ?? [])
  if (log.has(today)) log.delete(today)
  else log.add(today)
  return { ...s, routineLog: { ...s.routineLog, [routineId]: [...log].sort() } }
}

export function routineProgress(s: AppState, today: DayKey): { done: number; total: number } {
  const list = routinesForToday(s, today)
  return { done: list.filter((r) => isTicked(s, r.id, today)).length, total: list.length }
}

function nameText(name: string): string | null {
  const t = clampText(name.trim(), LIMITS.name).text
  return t ? t : null
}

const cleanDays = (days: number[]) => [...new Set(days.filter((d) => Number.isInteger(d) && d >= 0 && d <= 6))].sort()

export function addRoutine(s: AppState, name: string, color: string | undefined, now: Date, days = EVERY_DAY): AppState {
  const n = nameText(name)
  if (!n) return s
  const order = Math.max(-1, ...s.routines.map((r) => r.order)) + 1
  const r: Routine = { id: newId(), name: n, color: color ?? nextColor(s), days: cleanDays(days), order, archived: false, createdAt: now.toISOString() }
  return { ...s, routines: [...s.routines, r] }
}

export function editRoutine(s: AppState, id: Id, patch: Partial<Pick<Routine, 'name' | 'color' | 'days'>>): AppState {
  const clean: Partial<Routine> = {}
  if (patch.name !== undefined) {
    const n = nameText(patch.name)
    if (n) clean.name = n
  }
  if (patch.color !== undefined) clean.color = patch.color
  if (patch.days !== undefined) clean.days = cleanDays(patch.days)
  return { ...s, routines: s.routines.map((r) => (r.id === id ? { ...r, ...clean } : r)) }
}

export function archiveRoutine(s: AppState, id: Id): AppState {
  return { ...s, routines: s.routines.map((r) => (r.id === id ? { ...r, archived: true } : r)) }
}
