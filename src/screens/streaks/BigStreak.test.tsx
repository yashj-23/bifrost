// Slice C Task 8: the big streak page (level 3).
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { addDays, dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { allIdentityDays, identityDays, perTickCounts, streakStats } from '../../domain/streaks'
import type { AppState, Ticks } from '../../domain/types'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = dayKey(NOW, 4)

/** Strong Body: 3 full days, a slip, then 5 days of 2 ticks, all inside the last 31 days. */
function history(s: AppState): AppState {
  const i = s.identities.find((x) => x.name === 'Strong Body')!
  const log: Record<string, Ticks> = {}
  for (let k = 0; k < 5; k++) log[addDays(TODAY, -k)] = [true, false, true, false]
  for (let k = 6; k < 9; k++) log[addDays(TODAY, -k)] = [true, true, true, true]
  return {
    ...s,
    identities: s.identities.map((x) => (x.id === i.id ? { ...x, createdAt: new Date(2026, 9, 1, 10).toISOString() } : x)),
    checkins: { ...s.checkins, [i.id]: log },
  }
}

beforeEach(() => {
  useApp.setState((s) => ({
    data: history(createSeed(NOW)),
    today: TODAY,
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const data = () => useApp.getState().data
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const page = () => document.querySelectorAll<HTMLElement>('.layer')[1]!
const stat = (label: string) => within(page()).getByText(label).parentElement!.querySelector('b')!.textContent

let container: HTMLElement
async function openBig(name: string) {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'Streaks' }))
  await settled()
  await user.click(screen.getByRole('button', { name: new RegExp(`Open ${name}`) }))
  await settled()
  return user
}

test('big page numbers match streakStats', async () => {
  await openBig('Strong Body')
  const id = data().identities.find((i) => i.name === 'Strong Body')!.id
  const all = streakStats(allIdentityDays(data(), id, TODAY), 1, TODAY)
  const win = streakStats(identityDays(data(), id, TODAY), 1, TODAY)
  expect(all).toMatchObject({ current: 5, best: 5 })
  expect(page().querySelector('.bignum b')).toHaveTextContent(String(all.current))
  expect(stat('best')).toBe(String(all.best))
  expect(stat('of 31 days')).toBe(String(win.counted))
  expect(stat('full blooms')).toBe(String(win.blooms))
  expect(win.blooms).toBe(3)
  const bars = [...page().querySelectorAll('.bar2 b')].map((b) => Number(b.textContent))
  expect(bars).toEqual(perTickCounts(data(), id, TODAY))
  expect(within(page()).getByRole('heading', { name: 'Strong Body' })).toBeInTheDocument()
})

test('tap a day shows its label', async () => {
  const user = await openBig('Strong Body')
  await user.click(within(page()).getByRole('button', { name: /^Mon 30 Nov · / }))
  expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain('Mon 30 Nov · 4 · bloom')
})

test('routine big pages hide the tick bars', async () => {
  const r = data().routines[0]!
  await openBig(r.name)
  expect(within(page()).getByRole('heading', { name: r.name })).toBeInTheDocument()
  expect(page().querySelector('.bars')).toBeNull()
  expect(page()).toHaveTextContent('How a day grows')
})

test('a routine can be renamed from its big page', async () => {
  const user = await openBig('Water 2 L')
  await user.click(within(page()).getByRole('button', { name: 'Edit Water 2 L' }))
  const sheet = screen.getByRole('dialog', { name: 'Edit routine' })
  const input = within(sheet).getByLabelText('Routine name')
  await user.clear(input)
  await user.type(input, 'Water 3 L')
  await user.click(within(sheet).getByRole('button', { name: 'Save' }))
  expect(data().routines.find((r) => r.name === 'Water 3 L')).toBeDefined()
  expect(within(page()).getByRole('heading', { name: 'Water 3 L' })).toBeInTheDocument()
})

test('archiving a routine from its big page goes back and drops its card', async () => {
  const user = await openBig('Water 2 L')
  await user.click(within(page()).getByRole('button', { name: 'Edit Water 2 L' }))
  await user.click(within(screen.getByRole('dialog', { name: 'Edit routine' })).getByRole('button', { name: 'Archive routine' }))
  expect(data().routines.find((r) => r.name === 'Water 2 L')!.archived).toBe(true)
  await settled()
  expect(useApp.getState().ui.stack).toEqual([{ s: 'streaks' }])
  expect(screen.queryByRole('button', { name: /Open Water 2 L/ })).toBeNull()
})

test('an identity big page opens Edit identity', async () => {
  const user = await openBig('Strong Body')
  await user.click(within(page()).getByRole('button', { name: 'Edit Strong Body' }))
  expect(screen.getByRole('dialog', { name: 'Edit identity' })).toBeInTheDocument()
})

test('no axe violations', async () => {
  await openBig('Strong Body')
  expect(await axe(container)).toHaveNoViolations()
})
