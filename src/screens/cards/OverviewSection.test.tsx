// Slice D Task 4: Overview section (Priorities, Notes, own folders, Add) and the Priorities page.
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 8, 10)

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const data = () => useApp.getState().data
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const top = () => [...document.querySelectorAll<HTMLElement>('.layer')].at(-1)!
const areaName = (id: string) => data().areas.find((a) => a.id === id)!.name
const ranked = () => data().priorities.map((p) => areaName(p.areaId))
const notes = () => data().cards.filter((c) => c.folderId === data().folders.find((f) => f.kind === 'notes')!.id)

async function openOverview() {
  const user = userEvent.setup()
  const { container } = render(<App />)
  await user.click(screen.getByRole('button', { name: 'Overview' }))
  await settled()
  return { user, container }
}

test('Overview shows Priorities with the ranked areas, Notes with its count, and Add', async () => {
  const { container } = await openOverview()
  const prio = within(top()).getByRole('button', { name: /Priorities/ })
  expect(prio).toHaveTextContent(`${ranked().length} areas`)
  expect(prio).toHaveTextContent(ranked().join(' · '))
  expect(within(top()).getByRole('button', { name: /Notes/ })).toHaveTextContent(`${notes().length} notes`)
  expect(within(top()).getByRole('button', { name: /Add/ })).toHaveTextContent('A folder or a note')
  expect(await axe(container)).toHaveNoViolations()
})

test('Add → New note saves into Notes, newest first', async () => {
  const { user } = await openOverview()
  await user.click(within(top()).getByRole('button', { name: /Add/ }))
  await user.click(screen.getByRole('button', { name: /New note/ }))
  await user.type(screen.getByRole('textbox', { name: 'Note' }), 'Call grandma on Sunday')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(notes().sort((a, b) => a.order - b.order)[0]!.text).toBe('Call grandma on Sunday')
  expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain('Note saved')
})

test('Add → New folder makes an Overview folder that opens to its own cards page', async () => {
  const { user } = await openOverview()
  await user.click(within(top()).getByRole('button', { name: /Add/ }))
  await user.click(screen.getByRole('button', { name: /New folder/ }))
  await user.type(screen.getByRole('textbox', { name: 'Folder name' }), 'Goals')
  await user.click(screen.getByRole('button', { name: 'Create' }))
  const goals = data().folders.find((f) => f.name === 'Goals')!
  expect(goals.section).toBe('overview')
  await user.click(within(top()).getByRole('button', { name: /Goals/ }))
  await settled()
  expect(within(top()).getByRole('heading', { name: 'Goals' })).toBeInTheDocument()
  expect(within(top()).getByText('Overview folder')).toBeInTheDocument()
})

test('Notes opens the cards page with no folder pen', async () => {
  const { user } = await openOverview()
  await user.click(within(top()).getByRole('button', { name: /Notes/ }))
  await settled()
  expect(within(top()).getByRole('textbox', { name: 'New note' })).toBeInTheDocument()
  expect(within(top()).queryByRole('button', { name: 'Edit folder' })).toBeNull()
})

async function openPriorities() {
  const r = await openOverview()
  await r.user.click(within(top()).getByRole('button', { name: /Priorities/ }))
  await settled()
  return r
}

test('↑ moves an area up; the first row has no ↑', async () => {
  const { user, container } = await openPriorities()
  const [first, second] = ranked()
  expect(within(top()).queryByRole('button', { name: `Move ${first} up` })).toBeNull()
  await user.click(within(top()).getByRole('button', { name: `Move ${second} up` }))
  expect(ranked().slice(0, 2)).toEqual([second, first])
  expect(await axe(container)).toHaveNoViolations()
})

test('tap a row to write why it matters, or remove it; chips add it back last', async () => {
  const { user } = await openPriorities()
  const first = ranked()[0]!
  await user.click(within(top()).getByRole('button', { name: new RegExp(`^${first}`) }))
  const box = screen.getByRole('textbox', { name: 'Why it matters' })
  await user.clear(box)
  await user.type(box, 'Exams in March')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(data().priorities[0]!.line).toBe('Exams in March')

  await user.click(within(top()).getByRole('button', { name: new RegExp(`^${first}`) }))
  await user.click(screen.getByRole('button', { name: 'Remove' }))
  expect(ranked()).not.toContain(first)
  await user.click(within(top()).getByRole('button', { name: `+ ${first}` }))
  expect(ranked().at(-1)).toBe(first)
})
