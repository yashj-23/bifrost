// The steps of one area (TECH-DESIGN §8.1, plan 02). Pure: every change returns a new AppState.
//   NEXT  = the open step that is active (no activeFrom, or activeFrom <= today) with the lowest order.
//   Today = the steps done today, plus up to 3 open active steps, in order.
//   Later = every other open step, inactive left notes included. Steps done on earlier days are kept but not shown.
import { newId } from './ids'
import { clampText, LIMITS } from './limits'
import { addDays } from './dates'
import { nextColor } from './palette'
import type { AppState, Area, DayKey, Id, Step } from './types'

const TODAY_MAX = 3

const byOrder = (a: Step, b: Step) => a.order - b.order
const isOpen = (x: Step) => x.doneOn === null
const isActive = (x: Step, today: DayKey) => !x.activeFrom || x.activeFrom <= today
const stepsOf = (s: AppState, areaId: Id) => s.steps.filter((x) => x.areaId === areaId).sort(byOrder)
const openActive = (s: AppState, areaId: Id, today: DayKey) => stepsOf(s, areaId).filter((x) => isOpen(x) && isActive(x, today))

/** Trimmed and clamped to one line; null when nothing is left. */
function lineText(text: string): string | null {
  const t = clampText(text.trim(), LIMITS.line).text
  return t ? t : null
}

function mapStep(s: AppState, id: Id, f: (x: Step) => Step): AppState {
  return { ...s, steps: s.steps.map((x) => (x.id === id ? f(x) : x)) }
}

export function nextStep(s: AppState, areaId: Id, today: DayKey): Step | null {
  return openActive(s, areaId, today)[0] ?? null
}

export function todaySteps(s: AppState, areaId: Id, today: DayKey): Step[] {
  const open = new Set(openActive(s, areaId, today).slice(0, TODAY_MAX))
  return stepsOf(s, areaId).filter((x) => x.doneOn === today || open.has(x))
}

export function laterSteps(s: AppState, areaId: Id, today: DayKey): Step[] {
  const shown = new Set(todaySteps(s, areaId, today))
  return stepsOf(s, areaId).filter((x) => isOpen(x) && !shown.has(x))
}

export function progress(s: AppState, areaId: Id, today: DayKey): { done: number; total: number } {
  const list = todaySteps(s, areaId, today)
  return { done: list.filter((x) => x.doneOn === today).length, total: list.length }
}

export function markDone(s: AppState, stepId: Id, today: DayKey): AppState {
  const x = s.steps.find((y) => y.id === stepId)
  return x && isOpen(x) ? mapStep(s, stepId, (y) => ({ ...y, doneOn: today })) : s
}

/** Open ↔ done today. A step done on another day is left alone. */
export function toggleStep(s: AppState, stepId: Id, today: DayKey): AppState {
  const x = s.steps.find((y) => y.id === stepId)
  if (!x) return s
  if (isOpen(x)) return mapStep(s, stepId, (y) => ({ ...y, doneOn: today }))
  if (x.doneOn === today) return mapStep(s, stepId, (y) => ({ ...y, doneOn: null }))
  return s
}

function insert(s: AppState, areaId: Id, text: string, order: number, more: Partial<Step> = {}): AppState {
  return { ...s, steps: [...s.steps, { id: newId(), areaId, text, order, doneOn: null, ...more }] }
}

export function addStep(s: AppState, areaId: Id, text: string, _today: DayKey, where: 'end' | 'top'): AppState {
  const t = lineText(text)
  if (!t) return s
  const orders = stepsOf(s, areaId).map((x) => x.order)
  const order = orders.length === 0 ? 0 : where === 'end' ? Math.max(...orders) + 1 : Math.min(...orders) - 1
  return insert(s, areaId, t, order)
}

/** "Too big?": a smaller step goes right before NEXT, so it becomes NEXT and the big step follows it. */
export function makeSmaller(s: AppState, areaId: Id, text: string, today: DayKey): AppState {
  const t = lineText(text)
  if (!t) return s
  const next = nextStep(s, areaId, today)
  if (!next) return insert(s, areaId, t, Math.max(0, ...stepsOf(s, areaId).map((x) => x.order + 1)), { origin: 'smaller' })
  const before = stepsOf(s, areaId).filter((x) => x.order < next.order).at(-1)
  const order = before ? (before.order + next.order) / 2 : next.order - 1
  return insert(s, areaId, t, order, { origin: 'smaller' })
}

