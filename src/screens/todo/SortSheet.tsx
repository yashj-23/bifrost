// Sort it: one item at a time, one tap to send it somewhere. The pass goes through the items that were in the dump
// when it opened (a snapshot of ids), so things added meanwhile wait for the next pass.
import { useEffect, useRef, useState } from 'react'
import { orderedAreas } from '../../domain/areas'
import { sortItem, suggestArea, TYPES, type SortTarget } from '../../domain/dump'
import type { Id } from '../../domain/types'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Sheet } from '../../ui/Sheet'

const NOTES_COLOR = '#A78BFA'

export function SortSheet({ open, onClose }: { open: boolean; onClose: () => void }) {
  const first = useApp((s) => s.data.dump[0])
  return (
    <Sheet open={open} onClose={onClose} title="Sort it" accent={first ? TYPES[first.type] : '#3B82F6'}>
      {open && <SortPass onClose={onClose} />}
    </Sheet>
  )
}

function SortPass({ onClose }: { onClose: () => void }) {
  const [ids] = useState<Id[]>(() => useApp.getState().data.dump.map((d) => d.id))
  const [i, setI] = useState(0)
  const dump = useApp((s) => s.data.dump)
  const today = useApp((s) => s.today)
  const data = useApp((s) => s.data)
  const feedback = useFeedback()
  const choices = useRef<HTMLDivElement>(null)

  // Skip ids that are gone (deleted elsewhere while sorting).
  let at = i
  while (at < ids.length && !dump.some((d) => d.id === ids[at])) at++
  const item = dump.find((d) => d.id === ids[at])

  // Each new item: focus its first choice, so focus stays in the sheet (the tapped chip may be gone).
  useEffect(() => {
    if (at > 0) choices.current?.querySelector<HTMLElement>('button')?.focus()
  }, [at])

  if (!item) return null

  const areas = orderedAreas(data, today)
  const suggested = suggestArea(item.text, areas)

  function send(target: SortTarget) {
    const { act, toast } = useApp.getState()
    act((s, t) => sortItem(s, item!.id, target, t))
    feedback.play(target.kind === 'bin' ? 'off' : 'on')
    if (at + 1 < ids.length) {
      setI(at + 1)
      return
    }
    onClose()
    feedback.play('done')
    toast(useApp.getState().data.dump.length ? 'Sorted. The rest can wait.' : 'Brain dump is clear')
  }

  return (
    <>
      <p>
        {at + 1} of {ids.length} · where does this go?
      </p>
      <div className="sortcard" key={item.id}>
        <span className="tyb" style={cssVars({ '--a': TYPES[item.type] })}>
          {item.type}
        </span>
        <b>{item.text}</b>
      </div>
      <h4>Move it to</h4>
      <div className="pins" ref={choices}>
        {suggested && (
          <button type="button" className="pin sug" style={cssVars({ '--a': suggested.color })} onClick={() => send({ kind: 'area', areaId: suggested.id })}>
            Move to {suggested.name}?
          </button>
        )}
        {areas.map((a) => (
          <button key={a.id} type="button" className="pin to" style={cssVars({ '--a': a.color })} onClick={() => send({ kind: 'area', areaId: a.id })}>
            {a.name} · later
          </button>
        ))}
        <button type="button" className="pin to" style={cssVars({ '--a': NOTES_COLOR })} onClick={() => send({ kind: 'notes' })}>
          Notes
        </button>
      </div>
      <div className="row2">
        <button type="button" className="ghost" onClick={() => send({ kind: 'bin' })}>
          Bin it
        </button>
        <button type="button" className="ghost" onClick={() => send({ kind: 'keep' })}>
          Keep for now
        </button>
      </div>
    </>
  )
}
