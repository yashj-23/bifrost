// Edit routine: name, colour, the days it is on, archive (its history is kept).
import { useState, type FormEvent } from 'react'
import { LIMITS } from '../../domain/limits'
import { archiveRoutine, editRoutine } from '../../domain/routines'
import type { Routine } from '../../domain/types'
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'
import { Swatches } from '../../ui/Swatches'

const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']

/** `onArchived` runs after Archive (the big streak page goes back). */
export function RoutineSheet({ routine, onClose, onArchived }: { routine: Routine | null; onClose: () => void; onArchived?: () => void }) {
  return (
    <Sheet open={routine !== null} onClose={onClose} title="Edit routine" accent={routine?.color ?? '#22C55E'}>
      {routine && <RoutineForm key={routine.id} routine={routine} onClose={onClose} onArchived={onArchived} />}
    </Sheet>
  )
}

function RoutineForm({ routine, onClose, onArchived }: { routine: Routine; onClose: () => void; onArchived: (() => void) | undefined }) {
  const act = useApp((s) => s.act)
  const [name, setName] = useState(routine.name)
  const [color, setColor] = useState(routine.color)
  const [days, setDays] = useState(routine.days)

  function submit(e: FormEvent) {
    e.preventDefault()
    act((s) => editRoutine(s, routine.id, { name, color, days }))
    onClose()
  }

  const flip = (d: number) => setDays((xs) => (xs.includes(d) ? xs.filter((x) => x !== d) : [...xs, d]))

  return (
    <form onSubmit={submit}>
      <label className="lab" htmlFor="rt-name">
        Name
      </label>
      <input id="rt-name" className="in" aria-label="Routine name" maxLength={LIMITS.name} value={name} onChange={(e) => setName(e.target.value)} />
      <h4>Days</h4>
      <div className="pins">
        {DAYS.map((label, d) => (
          <button key={label} type="button" className="pin" aria-pressed={days.includes(d)} onClick={() => flip(d)}>
            {label}
          </button>
        ))}
      </div>
      <h4>Colour</h4>
      <Swatches value={color} onPick={setColor} />
      <div className="menu" style={{ marginTop: 14 }}>
        <button
          type="button"
          className="danger"
          onClick={() => {
            act((s) => archiveRoutine(s, routine.id))
            onClose()
            onArchived?.()
          }}
        >
          Archive routine
        </button>
      </div>
      <div className="row2">
        <button type="button" className="ghost" onClick={onClose}>
          Cancel
        </button>
        <button className="solid">Save</button>
      </div>
    </form>
  )
}
