// An area, level 3 (APP-GUIDE §5b), top to bottom: the hero (title, Today's progress, the linked identity), NEXT with
// hold to mark done and "Too big?", Today (max 3 open), Later (folded), leave a next step for tomorrow, add a step.
import { useEffect, useRef, useState } from 'react'
import { addStep, editStep, leaveNote, makeSmaller, markDone, toggleStep } from '../../domain/areas'
import { LIMITS } from '../../domain/limits'
import { removeWithUndo } from '../../domain/undo'
import type { AppState, Id, Step } from '../../domain/types'
import { pop, replace } from '../../nav/Stack'
import { nextLine, useAreaView } from '../../store/selectors'
import { useApp } from '../../store/store'
import { burst } from '../../ui/Burst'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Field } from '../../ui/Field'
import { HoldButton } from '../../ui/HoldButton'
import { Icon } from '../../ui/Icon'
import { Photo } from '../../ui/PhotoRing'
import { EditAreaSheet } from './EditAreaSheet'
import { StepMenuSheet } from './StepMenuSheet'
import { StepRow } from './StepRow'
import { TooBigSheet } from './TooBigSheet'
import './todo.css'

export const DONE_TOAST = 'Done. One more vote for who you are becoming.'
const PAST_YOU = 'from past you'
const E = 'cubic-bezier(.22,1,.36,1)'

const tagOf = (x: Step) => (x.origin === 'leftNote' ? PAST_YOU : undefined)

