// Playbook, level 2: a glass folder per top Playbook folder (long press: new folder inside, play, edit), then the
// dashed New folder.
import { useMemo, useState } from 'react'
import type { Folder } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { Icon } from '../../ui/Icon'
import { TopBar } from '../../ui/TopBar'
import { FolderMenu } from './FolderMenu'
import { FolderSheet } from './FolderSheet'
import { FolderTile } from './FolderTile'
import './cards.css'

export function PlaybookSection() {
  const folders = useApp((s) => s.data.folders)
  const [adding, setAdding] = useState(false)
  const [menu, setMenu] = useState<Folder | null>(null)
  const list = useMemo(() => folders.filter((f) => f.section === 'playbook' && f.parentId === null).sort((a, b) => a.order - b.order), [folders])

  return (
    <>
      <TopBar title="Playbook" small="Rules and knowledge" onBack={pop} />
      <p className="intro">Your rules and what you've learned. A few cards come back each day.</p>
      <div className="folders">
        {list.map((f) => (
          <FolderTile key={f.id} folder={f} onMenu={setMenu} />
        ))}
        <button type="button" className="fd new" onClick={() => setAdding(true)}>
          <span className="body">
            <span className="front">
              <Icon name="plus" />
            </span>
          </span>
          <b>New folder</b>
        </button>
      </div>
      <FolderSheet section="playbook" open={adding} onClose={() => setAdding(false)} />
      <FolderMenu folder={menu} onClose={() => setMenu(null)} />
    </>
  )
}
