// Overview, level 2: Priorities, Notes, own folders, then Add (a new folder or a quick note).
import { useMemo, useState, type FormEvent } from 'react'
import { addCard, mainLine } from '../../domain/overview'
import { LIMITS } from '../../domain/limits'
import type { Folder } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { GlassFolder } from '../../ui/GlassFolder'
import { Icon, iconOf } from '../../ui/Icon'
import { Sheet } from '../../ui/Sheet'
import { TopBar } from '../../ui/TopBar'
import { FolderSheet } from './FolderSheet'
import { opener } from '../../nav/opener'
import './cards.css'

const NOTES_COLOR = '#A78BFA'
const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

export function OverviewSection() {
  const folders = useApp((s) => s.data.folders)
  const cards = useApp((s) => s.data.cards)
  const priorities = useApp((s) => s.data.priorities)
  const areas = useApp((s) => s.data.areas)
  const [adding, setAdding] = useState<null | 'choose' | 'folder' | 'note'>(null)
  const list = useMemo(() => {
    const live = priorities.flatMap((p) => areas.find((a) => a.id === p.areaId && !a.archived) ?? [])
    const ranked = (f: Folder) => {
      if (f.kind === 'priorities') return { count: plural(live.length, 'area', 'areas'), line: live.map((a) => a.name).join(' · ') || 'None yet', route: { p: 'priorities' } as const }
      const own = cards.filter((c) => c.folderId === f.id).sort((a, b) => a.order - b.order)
      const line = own[0] ? mainLine(own[0].text) : 'Empty'
      if (f.kind === 'notes') return { count: plural(own.length, 'note', 'notes'), line, route: { p: 'notes' } as const }
      return { count: plural(own.length, 'card', 'cards'), line, route: { p: 'folder', id: f.id } as const }
    }
    return folders
      .filter((f) => f.section === 'overview')
      .sort((a, b) => a.order - b.order)
      .map((f) => ({ f, ...ranked(f) }))
  }, [folders, cards, priorities, areas])

  return (
    <>
      <TopBar title="Overview" small="The big picture" onBack={pop} />
      <p className="intro">What matters most, and the notes you want to keep.</p>
      <div className="folders">
        {list.map(({ f, count, line, route }) => (
          <GlassFolder key={f.id} color={f.color} icon={iconOf(f.icon)} name={f.name} count={count} line={line} {...opener(route)} />
        ))}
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
