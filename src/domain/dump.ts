// The brain dump (APP-GUIDE §5d, plan 02 Task 4): get thoughts out fast, sort them later.
import { addStep } from './areas'
import { newId } from './ids'
import { clampText, LIMITS } from './limits'
import type { AppState, Area, DayKey, DumpItem, Id } from './types'

type DumpType = DumpItem['type']

export const TYPES: Record<DumpType, string> = {
  Task: '#3B82F6',
  Idea: '#FACC15',
  Worry: '#F472B6',
  Note: '#A78BFA',
  Question: '#34D399',
}

export type SortTarget = { kind: 'area'; areaId: Id } | { kind: 'notes' } | { kind: 'bin' } | { kind: 'keep' }

/** Newest first. */
export function addDump(s: AppState, text: string, type: DumpType, now: Date): AppState {
  const t = clampText(text.trim(), LIMITS.line).text
  if (!t) return s
  return { ...s, dump: [{ id: newId(), text: t, type, createdAt: now.toISOString() }, ...s.dump] }
}

/** Lower-case words of letters and digits, in any script. */
const words = (text: string) => text.toLowerCase().split(/[^\p{L}\p{N}]+/u).filter(Boolean)

/** The first area (in the order given) with a keyword that appears in `text` as whole words. */
export function suggestArea(text: string, areas: Area[]): Area | null {
  const hay = ` ${words(text).join(' ')} `
  for (const a of areas) {
    for (const k of a.keywords) {
      const w = words(k)
      if (w.length && hay.includes(` ${w.join(' ')} `)) return a
    }
  }
  return null
}

export function sortItem(s: AppState, itemId: Id, target: SortTarget, today: DayKey): AppState {
  const item = s.dump.find((d) => d.id === itemId)
  if (!item || target.kind === 'keep') return s
  const rest = { ...s, dump: s.dump.filter((d) => d.id !== itemId) }
  if (target.kind === 'bin') return rest
  if (target.kind === 'area') return addStep(rest, target.areaId, item.text, today, 'end')
  const notes = s.folders.find((f) => f.kind === 'notes')
  if (!notes) return s
  const order = Math.max(-1, ...s.cards.filter((c) => c.folderId === notes.id).map((c) => c.order)) + 1
  const card = {
    id: newId(),
    folderId: notes.id,
    text: clampText(item.text, LIMITS.card).text,
    identityId: null,
    pinAreaIds: [],
    lastPinnedOn: null,
    lastPlannedOn: null,
    order,
    createdAt: item.createdAt,
  }
  return { ...rest, cards: [...rest.cards, card] }
}
