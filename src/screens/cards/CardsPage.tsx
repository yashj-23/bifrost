// A folder of cards, level 3: Playbook folders, Notes and own Overview folders share it. Write a card at the top
// (newest first), tap one to edit or delete it. The pen renames, recolours or deletes an own folder.
import { useMemo, useState } from 'react'
import { addCard, editCard, removeCardWithUndo } from '../../domain/overview'
import { LIMITS } from '../../domain/limits'
import type { AppState, Card, Id } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Field } from '../../ui/Field'
import { Hint } from '../../ui/Hint'
import { Icon } from '../../ui/Icon'
import { TopBar } from '../../ui/TopBar'
import { CardSheet } from './CardSheet'
import { FolderSheet } from './FolderSheet'
import './cards.css'

export function CardsPage({ folderId }: { folderId: Id }) {
  const live = useApp((s) => s.data.folders.find((f) => f.id === folderId))
  const all = useApp((s) => s.data.cards)
  const liveCards = useMemo(() => all.filter((c) => c.folderId === folderId).sort((a, b) => a.order - b.order), [all, folderId])
  // Deleting the folder zooms back out: keep drawing what it last showed, so the page doesn't go blank mid-zoom.
  const [kept, setKept] = useState({ folder: live, cards: liveCards })
  if (live && (kept.folder !== live || kept.cards !== liveCards)) setKept({ folder: live, cards: liveCards })
  const folder = live ?? kept.folder
  const cards = live ? liveCards : kept.cards
  const act = useApp((s) => s.act)
  const toast = useApp((s) => s.toast)
  const feedback = useFeedback()
  const [draft, setDraft] = useState('')
  const [open, setOpen] = useState<Card | null>(null)
  const [editing, setEditing] = useState(false)

  if (!folder) return null
  const notes = folder.kind === 'notes'
  const small = folder.section === 'playbook' ? 'Playbook folder' : notes ? 'Overview' : 'Overview folder'

  function add() {
    if (!draft.trim()) return
    act((s) => addCard(s, folderId, draft, new Date()))
    setDraft('')
    feedback.play('on')
  }

  function save(text: string) {
    if (open) act((s) => editCard(s, open.id, text))
    setOpen(null)
  }

  function remove() {
    if (!open) return
    const id = open.id
    let undo: (later: AppState) => AppState = (s) => s
    act((s) => {
      const r = removeCardWithUndo(s, id)
      undo = r.undo
      return r.state
    })
    setOpen(null)
    feedback.play('off')
    toast('Card deleted', { label: 'Undo', run: () => act((s) => undo(s)) })
  }

  const pen = folder.kind === 'cards' && (
    <button type="button" className="ib" aria-label="Edit folder" onClick={() => setEditing(true)}>
      <Icon name="pen" />
    </button>
  )

  return (
    <div style={cssVars({ '--a': folder.color })}>
      <TopBar title={folder.name} small={small} onBack={pop} right={pen} />
      <div className="sec">
        <Field
          value={draft}
          onChange={setDraft}
          max={LIMITS.card}
          placeholder={notes ? 'Write a note…' : 'Write a new card…'}
          ariaLabel={notes ? 'New note' : 'New card'}
          submitLabel={notes ? 'Add note' : 'Add card'}
          onSubmit={add}
        />
        <div className="rules">
          {cards.map((c) => (
            <button key={c.id} type="button" className="rule" onClick={() => setOpen(c)}>
              {c.text}
            </button>
          ))}
        </div>
        {cards.length ? (
          <Hint style={{ padding: '4px 6px 30px' }}>Tap a card to edit or delete it.</Hint>
        ) : (
          <p className="intro" style={{ padding: '4px 6px 30px' }}>
            No cards yet. Write the first one above.
          </p>
        )}
      </div>
      <CardSheet card={open} color={folder.color} onClose={() => setOpen(null)} onSave={save} onDelete={remove} />
      {folder.kind === 'cards' && <FolderSheet folder={folder} open={editing} onClose={() => setEditing(false)} />}
    </div>
  )
}

/** Overview's built-in Notes folder. */
export function NotesPage() {
  const id = useApp((s) => s.data.folders.find((f) => f.kind === 'notes')?.id)
  return id ? <CardsPage folderId={id} /> : null
}
