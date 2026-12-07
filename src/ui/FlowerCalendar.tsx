// The month of flowers (prototype .month .cal and the big .bigcal): one cell per day, Monday first, today ringed.
// Empty days are grey flowers; days before the start and a routine's days off are faint ones. Every cell is named "Thu 26 Nov · 3 · bud".
import type { DayLevel, DayLevels } from '../domain/streaks'
import { weekday } from '../domain/dates'
import type { DayKey } from '../domain/types'
import { Glyph } from './Glyph'
import { GROW } from './glyphs.svg'
import './drawings.css'

const WD = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']
const MON = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const HEAD = ['M', 'T', 'W', 'T', 'F', 'S', 'S']

const dateOf = (day: DayKey) => day.split('-').map(Number) as [number, number, number]

/** "Thu 26 Nov". */
export function shortDate(day: DayKey): string {
  const [, m, d] = dateOf(day)
  return `${WD[weekday(day)]} ${d} ${MON[m - 1]}`
}

export function dayLabel(d: DayLevel): string {
  const what = d.beforeStart ? 'not started' : !d.active ? 'day off' : d.level === 0 ? '0 · Slipped' : GROW[d.level]
  return `${shortDate(d.day)} · ${what}`
}

/** Before the start, or a routine's day off: drawn as a faint grey flower. */
export const faint = (d: DayLevel) => d.beforeStart || !d.active

export interface FlowerCalendarProps {
  days: DayLevels
  color: string
  today: DayKey
  big?: boolean
  onDay?: (label: string) => void
}

export function FlowerCalendar({ days, color, today, big = false, onDay }: FlowerCalendarProps) {
  const lead = days.length ? (weekday(days[0]!.day) + 6) % 7 : 0
  return (
    <>
      <div className="wd" aria-hidden="true">
        {HEAD.map((x, i) => (
          <span key={i}>{x}</span>
        ))}
      </div>
      <div className={`cal${big ? ' bigcal' : ''}`} role="group" aria-label={`Last ${days.length} days`}>
        {Array.from({ length: lead }, (_, i) => (
          <i key={`x${i}`} className="x" />
        ))}
        {days.map((d) => {
          const label = dayLabel(d)
          const cls = [d.day === today ? 't' : '', faint(d) ? 'off' : ''].filter(Boolean).join(' ') || undefined
          const inner = (
            <>
              <span>
                <Glyph level={faint(d) ? 0 : d.level} color={color} />
              </span>
              <em aria-hidden="true">{dateOf(d.day)[2]}</em>
            </>
          )
          return big ? (
            <button key={d.day} type="button" className={cls} aria-label={label} onClick={() => onDay?.(label)}>
              {inner}
            </button>
          ) : (
            <i key={d.day} className={cls} role="img" aria-label={label}>
              {inner}
            </i>
          )
        })}
      </div>
    </>
  )
}
