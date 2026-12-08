// A folder, level 3 and deeper: Playbook folders, Notes and own Overview folders share it. Its sub-folders come
// first (long press one for its menu), then write a card (newest first); tap a card to edit or delete it.
// A folder that only holds folders hides the card box behind "+ New card here", so it isn't in the way.
// ▶ plays every card inside, one by one; the pen renames, recolours or deletes an own folder.
import { useCallback, useMemo, useState } from 'react'
import { addCard, editCard, removeCardWithUndo } from '../../domain/overview'
import { LIMITS } from '../../domain/limits'
import { treeCards } from '../../domain/folders'
import type { AppState, Card, Folder, Id } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Field } from '../../ui/Field'
import { Hint } from '../../ui/Hint'
import { Icon } from '../../ui/Icon'
import { TopBar } from '../../ui/TopBar'
import { CardSheet } from './CardSheet'
import { FolderMenu } from './FolderMenu'
import { FolderSheet } from './FolderSheet'
import { FolderTile } from './FolderTile'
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
  const [adding, setAdding] = useState(false)
  const [menu, setMenu] = useState<Folder | null>(null)
  const [writing, setWriting] = useState(false)
  const focus = useCallback((el: HTMLInputElement | null) => el?.focus(), [])
  const folders = useApp((s) => s.data.folders)
  const subs = useMemo(() => folders.filter((f) => f.parentId === folderId).sort((a, b) => a.order - b.order), [folders, folderId])
  const parent = useApp((s) => (folder?.parentId ? s.data.folders.find((f) => f.id === folder.parentId)?.name : undefined))
  const playable = useApp((s) => treeCards(s.data, folderId).length > 0)
  const setUi = useApp((s) => s.setUi)

  if (!folder) return null
  const notes = folder.kind === 'notes'
  const section = folder.section === 'playbook' ? 'Playbook' : 'Overview'
  const boxed = subs.length === 0 || cards.length > 0 || writing
  const small = parent ? `${section} · ${parent}` : notes ? 'Overview' : `${section} folder`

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

  const right = (
    <span className="tr">
      {playable && (
        <button type="button" className="ib" aria-label="Play cards" onClick={() => setUi({ playing: folderId })}>
          <Icon name="play" />
        </button>
      )}
      {folder.kind === 'cards' && (
        <button type="button" className="ib" aria-label="Edit folder" onClick={() => setEditing(true)}>
          <Icon name="pen" />
        </button>
      )}
    </span>
  )

  return (
    <div style={cssVars({ '--a': folder.color })}>
      <TopBar title={folder.name} small={small} onBack={pop} right={right} />
      {subs.length > 0 && (
        <div className="folders">
          {subs.map((f) => (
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
      )}
      <div className="sec">
        {subs.length === 0 && (
          <button type="button" className="pin addf" onClick={() => setAdding(true)}>
            + New folder inside
          </button>
        )}
        {boxed ? (
          <Field
            value={draft}
            onChange={setDraft}
            max={LIMITS.card}
            placeholder={notes ? 'Write a note…' : 'Write a new card…'}
            ariaLabel={notes ? 'New note' : 'New card'}
            submitLabel={notes ? 'Add note' : 'Add card'}
            onSubmit={add}
            inputRef={writing ? focus : undefined}
          />
        ) : (
          <button type="button" className="pin addf" onClick={() => setWriting(true)}>
            + New card here
          </button>
        )}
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
          boxed && (
            <p className="intro" style={{ padding: '4px 6px 30px' }}>
              No cards yet. Write the first one above.
            </p>
          )
        )}
      </div>
      <CardSheet card={open} color={folder.color} onClose={() => setOpen(null)} onSave={save} onDelete={remove} />
      {folder.kind === 'cards' && <FolderSheet folder={folder} open={editing} onClose={() => setEditing(false)} />}
      <FolderSheet section={folder.section} parentId={folder.id} open={adding} onClose={() => setAdding(false)} />
      <FolderMenu folder={menu} onClose={() => setMenu(null)} />
    </div>
  )
}

/** Overview's built-in Notes folder. */
export function NotesPage() {
  const id = useApp((s) => s.data.folders.find((f) => f.kind === 'notes')?.id)
  return id ? <CardsPage folderId={id} /> : null
}
