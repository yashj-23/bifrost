// The streak dots (prototype .hcal / .mg): one square per day in 5 shades of the colour, the last one ringed (today).
import type { DayLevels } from '../domain/streaks'
import { cssVars } from './cssVars'
import { dayLabel } from './FlowerCalendar'
import './drawings.css'

export function DotGrid({ days, color, className = 'hcal' }: { days: DayLevels; color: string; className?: string }) {
  return (
    <span className={className} style={cssVars({ '--a': color })} role="img" aria-label={`${days.filter((d) => !d.beforeStart && d.active && d.level > 0).length} of ${days.length} days`}>
      {days.map((d, i) => {
        const cls = [d.beforeStart || !d.active ? '' : `l${d.level}`, i === days.length - 1 ? 't' : ''].filter(Boolean).join(' ')
        return <i key={d.day} className={cls || undefined} title={dayLabel(d)} />
      })}
    </span>
  )
}
