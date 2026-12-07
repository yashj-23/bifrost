// The streak rule (TECH-DESIGN §8.2): how many of the 4 ticks make a day count. Picking a new rule first shows
// which streaks would change; nothing is saved until Apply.
import { useState } from 'react'
import { previewRuleChange } from '../../domain/streaks'
import type { Settings } from '../../domain/types'
import { useApp } from '../../store/store'
import { Segmented } from '../../ui/Segmented'

type Min = Settings['streakMinTicks']
const OPTIONS = ([1, 2, 3, 4] as const).map((n) => ({ value: String(n) as `${Min}`, label: n === 1 ? '1 tick' : `${n} ticks` }))

export function StreakRule() {
  const min = useApp((s) => s.data.settings.streakMinTicks)
  const act = useApp((s) => s.act)
  const [picked, setPicked] = useState<Min | null>(null)
  const changes = picked === null ? [] : previewRuleChange(useApp.getState().data, picked, useApp.getState().today)

  function apply() {
    if (picked === null) return
    act((s) => ({ ...s, settings: { ...s.settings, streakMinTicks: picked } }), 'important')
    setPicked(null)
  }

  return (
    <section className="rule">
      <h4>Streak rule</h4>
      <Segmented
        label="A day counts with at least"
        options={OPTIONS}
        value={String(picked ?? min) as `${Min}`}
        onChange={(v) => setPicked(Number(v) === min ? null : (Number(v) as Min))}
      />
      {picked !== null && (
        <div className="preview">
          {changes.length === 0 ? (
            <p>No streak changes.</p>
          ) : (
            <ul>
              {changes.map((c) => (
                <li key={c.id}>{`${c.name}: ${c.from} → ${c.to} days`}</li>
              ))}
            </ul>
          )}
          <div className="acts two">
            <button type="button" className="ghost" onClick={() => setPicked(null)}>
              Cancel
            </button>
            <button type="button" className="solid" onClick={apply}>
              Apply
            </button>
          </div>
        </div>
      )}
    </section>
  )
}
