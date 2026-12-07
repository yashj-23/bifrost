// Slice B Task 8: the Routines page (level 3).
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey, weekday } from '../../domain/dates'
import { isTicked } from '../../domain/routines'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'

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
const page = () => document.querySelectorAll<HTMLElement>('.layer')[1]!
const rows = () => [...page().querySelectorAll<HTMLElement>('.step')]

let container: HTMLElement
async function openRoutines() {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'To-do' }))
  await settled()
  await user.click(document.querySelector<HTMLElement>('[data-nav="routines"]')!)
  await settled()
  return user
}

test('shows only today\'s routines, in order', async () => {
  const off = data().routines[1]!
  useApp.setState((s) => ({ data: { ...s.data, routines: s.data.routines.map((r) => (r.id === off.id ? { ...r, days: [(weekday(TODAY) + 1) % 7] } : r)) } }))
  await openRoutines()
  expect(within(page()).getByRole('heading', { name: 'Routines' })).toBeInTheDocument()
  expect(rows().map((r) => r.textContent)).toEqual(data().routines.filter((r) => r.id !== off.id).map((r) => r.name))
})

test('tick and untick', async () => {
  const user = await openRoutines()
  const r = data().routines[0]!
  await user.click(within(page()).getByRole('button', { name: r.name }))
  expect(isTicked(data(), r.id, TODAY)).toBe(true)
  expect(within(page()).getByRole('button', { name: r.name })).toHaveAttribute('aria-pressed', 'true')
  await user.click(within(page()).getByRole('button', { name: r.name }))
  expect(isTicked(data(), r.id, TODAY)).toBe(false)
})

test('add a routine', async () => {
  const user = await openRoutines()
  await user.type(within(page()).getByLabelText('New routine'), 'Floss{Enter}')
  expect(data().routines.at(-1)!.name).toBe('Floss')
  expect(within(page()).getByRole('button', { name: 'Floss' })).toBeInTheDocument()
})

test('edit days hides it on a day off; archive removes it', async () => {
  const user = await openRoutines()
  const r = data().routines[0]!
  fireEvent.contextMenu(within(page()).getByRole('button', { name: r.name }))
  let sheet = screen.getByRole('dialog', { name: 'Edit routine' })
  const todayName = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'][weekday(TODAY)]!
  await user.click(within(sheet).getByRole('button', { name: todayName }))
  await user.click(within(sheet).getByRole('button', { name: 'Save' }))
  expect(data().routines[0]!.days).not.toContain(weekday(TODAY))
  expect(within(page()).queryByRole('button', { name: r.name })).not.toBeInTheDocument()

  const r2 = data().routines[1]!
  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Edit routine' })).not.toBeInTheDocument())
  fireEvent.contextMenu(within(page()).getByRole('button', { name: r2.name }))
  sheet = screen.getByRole('dialog', { name: 'Edit routine' })
  await user.click(within(sheet).getByRole('button', { name: 'Archive routine' }))
  expect(data().routines[1]!.archived).toBe(true)
  expect(within(page()).queryByRole('button', { name: r2.name })).not.toBeInTheDocument()
})

test('no axe violations', async () => {
  await openRoutines()
  expect(await axe(container)).toHaveNoViolations()
})
