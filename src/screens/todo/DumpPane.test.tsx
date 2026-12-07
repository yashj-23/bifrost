// Slice B Task 9: the brain dump side, Sort it, and the Home + button's "Dump it".
import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { laterSteps } from '../../domain/areas'
import { dayKey } from '../../domain/dates'
import { addDump } from '../../domain/dump'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = dayKey(NOW, 4)

beforeEach(() => {
  const data = createSeed(NOW)
  useApp.setState((s) => ({
    data: { ...data, settings: { ...data.settings, todoTab: 'dump' } },
    today: TODAY,
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const data = () => useApp.getState().data
const toasts = () => useApp.getState().ui.toasts.map((t) => t.text)
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const area = (name: string) => data().areas.find((a) => a.name === name)!
const sortDialog = () => screen.getByRole('dialog', { name: 'Sort it' })

let container: HTMLElement
async function openDump() {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'To-do' }))
  await settled()
  return user
}

test('add with type, newest first', async () => {
  const user = await openDump()
  await user.click(screen.getByRole('button', { name: 'Worry' }))
  await user.type(screen.getByLabelText('Brain dump'), 'Rent is due{Enter}')
  expect(data().dump[0]).toMatchObject({ text: 'Rent is due', type: 'Worry' })
  expect(document.querySelector('.drow')).toHaveTextContent('WorryRent is due')
  expect(screen.getByRole('button', { name: `Brain dump · ${data().dump.length}` })).toBeInTheDocument()
})

test('Sort it shows the count and time, and routes each choice', async () => {
  const user = await openDump()
  const n = data().dump.length
  const items = data().dump.map((d) => d.id)
  await user.click(screen.getByRole('button', { name: new RegExp(`Sort it.*${n} items · about ${Math.ceil(n / 2)} min`) }))
  expect(within(sortDialog()).getByText(`1 of ${n} · where does this go?`)).toBeInTheDocument()
  await user.click(within(sortDialog()).getByRole('button', { name: 'Coding · later' }))
  // focus stays in the sheet on the next item's first choice
  expect(within(sortDialog()).getAllByRole('button')[0]).toHaveFocus()
  await user.click(within(sortDialog()).getByRole('button', { name: 'Notes' }))
  await user.click(within(sortDialog()).getByRole('button', { name: 'Bin it' }))
  await user.click(within(sortDialog()).getByRole('button', { name: 'Keep for now' }))
  const [toCoding, toNotes, binned, kept] = items
  expect(data().dump.map((d) => d.id)).toContain(kept)
  for (const id of [toCoding, toNotes, binned]) expect(data().dump.map((d) => d.id)).not.toContain(id)
  expect(data().cards.some((c) => c.text === createSeed(NOW).dump[1]!.text)).toBe(true)
  expect(laterSteps(data(), area('Coding').id, TODAY).at(-1)!.text).toBe(createSeed(NOW).dump[0]!.text)
})

test('the pass ends with a toast and done feedback', async () => {
  useApp.setState((s) => ({ data: { ...s.data, dump: s.data.dump.slice(0, 1) } }))
  const user = await openDump()
  await user.click(screen.getByRole('button', { name: /Sort it/ }))
  await user.click(within(sortDialog()).getByRole('button', { name: 'Keep for now' }))
  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Sort it' })).not.toBeInTheDocument())
  expect(toasts()).toContain('Sorted. The rest can wait.')
})

test('the suggestion chip comes first and moves to Study', async () => {
  useApp.setState((s) => ({ data: addDump({ ...s.data, dump: [] }, 'solve PYQ 2023', 'Task', NOW) }))
  const user = await openDump()
  await user.click(screen.getByRole('button', { name: /Sort it/ }))
  const chips = within(sortDialog()).getAllByRole('button')
  expect(chips[0]).toHaveTextContent('Move to Study?')
  await user.click(chips[0]!)
  expect(laterSteps(data(), area('Study').id, TODAY).at(-1)!.text).toBe('solve PYQ 2023')
  expect(toasts()).toContain('Brain dump is clear')
})

test('items added mid-sort wait for the next pass', async () => {
  const user = await openDump()
  const n = data().dump.length
  await user.click(screen.getByRole('button', { name: /Sort it/ }))
  act(() => useApp.getState().act((s) => addDump(s, 'new thought', 'Idea', NOW)))
  expect(within(sortDialog()).getByText(`1 of ${n} · where does this go?`)).toBeInTheDocument()
  for (let i = 0; i < n; i++) await user.click(within(sortDialog()).getByRole('button', { name: 'Keep for now' }))
  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Sort it' })).not.toBeInTheDocument())
  expect(data().dump[0]!.text).toBe('new thought')
  await user.click(screen.getByRole('button', { name: /Sort it/ }))
  expect(within(sortDialog()).getByText('new thought')).toBeInTheDocument()
})

test('the + button opens Dump it and adds to the dump', async () => {
  const user = userEvent.setup()
  render(<App />)
  await user.click(screen.getByRole('button', { name: /Quick capture/ }))
  const sheet = screen.getByRole('dialog', { name: 'Dump it' })
  await user.click(within(sheet).getByRole('button', { name: 'Idea' }))
  await user.type(within(sheet).getByLabelText('Brain dump'), 'Learn the drums{Enter}')
  expect(data().dump[0]).toMatchObject({ text: 'Learn the drums', type: 'Idea' })
  expect(toasts()).toContain('In your brain dump')
  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Dump it' })).not.toBeInTheDocument())
})

test('no axe violations on the dump and the sort sheet', async () => {
  const user = await openDump()
  expect(await axe(container)).toHaveNoViolations()
  await user.click(screen.getByRole('button', { name: /Sort it/ }))
  expect(await axe(sortDialog())).toHaveNoViolations()
})
