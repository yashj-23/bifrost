// Priorities, level 3: areas ranked top to bottom (To-do follows this order). Each row is frosted glass over a soft
// glow of its area's colour; #1 is the big one. ↑ moves a row up; tap a row to remove it; chips add unranked areas.
import { useMemo, useRef, useState } from 'react'
import { addPriority, movePriorityUp, removePriority } from '../../domain/overview'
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
  const [sel, setSel] = useState<{ area: Area; rank: number } | null>(null)
  const [editing, setEditing] = useState(false)

  const rows = useMemo(() => priorities.flatMap((p) => areas.find((a) => a.id === p.areaId && !a.archived) ?? []), [priorities, areas])
  const free = useMemo(() => areas.filter((a) => !a.archived && !priorities.some((p) => p.areaId === a.id)), [areas, priorities])

  function up(area: Area, i: number) {
    act((s) => movePriorityUp(s, area.id))
    feedback.play('tap')
    requestAnimationFrame(() => {
      const row = listRef.current?.children[i - 1]
      if (row && typeof row.animate === 'function') row.animate([{ transform: 'translateY(40px) scale(.98)' }, { transform: 'none' }], { duration: 460, easing: E })
    })
  }

  function remove() {
    if (!sel) return
    const id = sel.area.id
    act((s) => removePriority(s, id))
    feedback.play('off')
    setEditing(false)
  }

  return (
    <>
      <TopBar title="Priorities" small="Overview" onBack={pop} />
      <div className="sec" style={{ paddingTop: 8 }}>
        <div className="plist" ref={listRef}>
          {rows.map((area, i) => (
            <div key={area.id} className={`prio${i === 0 ? ' top1' : ''}`} style={cssVars({ '--c': area.color })}>
              <i className="orb" aria-hidden="true" />
              <div className="prow">
                <button
                  type="button"
                  className="pmain"
                  aria-label={`${i + 1}. ${area.name}`}
                  onClick={() => {
                    setSel({ area, rank: i + 1 })
                    setEditing(true)
                  }}
                >
                  <b className="num">{i + 1}</b>
                  <span>{area.name}</span>
                </button>
                {i > 0 && (
                  <button type="button" className="up" aria-label={`Move ${area.name} up`} onClick={() => up(area, i)}>
                    <Icon name="up" />
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
        {free.length > 0 && (
          <div className="pins" style={{ marginTop: 18 }}>
            {free.map((a) => (
              <button key={a.id} type="button" className="pin" style={cssVars({ '--a': a.color })} onClick={() => {
                act((s) => addPriority(s, a.id))
                feedback.play('on')
              }}>
                + {a.name}
              </button>
            ))}
          </div>
        )}
        <div style={{ height: 30 }} />
      </div>
      <Sheet open={editing} onClose={() => setEditing(false)} title={sel?.area.name ?? ''} accent={sel?.area.color ?? '#F59E0B'}>
        <p>Priority {sel?.rank}. Remove it from the list? Its steps stay in To-do.</p>
        <div className="row2">
          <button type="button" className="ghost" onClick={() => setEditing(false)}>
            Cancel
          </button>
          <button type="button" className="solid" onClick={remove}>
            Remove
          </button>
        </div>
      </Sheet>
    </>
  )
}
