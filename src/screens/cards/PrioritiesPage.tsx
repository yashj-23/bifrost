// Priorities, level 3: areas ranked top to bottom (To-do follows this order). ↑ moves one up; tap a row to write
// why it matters or remove it; the chips below add an unranked area.
import { useMemo, useRef, useState, type FormEvent } from 'react'
import { addPriority, movePriorityUp, removePriority, setPriorityLine } from '../../domain/overview'
import { LIMITS } from '../../domain/limits'
import type { Area } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Icon } from '../../ui/Icon'
import { Sheet } from '../../ui/Sheet'
import { TopBar } from '../../ui/TopBar'
import '../todo/todo.css'
import './cards.css'

const E = 'cubic-bezier(.22,1,.36,1)'

export function PrioritiesPage() {
  const priorities = useApp((s) => s.data.priorities)
  const areas = useApp((s) => s.data.areas)
  const act = useApp((s) => s.act)
  const feedback = useFeedback()
  const listRef = useRef<HTMLDivElement>(null)
  // `sel` stays set after closing, so the title and colour hold while the sheet slides away.
  const [sel, setSel] = useState<{ area: Area; rank: number; line: string } | null>(null)
  const [editing, setEditing] = useState(false)

  const rows = useMemo(() => priorities.flatMap((p) => {
    const area = areas.find((a) => a.id === p.areaId && !a.archived)
    return area ? [{ area, line: p.line }] : []
  }), [priorities, areas])
  const free = useMemo(() => areas.filter((a) => !a.archived && !priorities.some((p) => p.areaId === a.id)), [areas, priorities])

  function up(area: Area, i: number) {
    act((s) => movePriorityUp(s, area.id))
    feedback.play('tap')
    requestAnimationFrame(() => {
      const row = listRef.current?.children[i - 1]
      if (row && typeof row.animate === 'function') row.animate([{ transform: 'translateY(40px)' }, { transform: 'none' }], { duration: 420, easing: E })
    })
  }

  function add(area: Area) {
    act((s) => addPriority(s, area.id))
    feedback.play('on')
  }

  return (
    <>
      <TopBar title="Priorities" small="Overview" onBack={pop} />
      <p className="intro">Top = first priority. To-do shows your areas in this order.</p>
      <div className="sec" style={{ paddingTop: 12 }}>
        <div className="rules" ref={listRef}>
          {rows.map(({ area, line }, i) => (
            <div key={area.id} className="prow" style={cssVars({ '--c': area.color })}>
              <b className="num">{i + 1}</b>
              <button type="button" className="pmain" onClick={() => {
                setSel({ area, rank: i + 1, line })
                setEditing(true)
              }}>
                <b>{area.name}</b>
                <span>{line || 'Tap to write why it matters'}</span>
              </button>
              {i > 0 && (
                <button type="button" className="up" aria-label={`Move ${area.name} up`} onClick={() => up(area, i)}>
                  <Icon name="up" />
                </button>
              )}
            </div>
          ))}
        </div>
        {free.length > 0 && (
          <>
            <span className="slab" style={{ padding: '10px 6px 0' }}>
              Add to priorities
            </span>
            <div className="pins">
              {free.map((a) => (
                <button key={a.id} type="button" className="pin" style={cssVars({ '--a': a.color })} onClick={() => add(a)}>
                  + {a.name}
                </button>
              ))}
            </div>
          </>
        )}
        <div style={{ height: 30 }} />
      </div>
      <Sheet open={editing} onClose={() => setEditing(false)} title={sel?.area.name ?? ''} accent={sel?.area.color ?? '#F59E0B'}>
        {editing && sel && <LineForm key={sel.area.id} {...sel} onClose={() => setEditing(false)} />}
      </Sheet>
    </>
  )
}

function LineForm({ area, rank, line, onClose }: { area: Area; rank: number; line: string; onClose: () => void }) {
  const [value, setValue] = useState(line)
  const { act, toast } = useApp.getState()
  function submit(e: FormEvent) {
    e.preventDefault()
    act((s) => setPriorityLine(s, area.id, value))
    toast('Saved')
    onClose()
  }
  function remove() {
    act((s) => removePriority(s, area.id))
    onClose()
  }
  return (
    <form onSubmit={submit}>
      <p>Priority {rank}. One short line: why it matters right now.</p>
      <textarea aria-label="Why it matters" rows={2} maxLength={LIMITS.line} value={value} onChange={(e) => setValue(e.target.value)} />
      <div className="row2">
        <button type="button" className="ghost" onClick={remove}>
          Remove
        </button>
        <button className="solid">Save</button>
      </div>
    </form>
  )
}
