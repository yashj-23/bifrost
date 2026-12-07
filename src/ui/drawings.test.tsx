// Slice C Task 5: the photo ring, flower calendar and dot grid, ported from prototype 2.
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import { addDays } from '../domain/dates'
import type { DayLevels } from '../domain/streaks'
import { DotGrid } from './DotGrid'
import { FlowerCalendar } from './FlowerCalendar'
import { GlyphDefs } from './glyphs.svg'
import { PhotoRing } from './PhotoRing'

const TODAY = '2026-12-08' // a Tuesday

function days(levels: number[], start = 0): DayLevels {
  return levels.map((l, i) => ({ day: addDays(TODAY, i - levels.length + 1), level: l as 0, active: true, beforeStart: i < start }))
}

const lit = (c: HTMLElement) => [...c.querySelectorAll('.arc path')].filter((p) => p.getAttribute('stroke') === '#ff0000').length

test('ring lights k arcs for k ticks', () => {
  const { container, rerender } = render(<PhotoRing ticks={[true, false, true, false]} color="#ff0000" photoId={null} />)
  expect(container.querySelectorAll('.arc path')).toHaveLength(4)
  expect(lit(container)).toBe(2)
  rerender(<PhotoRing ticks={[true, true, true, true]} color="#ff0000" photoId={null} />)
  expect(lit(container)).toBe(4)
  expect(container.querySelector('.ph')).toBeInTheDocument()
})

test('calendar renders 31 cells with labels; today has the ring', () => {
  const levels = Array.from({ length: 31 }, (_, i) => i % 5)
  render(<FlowerCalendar days={days(levels)} color="#f0f" today={TODAY} />)
  const cal = screen.getByRole('group', { name: 'Last 31 days' })
  const cells = within(cal).getAllByRole('img')
  expect(cells).toHaveLength(31)
  expect(cells.at(-1)).toHaveAccessibleName('Tue 8 Dec · 0 · Slipped')
  expect(cells.at(-2)).toHaveAccessibleName('Mon 7 Dec · 4 · bloom')
  expect(cells.at(-1)).toHaveClass('t')
  expect(cells.at(-2)!.querySelector('use')).toHaveAttribute('href', '#g4')
  // Monday first: 8 Nov 2026 is a Sunday, so 6 blank cells lead.
  expect(cal.querySelectorAll('i.x')).toHaveLength(6)
})

test('days before the start show a faint grey flower, never a blank', () => {
  render(<FlowerCalendar days={days(Array(31).fill(0), 30)} color="#f0f" today={TODAY} />)
  const cells = within(screen.getByRole('group', { name: 'Last 31 days' })).getAllByRole('img')
  expect(cells[0]!.querySelector('use')).toHaveAttribute('href', '#g0')
  expect(cells[0]).toHaveClass('off')
  expect(cells[0]).toHaveAccessibleName('Sun 8 Nov · not started')
  expect(cells.at(-1)!.querySelector('use')).toHaveAttribute('href', '#g0')
  expect(cells.at(-1)).not.toHaveClass('off')
})

test('a day off shows a faint grey flower and says so', () => {
  const d = days([0, 4])
  d[0] = { ...d[0]!, active: false }
  render(<FlowerCalendar days={d} color="#f0f" today={TODAY} />)
  const off = screen.getByRole('img', { name: 'Mon 7 Dec · day off' })
  expect(off.querySelector('use')).toHaveAttribute('href', '#g0')
  expect(off).toHaveClass('off')
})

test('the small calendar shows the date under every day', () => {
  render(<FlowerCalendar days={days([1, 3])} color="#f0f" today={TODAY} />)
  expect(screen.getByRole('img', { name: 'Mon 7 Dec · 1 · sprout' })).toHaveTextContent('7')
  expect(screen.getByRole('img', { name: 'Tue 8 Dec · 3 · bud' })).toHaveTextContent('8')
})

test('the slipped glyph is a grey flower, not an empty ring', () => {
  const { container } = render(<GlyphDefs />)
  expect(container.querySelector('#g0 ellipse')).not.toBeNull()
})

test('flower grid: empty and before-start days get grey flowers too', () => {
  const { container } = render(<DotGrid days={days([0, 0, 3], 1)} color="#f0f" flowers />)
  const cells = [...container.querySelectorAll('i')]
  expect(cells.map((c) => c.querySelector('use')?.getAttribute('href'))).toEqual(['#g0', '#g0', '#g3'])
  expect(cells[0]).toHaveClass('off')
  expect(cells[1]).not.toHaveClass('off')
})

test('big calendar: date numbers, and a tap reports the day', async () => {
  const user = userEvent.setup()
  const tapped = vi.fn()
  render(<FlowerCalendar days={days([1, 3])} color="#f0f" today={TODAY} big onDay={tapped} />)
  const b = screen.getByRole('button', { name: 'Mon 7 Dec · 1 · sprout' })
  expect(b).toHaveTextContent('7')
  await user.click(screen.getByRole('button', { name: 'Tue 8 Dec · 3 · bud' }))
  expect(tapped).toHaveBeenCalledWith('Tue 8 Dec · 3 · bud')
})

test('dots use 5 levels', () => {
  const { container } = render(<DotGrid days={days([0, 1, 2, 3, 4], 0)} color="#f0f" />)
  expect([...container.querySelectorAll('i')].map((i) => i.className)).toEqual(['l0', 'l1', 'l2', 'l3', 'l4 t'])
})

test('the dot grid names the days that meet the streak rule', () => {
  render(<DotGrid days={days([1, 2, 3, 4, 0])} color="#f0f" min={3} />)
  expect(screen.getByRole('img', { name: '2 of 5 days' })).toBeInTheDocument()
})

test('no axe violations', async () => {
  const { container } = render(
    <>
      <GlyphDefs />
      <PhotoRing ticks={[true, false, false, false]} color="#f0f" photoId={null} />
      <FlowerCalendar days={days([0, 1, 2, 3, 4])} color="#f0f" today={TODAY} />
      <FlowerCalendar days={days([0, 1, 2, 3, 4])} color="#f0f" today={TODAY} big onDay={() => {}} />
      <DotGrid days={days([0, 1, 2, 3, 4])} color="#f0f" />
    </>,
  )
  expect(await axe(container)).toHaveNoViolations()
})
