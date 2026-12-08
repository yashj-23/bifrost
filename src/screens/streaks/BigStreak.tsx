// The big streak page, level 3 (APP-GUIDE §7b): the glowing header with the huge dot-matrix streak, best / of 31 days /
// full blooms, Edit (the routine or identity sheet: rename, or archive to drop it), the big calendar (tap a day for its label), which ticks were kept (identities only), how a day grows.
import { identityDays, allIdentityDays, allRoutineDays, perTickCounts, routineDays, streakStats } from '../../domain/streaks'
import type { Id } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { FlowerCalendar, shortDate } from '../../ui/FlowerCalendar'
import { Glyph } from '../../ui/Glyph'
import { GROW } from '../../ui/glyphs.svg'
import { Icon } from '../../ui/Icon'
import { useState } from 'react'
import { EditIdentitySheet } from '../identity/EditIdentitySheet'
import { TICK_NAMES } from '../identity/IdentityPage'
import { RoutineSheet } from '../todo/RoutineSheet'
import './streaks.css'

const N = 31

export function BigStreak({ id }: { id: Id }) {
  const data = useApp((s) => s.data)
  const today = useApp((s) => s.today)
  const toast = useApp((s) => s.toast)
  const [editing, setEditing] = useState(false)

  const identity = data.identities.find((i) => i.id === id)
  const routine = identity ? undefined : data.routines.find((r) => r.id === id)
  const item = identity ?? routine
  if (!item) return null
  const min = data.settings.streakMinTicks
  const days = identity ? identityDays(data, id, today, N) : routineDays(data, id, today, N)
  const all = streakStats(identity ? allIdentityDays(data, id, today) : allRoutineDays(data, id, today), min, today)
  const win = streakStats(days, min, today)
  const bars = identity ? perTickCounts(data, id, today, N) : null
  const color = item.color

  return (
    <div className="big" style={cssVars({ '--a': color })}>
      <div className="bhero">
        <div className="bar">
          <button type="button" className="ib glass" aria-label="Back" onClick={pop}>
            <Icon name="back" />
          </button>
          <span className="lab">Last {N} days</span>
          <button type="button" className="ib glass" aria-label={`Edit ${item.name}`} onClick={() => setEditing(true)}>
            <Icon name="pen" />
          </button>
        </div>
        <h3>{item.name}</h3>
        <div className="bignum">
          <b>{all.current}</b>
          <span>
            day
            <br />
            streak
          </span>
        </div>
        <div className="bstats glass">
          {(
            [
              [all.best, 'best'],
              [win.counted, `of ${N} days`],
              [win.blooms, 'full blooms'],
            ] as const
          ).map(([v, l]) => (
            <div key={l}>
              <b className="num">{v}</b>
              <small>{l}</small>
            </div>
          ))}
        </div>
      </div>
      <div className="sec">
        <div className="month bmon">
          <div className="mh">
            <b>
              {shortDate(days[0]!.day).slice(4)} – {shortDate(today).slice(4)}
            </b>
            <span>tap a day</span>
          </div>
          <FlowerCalendar days={days} color={color} today={today} big onDay={(label) => toast(label)} />
        </div>
        {bars && (
          <>
            <span className="slab">Which ticks you kept</span>
            <div className="bars">
              {TICK_NAMES.map((n, k) => (
                <div key={n} className="bar2">
                  <span>{n}</span>
                  <i style={cssVars({ '--p': `${Math.round((bars[k]! / N) * 100)}%` })} />
                  <b className="num">{bars[k]}</b>
                </div>
              ))}
            </div>
          </>
        )}
        <span className="slab">How a day grows</span>
        <div className="grow">
          {GROW.map((g, l) => (
            <span key={g}>
              <i className="gb">
                <Glyph level={l as 0} color={color} />
              </i>
              <small>{g}</small>
            </span>
          ))}
        </div>
        <div style={{ height: 30 }} />
      </div>
      {identity ? (
        <EditIdentitySheet identity={identity} open={editing} onClose={() => setEditing(false)} />
      ) : (
        <RoutineSheet routine={editing ? routine! : null} onClose={() => setEditing(false)} onArchived={pop} />
      )}
    </div>
  )
}
