// Slice C Task 9: the Home Identity card (4 rings + Day N) and Streaks card (4 grids of 28 days).
import { render, screen } from '@testing-library/react'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { toggleTick } from '../../domain/identities'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'
import { withRun } from '../../test/streakRun'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = dayKey(NOW, 4)

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: TODAY,
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const card = (name: string) => screen.getByRole('button', { name })
const lit = (ring: Element) => [...ring.querySelectorAll('.arc path')].filter((p) => p.getAttribute('stroke') !== '#ffffff1f').length

test("home rings reflect today's ticks", () => {
  useApp.setState((s) => {
    const home = s.data.identities.filter((i) => i.onHome)
    let d = toggleTick(s.data, home[0]!.id, 0, TODAY)
    d = toggleTick(d, home[0]!.id, 3, TODAY)
    d = toggleTick(d, home[2]!.id, 1, TODAY)
    return { data: d }
  })
  render(<App />)
  const rings = [...card('Identity').querySelectorAll('.mini-ring')]
  expect(rings.map(lit)).toEqual([2, 0, 1, 0])
})

test('Day N = max current among the Home identities', () => {
  useApp.setState((s) => ({ data: withRun(withRun(s.data, 'Focused Student', 3, 3), 'Independent Engineer', 7, 7) }))
  render(<App />)
  expect(card('Identity').querySelector('.dayb')).toHaveTextContent('Day 7')
})

test('the Streaks card shows 4 grids of 28 days and the count for the top identity', () => {
  useApp.setState((s) => ({ data: withRun(s.data, 'Independent Engineer', 5, 5) }))
  render(<App />)
  const grids = card('Streaks').querySelectorAll('.mg')
  expect(grids).toHaveLength(4)
  expect(grids[0]!.querySelectorAll('i')).toHaveLength(28)
  expect(grids[0]!.querySelectorAll('i.l3')).toHaveLength(5)
  expect(card('Streaks')).toHaveTextContent('5 of last 35 days')
})
