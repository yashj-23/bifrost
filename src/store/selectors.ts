// Memoised views of the document for the To-do screens (plan 02 Task 5). Each select* returns the same object while
// the slices it reads are unchanged, so useApp's Object.is check skips re-renders (a tick in the check-ins does not
// re-render an area page).
import { homeTodoArea, laterSteps, nextStep, orderedAreas, progress, rankOf, todaySteps } from '../domain/areas'
import { isTicked, routineProgress, routinesForToday } from '../domain/routines'
import type { AppState, Area, Card, DayKey, DumpItem, Id, Identity, Routine, Step } from '../domain/types'
import { useApp } from './store'

type Progress = { done: number; total: number }

export interface AreaView {
  area: Area | null
  next: Step | null
  today: Step[]
  later: Step[]
  progress: Progress
  identity: Identity | null
  /** The card pinned to this area today; plan 04. */
  pin: Card | null
}

export interface HomeTodo {
  area: Area | null
  next: Step | null
  /** What the card shows big: NEXT, or what to do when there is none. */
  line: string
  boxes: { area: Area; done: number; total: number }[]
}

export interface AreaFolder {
  area: Area
  rank: number | null
  progress: Progress
  /** NEXT's text, or what to do when there is none. */
  line: string
}

/** The line under an area: its NEXT, else a word on what to do. */
export function nextLine(next: Step | null, total: number): string {
  if (next) return next.text
  return total > 0 ? 'All done for today' : 'Write your first step below'
}

export interface RoutinesToday {
  list: { routine: Routine; ticked: boolean }[]
  progress: Progress
}

/** Remembers the last result; recomputes only when one of the deps changed (by reference). */
function memo<A extends unknown[], R>(deps: (...a: A) => unknown[], f: (...a: A) => R): (...a: A) => R {
  let last: unknown[] | null = null
  let value!: R
  return (...a) => {
    const d = deps(...a)
    if (last && d.every((x, i) => x === last![i])) return value
    last = d
    value = f(...a)
    return value
  }
}

const areaDeps = (s: AppState, today: DayKey) => [s.areas, s.priorities, s.ritual, today]

export const selectOrderedAreas = memo(areaDeps, (s: AppState, today: DayKey) => orderedAreas(s, today))

const areaViews = new Map<Id, (s: AppState, today: DayKey) => AreaView>()

export function selectAreaView(s: AppState, today: DayKey, areaId: Id): AreaView {
  let f = areaViews.get(areaId)
  if (!f) {
    f = memo(
      (d: AppState, t: DayKey) => [d.steps, d.areas, d.identities, t],
      (d: AppState, t: DayKey): AreaView => ({
        area: d.areas.find((a) => a.id === areaId) ?? null,
        next: nextStep(d, areaId, t),
        today: todaySteps(d, areaId, t),
        later: laterSteps(d, areaId, t),
        progress: progress(d, areaId, t),
        identity: d.identities.find((i) => i.areaId === areaId && !i.archived) ?? null,
        pin: null,
      }),
    )
    areaViews.set(areaId, f)
  }
  return f(s, today)
}

export const selectRoutinesToday = memo(
  (s: AppState, today: DayKey) => [s.routines, s.routineLog, today],
  (s: AppState, today: DayKey): RoutinesToday => ({
    list: routinesForToday(s, today).map((routine) => ({ routine, ticked: isTicked(s, routine.id, today) })),
    progress: routineProgress(s, today),
  }),
)

export const selectHomeTodo = memo(
  (s: AppState, today: DayKey) => [s.steps, ...areaDeps(s, today)],
  (s: AppState, today: DayKey): HomeTodo => {
    const area = homeTodoArea(s, today)
    const next = area ? nextStep(s, area.id, today) : null
    return {
      area,
      next,
      line: area ? nextLine(next, progress(s, area.id, today).total) : 'Write your first step',
      boxes: orderedAreas(s, today).slice(0, 4).map((a) => ({ area: a, ...progress(s, a.id, today) })),
    }
  },
)

export const selectAreaFolders = memo(
  (s: AppState, today: DayKey) => [s.steps, ...areaDeps(s, today)],
  (s: AppState, today: DayKey): AreaFolder[] =>
    orderedAreas(s, today).map((area) => {
      const p = progress(s, area.id, today)
      return { area, rank: rankOf(s, area.id), progress: p, line: nextLine(nextStep(s, area.id, today), p.total) }
    }),
)

export const useAreaFolders = (): AreaFolder[] => useApp((st) => selectAreaFolders(st.data, st.today))
export const useOrderedAreas = (): Area[] => useApp((st) => selectOrderedAreas(st.data, st.today))
export const useAreaView = (areaId: Id): AreaView => useApp((st) => selectAreaView(st.data, st.today, areaId))
export const useRoutinesToday = (): RoutinesToday => useApp((st) => selectRoutinesToday(st.data, st.today))
export const useDump = (): DumpItem[] => useApp((st) => st.data.dump)
export const useHomeTodo = (): HomeTodo => useApp((st) => selectHomeTodo(st.data, st.today))
