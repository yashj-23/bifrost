// The streak grid (prototype .hcal / .mg): one cell per day, the last one ringed (today). Dots are 5 shades of the
// colour; with `flowers` each cell is the day's growth glyph instead.
import type { DayLevels } from '../domain/streaks'
import { cssVars } from './cssVars'
import { dayLabel } from './FlowerCalendar'
import { Glyph } from './Glyph'
import './drawings.css'

export interface DotGridProps {
  days: DayLevels
  color: string
  className?: string
  flowers?: boolean
}

export function DotGrid({ days, color, className = 'hcal', flowers = false }: DotGridProps) {
  const kept = days.filter((d) => !d.beforeStart && d.active && d.level > 0).length
  return (
    <span className={`${className}${flowers ? ' fl' : ''}`} style={cssVars({ '--a': color })} role="img" aria-label={`${kept} of ${days.length} days`}>
      {days.map((d, i) => {
        const blank = d.beforeStart || !d.active
        const cls = [blank || flowers ? '' : `l${d.level}`, i === days.length - 1 ? 't' : ''].filter(Boolean).join(' ')
        return (
          <i key={d.day} className={cls || undefined} title={dayLabel(d)}>
            {flowers && !blank && <Glyph level={d.level} color={color} />}
          </i>
        )
      })}
    </span>
  )
}
