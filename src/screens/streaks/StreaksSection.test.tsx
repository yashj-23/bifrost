// Slice C Task 8: the Streaks section (level 2): a grid per identity and per routine, Dots / Flowers, Check in.
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { ticksOf } from '../../domain/identities'
import { isTicked } from '../../domain/routines'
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

const data = () => useApp.getState().data
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const layer = () => document.querySelectorAll<HTMLElement>('.layer')[0]!
const card = (name: string) => [...layer().querySelectorAll<HTMLElement>('.hab')].find((c) => c.querySelector('.hn')?.textContent === name)!

let container: HTMLElement
async function openStreaks() {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'Streaks' }))
  await settled()
  return user
}

test('grids for identities and routines, identities first', async () => {
  await openStreaks()
  const names = [...layer().querySelectorAll('.hab .hn')].map((h) => h.textContent)
  const ids = data().identities.filter((i) => !i.archived).map((i) => i.name)
  const routines = data().routines.filter((r) => !r.archived).map((r) => r.name)
  expect(names).toEqual([...ids, ...routines])
  expect(card(ids[0]!).querySelectorAll('.hcal i')).toHaveLength(31)
})

test('header: Day, best and counted of last 35 for the top Home identity', async () => {
  useApp.setState((s) => ({ data: withRun(s.data, 'Independent Engineer', 12, 12) }))
  await openStreaks()
  expect(layer().querySelector('.top small')).toHaveTextContent('Day 12 · best 12 · 12 of last 35')
})

test('mode switch persists', async () => {
  const user = await openStreaks()
  expect(data().settings.streakMode).toBe('flowers')
  expect(card('Strong Body').querySelector('.hcal use')).not.toBeNull()
  await user.click(within(layer()).getByRole('button', { name: 'Dots' }))
  expect(data().settings.streakMode).toBe('dots')
  expect(card('Strong Body').querySelector('.hcal use')).toBeNull()
  expect(card('Strong Body').querySelector('.hcal i.l0')).not.toBeNull()
  expect(layer()).toHaveTextContent('Brighter = more ticks · grey = slipped, never red')
})

test('check in fills today: all 4 ticks on an identity, the tick on a routine', async () => {
  const user = await openStreaks()
  const body = data().identities.find((i) => i.name === 'Strong Body')!
  await user.click(within(card('Strong Body')).getByRole('button', { name: 'Check in Strong Body' }))
  expect(ticksOf(data(), body.id, TODAY)).toEqual([true, true, true, true])
  expect(within(card('Strong Body')).getByRole('button', { name: 'Checked in Strong Body' })).toBeDisabled()
  const r = data().routines.find((x) => !x.archived && x.days.includes(new Date(NOW).getDay()))!
  await user.click(within(card(r.name)).getByRole('button', { name: `Check in ${r.name}` }))
  expect(isTicked(data(), r.id, TODAY)).toBe(true)
})

test('a routine on a day off has no Check in', async () => {
  useApp.setState((s) => ({ data: { ...s.data, routines: s.data.routines.map((r, k) => (k === 0 ? { ...r, days: [0] } : r)) } }))
  await openStreaks()
  const r = data().routines[0]!
  expect(within(card(r.name)).queryByRole('button', { name: /Check in/ })).not.toBeInTheDocument()
  expect(card(r.name)).toHaveTextContent('Day off')
})

test('tapping a grid opens its big page', async () => {
  const user = await openStreaks()
  const body = data().identities.find((i) => i.name === 'Strong Body')!
  await user.click(within(card('Strong Body')).getByRole('button', { name: /Open Strong Body/ }))
  await settled()
  expect(useApp.getState().ui.stack).toEqual([{ s: 'streaks' }, { p: 'streak', id: body.id }])
})

test('no axe violations', async () => {
  await openStreaks()
  expect(await axe(container)).toHaveNoViolations()
})
