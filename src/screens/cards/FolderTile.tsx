// A folder's glass tile: its count ("2 folders · 3 cards"), its first card (or sub-folder names), opens its page,
// and a long press asks for its menu.
import { childFolders, folderCount } from '../../domain/folders'
import { mainLine } from '../../domain/overview'
import type { Folder } from '../../domain/types'
import { opener } from '../../nav/opener'
import type { L3 } from '../../nav/routes'
import { useApp } from '../../store/store'
import { GlassFolder } from '../../ui/GlassFolder'
import { iconOf } from '../../ui/Icon'

export interface FolderTileProps {
  folder: Folder
  /** Default: the folder's own page. Notes opens { p: 'notes' }. */
  route?: L3
  noun?: readonly [string, string]
  onMenu?: (f: Folder) => void
}

export function FolderTile({ folder: f, route = { p: 'folder', id: f.id }, noun, onMenu }: FolderTileProps) {
  const count = useApp((s) => folderCount(s.data, f.id, noun))
  const line = useApp((s) => {
    const first = s.data.cards.filter((c) => c.folderId === f.id).sort((a, b) => a.order - b.order)[0]
    if (first) return mainLine(first.text)
    return childFolders(s.data, f.id).map((x) => x.name).join(' · ') || 'Empty'
  })
  return <GlassFolder color={f.color} icon={iconOf(f.icon)} name={f.name} count={count} line={line} {...opener(route)} onMenu={onMenu && (() => onMenu(f))} />
}
