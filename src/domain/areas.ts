// The steps of one area (TECH-DESIGN §8.1, plan 02). Pure: every change returns a new AppState.
//   NEXT  = the open step that is active (no activeFrom, or activeFrom <= today) with the lowest order.
//   Today = the steps done today, plus up to 3 open active steps, in order.
//   Later = every other open step, inactive left notes included. Steps done on earlier days are kept but not shown.
import { newId } from './ids'
import { clampText, LIMITS } from './limits'
import type { AppState, DayKey, Id, Step } from './types'
import { addDays } from './dates'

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
