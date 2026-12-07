// Identities and their 4 daily ticks (TECH-DESIGN §3.1, plan 03 Task 1). Pure: every change returns a new AppState.
// checkins[identityId][day] = [Thought, Choice, Behavior, Feeling].
import { newId } from './ids'
import { clampText, LIMITS } from './limits'
import { nextColor } from './palette'
import type { AppState, Area, DayKey, Id, Identity, Ticks } from './types'

export const HOME_MAX = 4
export const EMPTY_LINE = 'Add one in Edit'

const NO_TICKS: Ticks = [false, false, false, false]
const LIST_KEYS = ['thought', 'choice', 'behavior', 'feel', 'drop'] as const

export function ticksOf(s: AppState, identityId: Id, day: DayKey): Ticks {
  return s.checkins[identityId]?.[day] ?? NO_TICKS
}

export function toggleTick(s: AppState, identityId: Id, k: 0 | 1 | 2 | 3, today: DayKey): AppState {
  const t = [...ticksOf(s, identityId, today)] as Ticks
  t[k] = !t[k]
  return { ...s, checkins: { ...s.checkins, [identityId]: { ...s.checkins[identityId], [today]: t } } }
}

/** All 4 ticks for today (the Streaks "Check in"). */
export function fillTicks(s: AppState, identityId: Id, today: DayKey): AppState {
  return { ...s, checkins: { ...s.checkins, [identityId]: { ...s.checkins[identityId], [today]: [true, true, true, true] } } }
}

const firstLine = (lines: string[]) => lines.find((l) => l.trim())?.trim() ?? EMPTY_LINE

export function tileLines(i: Identity): [string, string, string, string] {
  return [firstLine(i.lists.thought), firstLine(i.lists.choice), firstLine(i.lists.behavior), firstLine(i.lists.feel)]
}

function text(s: string, max: number): string | null {
  const t = clampText(s.trim(), max).text
  return t ? t : null
}

const cleanLines = (lines: string[]) => lines.map((l) => text(l, LIMITS.line)).filter((l): l is string => l !== null)

export function createIdentity(s: AppState, input: { name: string; iam: string; areaId: Id; color: string | undefined }, now: Date): AppState {
  const name = text(input.name, LIMITS.name)
  if (!name) return s
  const order = Math.max(-1, ...s.identities.map((i) => i.order)) + 1
  const i: Identity = {
    id: newId(),
    name,
    areaId: input.areaId,
    color: input.color ?? nextColor(s),
    iam: text(input.iam, LIMITS.iam) ?? '',
    lists: { thought: [], choice: [], behavior: [], feel: [], drop: [] },
    photoId: null,
    onHome: false,
    order,
    archived: false,
    createdAt: now.toISOString(),
  }
  return { ...s, identities: [...s.identities, i] }
}

function mapIdentity(s: AppState, id: Id, f: (i: Identity) => Identity): AppState {
  return { ...s, identities: s.identities.map((i) => (i.id === id ? f(i) : i)) }
}

export function editIdentity(s: AppState, id: Id, patch: Partial<Pick<Identity, 'name' | 'iam' | 'color' | 'areaId' | 'lists'>>): AppState {
  const clean: Partial<Identity> = {}
  if (patch.name !== undefined) {
    const n = text(patch.name, LIMITS.name)
    if (n) clean.name = n
  }
  if (patch.iam !== undefined) clean.iam = text(patch.iam, LIMITS.iam) ?? ''
  if (patch.color !== undefined) clean.color = patch.color
  if (patch.areaId !== undefined) clean.areaId = patch.areaId
  if (patch.lists !== undefined) {
    const lists = patch.lists
    clean.lists = Object.fromEntries(LIST_KEYS.map((k) => [k, cleanLines(lists[k])])) as Identity['lists']
  }
  return mapIdentity(s, id, (i) => ({ ...i, ...clean }))
}

export function setPhoto(s: AppState, id: Id, photoId: Id | null): AppState {
  return mapIdentity(s, id, (i) => ({ ...i, photoId }))
}

/** Home shows at most 4 identities: turning on a fifth is blocked and returns the state unchanged. */
export function setOnHome(s: AppState, id: Id, on: boolean): { state: AppState; blocked: boolean } {
  const i = s.identities.find((x) => x.id === id)
  if (!i || i.onHome === on) return { state: s, blocked: false }
  if (on && s.identities.filter((x) => x.onHome && !x.archived).length >= HOME_MAX) return { state: s, blocked: true }
  return { state: mapIdentity(s, id, (x) => ({ ...x, onHome: on })), blocked: false }
}

/** Hides the identity; its check-ins (and so its streak history) stay stored. */
export function archiveIdentity(s: AppState, id: Id): AppState {
  return mapIdentity(s, id, (i) => ({ ...i, archived: true, onHome: false }))
}

/** Live identities grouped by their live area, in area order; identities whose area is archived or missing go last, under "Other" (area null). */
export function identitiesByArea(s: AppState): { area: Area | null; identities: Identity[] }[] {
  const live = s.identities.filter((i) => !i.archived).sort((a, b) => a.order - b.order)
  const areas = s.areas.filter((a) => !a.archived)
  const known = new Set(areas.map((a) => a.id))
  const groups: { area: Area | null; identities: Identity[] }[] = areas.map((area) => ({ area, identities: live.filter((i) => i.areaId === area.id) }))
  groups.push({ area: null, identities: live.filter((i) => !known.has(i.areaId)) })
  return groups.filter((g) => g.identities.length > 0)
}
