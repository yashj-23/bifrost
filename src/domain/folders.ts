// Folders inside folders (schema 2): parentId null = the top of a section.
import type { AppState, Card, Folder, Id } from './types'

const byOrder = (a: Folder, b: Folder) => a.order - b.order

export function topFolders(s: AppState, section: Folder['section']): Folder[] {
  return s.folders.filter((f) => f.section === section && f.parentId === null).sort(byOrder)
}

export function childFolders(s: AppState, parentId: Id): Folder[] {
  return s.folders.filter((f) => f.parentId === parentId).sort(byOrder)
}

/** The folder and every folder inside it, at any depth. */
export function withDescendants(s: AppState, id: Id): Id[] {
  const out = [id]
  for (let i = 0; i < out.length; i++) for (const f of s.folders) if (f.parentId === out[i]) out.push(f.id)
  return out
}

/** From the top folder down to `id` (empty when it does not exist). */
export function folderPath(s: AppState, id: Id): Folder[] {
  const path: Folder[] = []
  const seen = new Set<Id>()
  let f = s.folders.find((x) => x.id === id)
  while (f && !seen.has(f.id)) {
    seen.add(f.id)
    path.unshift(f)
    const parent: Id | null = f.parentId
    f = parent === null ? undefined : s.folders.find((x) => x.id === parent)
  }
  return path
}

/** A folder's cards, then its sub-folders' cards, depth first (what Play shows, and the Playbook plan's order). */
export function treeCards(s: AppState, id: Id): Card[] {
  const out: Card[] = []
  const seen = new Set<Id>()
  const walk = (fid: Id) => {
    if (seen.has(fid)) return
    seen.add(fid)
    out.push(...s.cards.filter((c) => c.folderId === fid).sort((a, b) => a.order - b.order))
    for (const f of childFolders(s, fid)) walk(f.id)
  }
  walk(id)
  return out
}

/** "2 folders · 3 cards", or just the cards (in `noun`, e.g. notes) when there are no sub-folders. */
export function folderCount(s: AppState, id: Id, noun: readonly [string, string] = ['card', 'cards']): string {
  const n = s.cards.filter((c) => c.folderId === id).length
  const m = s.folders.filter((f) => f.parentId === id).length
  const cards = `${n} ${n === 1 ? noun[0] : noun[1]}`
  return m ? `${m} ${m === 1 ? 'folder' : 'folders'} · ${cards}` : cards
}
