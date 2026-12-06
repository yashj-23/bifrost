import type { AppState, Id } from './types'

type UndoKey = 'steps' | 'cards' | 'dump'

/**
 * Deletes one item and returns an inverse operation (TECH-DESIGN §5): `undo`
 * re-inserts the removed item into whatever the state is by then, at its old
 * index clamped to the current length, so changes made after the delete survive.
 * If an item with that id already exists, undo returns `later` unchanged.
 */
export function removeWithUndo<K extends UndoKey>(
  s: AppState,
  key: K,
  id: Id,
): { state: AppState; undo: (later: AppState) => AppState } {
  const list: readonly { id: Id }[] = s[key]
  const index = list.findIndex((x) => x.id === id)
  const item = s[key][index]
  if (item === undefined) return { state: s, undo: (later) => later }
  const state = { ...s, [key]: s[key].filter((_, i) => i !== index) }
  const undo = (later: AppState): AppState => {
    const current: readonly { id: Id }[] = later[key]
    if (current.some((x) => x.id === id)) return later
    const at = Math.min(index, current.length)
    return { ...later, [key]: [...current.slice(0, at), item, ...current.slice(at)] }
  }
  return { state, undo }
}
