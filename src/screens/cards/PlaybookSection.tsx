// Playbook, level 2: a glass folder per Playbook folder (count and its first card), then the dashed New folder.
import { useMemo, useState } from 'react'
import { mainLine } from '../../domain/overview'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { GlassFolder } from '../../ui/GlassFolder'
import { Icon, iconOf } from '../../ui/Icon'
import { TopBar } from '../../ui/TopBar'
import { FolderSheet } from './FolderSheet'
import { opener } from '../../nav/opener'
import './cards.css'

export function PlaybookSection() {
  const folders = useApp((s) => s.data.folders)
  const cards = useApp((s) => s.data.cards)
  const [adding, setAdding] = useState(false)
  const list = useMemo(
    () =>
      folders
        .filter((f) => f.section === 'playbook')
        .sort((a, b) => a.order - b.order)
        .map((f) => {
          const own = cards.filter((c) => c.folderId === f.id).sort((a, b) => a.order - b.order)
          return { f, count: own.length, line: own[0] ? mainLine(own[0].text) : 'Empty' }
        }),
    [folders, cards],
  )

  return (
    <>
      <TopBar title="Playbook" small="Rules and knowledge" onBack={pop} />
      <p className="intro">Your rules and what you've learned. A few cards come back each day.</p>
      <div className="folders">
        {list.map(({ f, count, line }) => (
          <GlassFolder key={f.id} color={f.color} icon={iconOf(f.icon)} name={f.name} count={`${count} ${count === 1 ? 'card' : 'cards'}`} line={line} {...opener({ p: 'folder', id: f.id })} />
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
    </>
  )
}
