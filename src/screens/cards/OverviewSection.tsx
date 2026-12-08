// Overview, level 2: Priorities, Notes, own folders, then Add (a new folder or a quick note).
import { useMemo, useState, type FormEvent } from 'react'
import { addCard } from '../../domain/overview'
import { LIMITS } from '../../domain/limits'
import type { Folder } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { GlassFolder } from '../../ui/GlassFolder'
import { Icon, iconOf } from '../../ui/Icon'
import { Sheet } from '../../ui/Sheet'
import { TopBar } from '../../ui/TopBar'
import { FolderMenu } from './FolderMenu'
import { FolderSheet } from './FolderSheet'
import { FolderTile } from './FolderTile'
import { opener } from '../../nav/opener'
import './cards.css'

const NOTES_COLOR = '#A78BFA'
const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

export function OverviewSection() {
  const folders = useApp((s) => s.data.folders)
  const priorities = useApp((s) => s.data.priorities)
  const areas = useApp((s) => s.data.areas)
  const [adding, setAdding] = useState<null | 'choose' | 'folder' | 'note'>(null)
  const [menu, setMenu] = useState<Folder | null>(null)
  const list = useMemo(() => folders.filter((f) => f.section === 'overview' && f.parentId === null).sort((a, b) => a.order - b.order), [folders])
  const live = useMemo(() => priorities.flatMap((p) => areas.find((a) => a.id === p.areaId && !a.archived) ?? []), [priorities, areas])

  return (
    <>
      <TopBar title="Overview" small="The big picture" onBack={pop} />
      <p className="intro">What matters most, and the notes you want to keep.</p>
      <div className="folders">
        {list.map((f) =>
          f.kind === 'priorities' ? (
            <GlassFolder
              key={f.id}
              color={f.color}
              icon={iconOf(f.icon)}
              name={f.name}
              count={plural(live.length, 'area', 'areas')}
              line={live.map((a) => a.name).join(' · ') || 'None yet'}
              {...opener({ p: 'priorities' })}
            />
          ) : (
            <FolderTile key={f.id} folder={f} route={f.kind === 'notes' ? { p: 'notes' } : undefined} noun={f.kind === 'notes' ? ['note', 'notes'] : undefined} onMenu={setMenu} />
          ),
        )}
        <button type="button" className="fd new" onClick={() => setAdding('choose')}>
          <span className="body">
            <span className="front">
              <Icon name="plus" />
            </span>
          </span>
          <b>Add</b>
          <span className="nx">A folder or a note</span>
        </button>
      </div>
      <Sheet open={adding === 'choose'} onClose={() => setAdding(null)} title="Add to Overview" accent="#CBD5E1">
        <p>A folder for anything you want to keep, or a quick note.</p>
        <div className="choose">
          <button type="button" onClick={() => setAdding('folder')}>
            <Icon name="note" />
            <b>New folder</b>
            <small>Goals, ideas, people, anything</small>
          </button>
          <button type="button" onClick={() => setAdding('note')}>
            <Icon name="pen" />
            <b>New note</b>
            <small>Goes into Notes</small>
          </button>
        </div>
      </Sheet>
      <FolderSheet section="overview" open={adding === 'folder'} onClose={() => setAdding(null)} />
      <FolderMenu folder={menu} onClose={() => setMenu(null)} />
      <Sheet open={adding === 'note'} onClose={() => setAdding(null)} title="New note" accent={NOTES_COLOR}>
        {adding === 'note' && <NoteForm onClose={() => setAdding(null)} />}
      </Sheet>
    </>
  )
}

function NoteForm({ onClose }: { onClose: () => void }) {
  const [value, setValue] = useState('')
  function submit(e: FormEvent) {
    e.preventDefault()
    const { act, toast, data } = useApp.getState()
    const notes = data.folders.find((f) => f.kind === 'notes')
    if (!value.trim() || !notes) return
    act((s) => addCard(s, notes.id, value, new Date()))
    toast('Note saved')
    onClose()
  }
  return (
    <form onSubmit={submit}>
      <textarea aria-label="Note" rows={3} maxLength={LIMITS.card} placeholder="Write it down…" value={value} onChange={(e) => setValue(e.target.value)} autoFocus />
      <div className="row2">
        <button type="button" className="ghost" onClick={onClose}>
          Cancel
        </button>
        <button className="solid">Save</button>
      </div>
    </form>
  )
}