export function AreaPage({ id }: { id: Id }) {
  const v = useAreaView(id)
  const today = useApp((s) => s.today)
  const moving = useApp((s) => s.ui.moving)
  const act = useApp((s) => s.act)
  const toast = useApp((s) => s.toast)
  const feedback = useFeedback()
  const nextRef = useRef<HTMLDivElement>(null)
  const addRef = useRef<HTMLInputElement>(null)
  const laterRef = useRef<HTMLDivElement>(null)
  const [tooBig, setTooBig] = useState(false)
  const [editing, setEditing] = useState(false)
  const [menu, setMenu] = useState<Step | null>(null)
  const [laterOpen, setLaterOpen] = useState(false)
  const [note, setNote] = useState('')
  const [draft, setDraft] = useState('')

  const empty = v.today.length === 0 && v.later.length === 0
  // An area that was empty when it opened (a new one): put the cursor where the first step is written, once, after the
  // zoom has landed. Emptying an area later (deleting its last step) must not pop the keyboard up.
  const focusFirst = useRef(empty)
  useEffect(() => {
    // The page is first rendered hidden (inert) before the zoom starts: wait until it is the live top layer.
    const input = addRef.current
    if (!focusFirst.current || moving || !input || input.closest('[inert]')) return
    focusFirst.current = false
    input.focus()
  }, [moving])

  if (!v.area) return null
  const area = v.area
  const color = area.color

  function done() {
    const next = v.next
    if (!next) return
    act((s, t) => markDone(s, next.id, t), 'important')
    if (nextRef.current) burst(nextRef.current, color)
    feedback.play('done')
    toast(DONE_TOAST)
  }

  function smaller(text: string) {
    act((s, t) => makeSmaller(s, id, text, t))
    feedback.play('on')
    setTooBig(false)
  }

  function toggle(x: Step) {
    act((s, t) => toggleStep(s, x.id, t))
    feedback.play(x.doneOn === null ? 'on' : 'off')
  }

  function saveNote() {
    if (!note.trim()) return
    act((s, t) => leaveNote(s, id, note, t))
    setNote('')
    feedback.play('on')
    toast('Saved for tomorrow')
  }

  function add() {
    if (!draft.trim()) return
    act((s, t) => addStep(s, id, draft, t, 'end'))
    setDraft('')
    feedback.play('on')
  }

  function remove(x: Step) {
    let undo: (later: AppState) => AppState = (s) => s
    act((s) => {
      const r = removeWithUndo(s, 'steps', x.id)
      undo = r.undo
      return r.state
    })
    setMenu(null)
    feedback.play('off')
    toast('Step deleted', { label: 'Undo', run: () => act((s) => undo(s)) })
  }

  function unfold() {
    const open = !laterOpen
    setLaterOpen(open)
    feedback.play('tap')
    if (!open) return
    requestAnimationFrame(() => {
      const rows = laterRef.current?.children
      if (!rows) return
      ;[...rows].forEach((el, i) => {
        if (typeof el.animate === 'function')
          el.animate([{ opacity: 0, transform: 'translateY(-8px)' }, { opacity: 1, transform: 'none' }], { duration: 380, delay: i * 40, easing: E, fill: 'backwards' })
      })
    })
  }

  return (
    <div style={cssVars({ '--a': color })}>
      <div className="hero">
        <div className="bar">
          <button type="button" className="ib glass" aria-label="Back" onClick={pop}>
            <Icon name="back" />
          </button>
          <span className="segs" role="img" aria-label={`${v.progress.done} of ${v.progress.total} done today`}>
            {v.today.map((x) => (
              <i key={x.id} className={x.doneOn === today ? 'on' : ''} />
            ))}
          </span>
          <button type="button" className="ib glass" aria-label="Edit area" onClick={() => setEditing(true)}>
            <Icon name="pen" />
          </button>
        </div>
        <h3>{area.name}</h3>
        {v.identity && (
          <button type="button" className="who" onClick={() => v.identity && replace({ p: 'identity', id: v.identity.id })}>
            <Photo photoId={v.identity.photoId} color={v.identity.color} />
            <span>{v.identity.iam}</span>
          </button>
        )}
      </div>

      <div className="sec">
        <div ref={nextRef} className={`next glow${v.next ? '' : ' empty'}`}>
          <small>Next</small>
          <b>{nextLine(v.next, v.progress.total)}</b>
          {v.next && (
            <>
              <HoldButton label="Hold to mark done" accent={color} onDone={done} />
              <button type="button" className="smallb" onClick={() => setTooBig(true)}>
                <Icon name="shrink" />
                Too big? Make it smaller
              </button>
            </>
          )}
        </div>

        {v.today.length > 0 && <span className="slab">Today · max 3</span>}
        {v.today.map((x) => (
          <StepRow key={x.id} text={x.text} tag={tagOf(x)} on={x.doneOn === today} onToggle={() => toggle(x)} onMenu={() => setMenu(x)} />
        ))}

        {v.later.length > 0 && (
          <>
            <button type="button" className="lrow" aria-expanded={laterOpen} onClick={unfold}>
              <span>Later · {v.later.length} more</span>
              <Icon name="chev" />
            </button>
            {laterOpen && (
              <div ref={laterRef} className="lsteps">
                {v.later.map((x) => (
                  <StepRow key={x.id} text={x.text} tag={tagOf(x)} on={false} onToggle={() => toggle(x)} onMenu={() => setMenu(x)} />
                ))}
              </div>
            )}
          </>
        )}

        <span className="slab">Leave a next step for future you</span>
        <Field value={note} onChange={setNote} max={LIMITS.line} placeholder="e.g. Tomorrow: redo question 4" ariaLabel="Next step for later" submitLabel="Save" submitIcon="arrow" onSubmit={saveNote} />

        <span className="slab">Add a step</span>
        <Field inputRef={addRef} value={draft} onChange={setDraft} max={LIMITS.line} placeholder="Add a step" ariaLabel="New step" submitLabel="Add step" onSubmit={add} />
        <div style={{ height: 30 }} />
      </div>

      <TooBigSheet open={tooBig} color={color} onClose={() => setTooBig(false)} onPick={smaller} />
      <EditAreaSheet area={area} open={editing} onClose={() => setEditing(false)} />
      <StepMenuSheet
        text={menu?.text ?? null}
        color={color}
        onClose={() => setMenu(null)}
        onEdit={(t) => {
          if (menu) act((s) => editStep(s, menu.id, t))
          setMenu(null)
        }}
        onDelete={() => menu && remove(menu)}
      />
    </div>
  )
}
