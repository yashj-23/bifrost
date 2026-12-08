// Overview (plan 04 Task 1, with Yash's 2026-12-08 scope cuts): priorities, cards in any folder, own folders.
// Cards are plain text here: no identity links and no area pins (both cut to keep the app simple).
import { withDescendants } from './folders'
import { clampText, LIMITS } from './limits'
import { newId } from './ids'
import type { AppState, Card, Folder, Id } from './types'

const text = (s: string, max: number) => clampText(s.trim(), max).text

export function movePriorityUp(s: AppState, areaId: Id): AppState {
  const i = s.priorities.findIndex((p) => p.areaId === areaId)
  if (i <= 0) return s
  const next = [...s.priorities]
  ;[next[i - 1], next[i]] = [next[i]!, next[i - 1]!]
  return { ...s, priorities: next }
}

export function setPriorityLine(s: AppState, areaId: Id, line: string): AppState {
  return { ...s, priorities: s.priorities.map((p) => (p.areaId === areaId ? { ...p, line: text(line, LIMITS.line) } : p)) }
}

/** Appends the area last. Ignored for an archived or unknown area, or one already ranked. */
export function addPriority(s: AppState, areaId: Id, line = ''): AppState {
  const live = s.areas.some((a) => a.id === areaId && !a.archived)
  if (!live || s.priorities.some((p) => p.areaId === areaId)) return s
  return { ...s, priorities: [...s.priorities, { areaId, line: text(line, LIMITS.line) }] }
}

export function removePriority(s: AppState, areaId: Id): AppState {
  return { ...s, priorities: s.priorities.filter((p) => p.areaId !== areaId) }
}

/** Newest first: the new card's order is one below the folder's lowest. Blank text adds nothing. */
export function addCard(s: AppState, folderId: Id, body: string, now: Date): AppState {
  const t = text(body, LIMITS.card)
  if (!t) return s
  const orders = s.cards.filter((c) => c.folderId === folderId).map((c) => c.order)
  const card: Card = {
    id: newId(),
    folderId,
    text: t,
    identityId: null,
    pinAreaIds: [],
    lastPinnedOn: null,
    lastPlannedOn: null,
    order: orders.length ? Math.min(...orders) - 1 : 0,
    createdAt: now.toISOString(),
  }
  return { ...s, cards: [...s.cards, card] }
}

/** New text for a card; blank keeps the old text. */
export function editCard(s: AppState, id: Id, body: string): AppState {
  const t = text(body, LIMITS.card)
  if (!t) return s
  return { ...s, cards: s.cards.map((c) => (c.id === id ? { ...c, text: t } : c)) }
}

export function removeCardWithUndo(s: AppState, id: Id): { state: AppState; undo: (later: AppState) => AppState } {
  const index = s.cards.findIndex((c) => c.id === id)
  const card = s.cards[index]
  if (!card) return { state: s, undo: (later) => later }
  return {
    state: { ...s, cards: s.cards.filter((c) => c.id !== id) },
    undo: (later) => (later.cards.some((c) => c.id === id) ? later : { ...later, cards: [...later.cards.slice(0, index), card, ...later.cards.slice(index)] }),
  }
}

const builtIn = (f: Folder) => f.kind !== 'cards'

/**
 * A folder of cards, last among its siblings. Inside `parentId` it takes the parent's section; an unknown parent
 * or a blank name adds nothing.
 */
export function addFolder(s: AppState, section: Folder['section'], name: string, color: string, parentId: Id | null = null): AppState {
  const n = text(name, LIMITS.name)
  if (!n) return s
  const parent = parentId === null ? null : s.folders.find((f) => f.id === parentId)
  if (parent === undefined) return s
  const sec = parent ? parent.section : section
  const orders = s.folders.filter((f) => f.section === sec && f.parentId === parentId).map((f) => f.order)
  const folder: Folder = { id: newId(), section: sec, name: n, color, icon: 'note', kind: 'cards', order: orders.length ? Math.max(...orders) + 1 : 0, parentId }
  return { ...s, folders: [...s.folders, folder] }
}

/** Rename or recolour an own folder; Priorities and Notes are left alone. A blank name keeps the old one. */
export function editFolder(s: AppState, id: Id, patch: Partial<Pick<Folder, 'name' | 'color'>>): AppState {
  const f = s.folders.find((x) => x.id === id)
  if (!f || builtIn(f)) return s
  const n = patch.name === undefined ? f.name : text(patch.name, LIMITS.name) || f.name
  return { ...s, folders: s.folders.map((x) => (x.id === id ? { ...x, name: n, color: patch.color ?? x.color } : x)) }
}

/** Removes an own folder with every folder and card inside it. Undo puts them back into whatever the state is by then. */
export function removeFolderWithUndo(s: AppState, id: Id): { state: AppState; undo: (later: AppState) => AppState } {
  const f = s.folders.find((x) => x.id === id)
  if (!f || builtIn(f)) return { state: s, undo: (later) => later }
  const ids = new Set(withDescendants(s, id))
  const folders = s.folders.filter((x) => ids.has(x.id))
  const cards = s.cards.filter((c) => ids.has(c.folderId))
  const state = { ...s, folders: s.folders.filter((x) => !ids.has(x.id)), cards: s.cards.filter((c) => !ids.has(c.folderId)) }
  const undo = (later: AppState): AppState => {
    if (later.folders.some((x) => x.id === id)) return later
    const haveF = new Set(later.folders.map((x) => x.id))
    const haveC = new Set(later.cards.map((c) => c.id))
    return { ...later, folders: [...later.folders, ...folders.filter((x) => !haveF.has(x.id))], cards: [...later.cards, ...cards.filter((c) => !haveC.has(c.id))] }
  }
  return { state, undo }
}

/** The first non-empty line of a card. */
export function mainLine(body: string): string {
  return body.split('\n').map((l) => l.trim()).find(Boolean) ?? ''
}