/** "Leave a next step for future you": active from tomorrow, ahead of every step except earlier notes. */
export function leaveNote(s: AppState, areaId: Id, text: string, today: DayKey): AppState {
  const t = lineText(text)
  if (!t) return s
  const tomorrow = addDays(today, 1)
  const all = stepsOf(s, areaId)
  const notes = all.filter((x) => isOpen(x) && x.origin === 'leftNote' && x.activeFrom !== undefined && x.activeFrom > today)
  let order: number
  if (notes.length === 0) order = all.length ? all[0]!.order - 1 : 0
  else {
    const last = notes.at(-1)!.order
    const after = all.find((x) => x.order > last && !notes.includes(x))
    order = after ? (last + after.order) / 2 : last + 1
  }
  return insert(s, areaId, t, order, { origin: 'leftNote', activeFrom: tomorrow })
}

export function editStep(s: AppState, stepId: Id, text: string): AppState {
  const t = lineText(text)
  return t ? mapStep(s, stepId, (x) => ({ ...x, text: t })) : s
}

// ---- Areas: order and management ----

const KEYWORDS_MAX = 10

/** 1-based priority rank, or null when the area is not ranked. */
export function rankOf(s: AppState, areaId: Id): number | null {
  const i = s.priorities.findIndex((p) => p.areaId === areaId)
  return i < 0 ? null : i + 1
}

/** Live areas: today's ritual areas first, then ranked by priority, then the rest in their saved order. */
export function orderedAreas(s: AppState, today: DayKey): Area[] {
  const ritual = s.ritual.day === today ? s.ritual.areaIds : []
  const key = (a: Area) => {
    const r = ritual.indexOf(a.id)
    if (r >= 0) return r
    const rank = rankOf(s, a.id)
    return rank === null ? Infinity : 1000 + rank
  }
  const live = s.areas.filter((a) => !a.archived)
  return live.map((a, i) => ({ a, i, k: key(a) })).sort((x, y) => x.k - y.k || x.i - y.i).map((x) => x.a)
}

/** The area the Home To-do card shows: the first ritual area, else priority #1, else the first area. */
export function homeTodoArea(s: AppState, today: DayKey): Area | null {
  return orderedAreas(s, today)[0] ?? null
}

function nameText(name: string): string | null {
  const t = clampText(name.trim(), LIMITS.name).text
  return t ? t : null
}

export function addArea(s: AppState, name: string, color: string | undefined, now: Date): AppState {
  const n = nameText(name)
  if (!n) return s
  const area: Area = { id: newId(), name: n, color: color ?? nextColor(s), icon: 'star', keywords: [], archived: false, createdAt: now.toISOString() }
  return { ...s, areas: [...s.areas, area] }
}

export function editArea(s: AppState, id: Id, patch: Partial<Pick<Area, 'name' | 'color' | 'icon' | 'keywords'>>): AppState {
  const clean: Partial<Area> = {}
  if (patch.name !== undefined) {
    const n = nameText(patch.name)
    if (n) clean.name = n
  }
  if (patch.color !== undefined) clean.color = patch.color
  if (patch.icon !== undefined) clean.icon = patch.icon
  if (patch.keywords !== undefined) {
    const words = patch.keywords.map((k) => clampText(k.trim().toLowerCase(), LIMITS.name).text).filter(Boolean)
    clean.keywords = [...new Set(words)].slice(0, KEYWORDS_MAX)
  }
  return { ...s, areas: s.areas.map((a) => (a.id === id ? { ...a, ...clean } : a)) }
}

/** Hides the area everywhere; its steps stay stored. Its priority goes, and cards stop being pinned to it. */
export function archiveArea(s: AppState, id: Id): AppState {
  return {
    ...s,
    areas: s.areas.map((a) => (a.id === id ? { ...a, archived: true } : a)),
    priorities: s.priorities.filter((p) => p.areaId !== id),
    cards: s.cards.map((c) => (c.pinAreaIds === 'all' || !c.pinAreaIds.includes(id) ? c : { ...c, pinAreaIds: c.pinAreaIds.filter((x) => x !== id) })),
  }
}
