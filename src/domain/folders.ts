// Folders inside folders (schema 2): parentId null = the top of a section.
import type { AppState, Folder, Id } from './types'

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
