// Routines, level 3 (APP-GUIDE §5c): today's routines, tap to tick (they reset each morning), add at the bottom.
// A long press opens the routine's sheet: name, colour, days of the week, archive.
import { useState } from 'react'
import { LIMITS } from '../../domain/limits'
import { addRoutine, toggleRoutine } from '../../domain/routines'
import type { Routine } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useRoutinesToday } from '../../store/selectors'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Field } from '../../ui/Field'
import { TopBar } from '../../ui/TopBar'
import { ROUTINES_COLOR } from './AreasGrid'
import { RoutineSheet } from './RoutineSheet'
import { StepRow } from './StepRow'
import './todo.css'

export function RoutinesPage() {
  const { list } = useRoutinesToday()
  const act = useApp((s) => s.act)
  const feedback = useFeedback()
  const [draft, setDraft] = useState('')
  const [editing, setEditing] = useState<Routine | null>(null)

  function add() {
    if (!draft.trim()) return
    act((s) => addRoutine(s, draft, undefined, new Date()))
    setDraft('')
    feedback.play('on')
  }

  return (
    <div style={cssVars({ '--a': ROUTINES_COLOR })}>
      <TopBar title="Routines" small="Every day" onBack={pop} />
      <div className="sec">
        {list.map(({ routine, ticked }) => (
          <StepRow
            key={routine.id}
            text={routine.name}
            color={routine.color}
            on={ticked}
            onToggle={() => {
              act((s, t) => toggleRoutine(s, routine.id, t))
              feedback.play(ticked ? 'off' : 'on')
            }}
            onMenu={() => setEditing(routine)}
          />
        ))}
        {list.length === 0 && <p className="intro">Nothing today. Add a routine below.</p>}
        <span className="slab">Add a routine</span>
        <Field value={draft} onChange={setDraft} max={LIMITS.name} placeholder="e.g. Water 2 L" ariaLabel="New routine" submitLabel="Add routine" onSubmit={add} />
        <div style={{ height: 30 }} />
      </div>
      <RoutineSheet routine={editing} onClose={() => setEditing(null)} />
    </div>
  )
}
