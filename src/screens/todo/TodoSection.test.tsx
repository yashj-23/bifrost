// Slice B Task 6: the To-do section (level 2), New area and Edit area.
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { nextColor } from '../../domain/palette'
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

const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const data = () => useApp.getState().data

let last: HTMLElement
async function openTodo() {
  const user = userEvent.setup()
  const { container } = render(<App />)
  last = container
  await user.click(screen.getByRole('button', { name: 'To-do' }))
  await settled()
  return user
}

const folders = () => within(document.querySelector<HTMLElement>('.layer .folders')!).getAllByRole('button')
const folderNames = () => folders().map((f) => f.querySelector('b')!.textContent)

test('folders follow priority order and show rank, then Routines and New area', async () => {
  await openTodo()
  const ranked = data().priorities.map((p) => data().areas.find((a) => a.id === p.areaId)!.name)
  expect(folderNames().slice(0, ranked.length)).toEqual(ranked)
  expect(folderNames().slice(-2)).toEqual(['Routines', 'New area'])
  expect(folders()[0]!.textContent).toMatch(/#1 · \d+\/\d+/)
  expect(screen.getByText('Sorted by your priorities. Each area shows only its next step.')).toBeInTheDocument()
})

test('brain dump count in the tab label; the switch remembers the tab', async () => {
  const user = await openTodo()
  const tab = screen.getByRole('button', { name: `Brain dump · ${data().dump.length}` })
  await user.click(tab)
  expect(data().settings.todoTab).toBe('dump')
  expect(screen.getByText('Anything that pops into your head. Get it out, sort it later.')).toBeInTheDocument()
  await user.click(screen.getByRole('button', { name: 'Areas' }))
  expect(data().settings.todoTab).toBe('areas')
})

test('new area appears with the first free colour', async () => {
  const user = await openTodo()
  const colour = nextColor(data())
  await user.click(screen.getByRole('button', { name: /New area/ }))
  const sheet = screen.getByRole('dialog', { name: 'New area' })
  await user.type(within(sheet).getByLabelText('Area name'), 'Music')
  await user.click(within(sheet).getByRole('button', { name: 'Create' }))
  const music = data().areas.at(-1)!
  expect(music).toMatchObject({ name: 'Music', color: colour })
  expect(folderNames()).toContain('Music')
  expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain('Area added')
})

test('empty area: "Write your first step below" and the add field is focused', async () => {
  const user = await openTodo()
  await user.click(screen.getByRole('button', { name: /New area/ }))
  await user.type(screen.getByLabelText('Area name'), 'Music{Enter}')
  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'New area' })).not.toBeInTheDocument())
  await user.click(folders().find((f) => f.textContent?.includes('Music'))!)
  await settled()
  expect(document.querySelector('.next b')).toHaveTextContent('Write your first step below')
  expect(screen.queryByRole('button', { name: /Hold to mark done/ })).not.toBeInTheDocument()
  await waitFor(() => expect(screen.getByLabelText('New step')).toHaveFocus())
})

test('edit area renames, recolours, sets keywords; archive hides the folder and pops back', async () => {
  const user = await openTodo()
  const gym = data().areas.find((a) => a.name === 'Gym')!
  await user.click(folders().find((f) => f.querySelector('b')?.textContent === 'Gym')!)
  await settled()
  await user.click(screen.getByRole('button', { name: 'Edit area' }))
  const sheet = screen.getByRole('dialog', { name: 'Edit area' })
  const name = within(sheet).getByLabelText('Area name')
  await user.clear(name)
  await user.type(name, 'Fitness')
  const kw = within(sheet).getByLabelText('Keywords')
  await user.clear(kw)
  await user.type(kw, 'run, Swim')
  await user.click(within(sheet).getByRole('button', { name: 'Colour #06B6D4' }))
  await user.click(within(sheet).getByRole('button', { name: 'Save' }))
  const after = data().areas.find((a) => a.id === gym.id)!
  expect(after.name).toBe('Fitness')
  expect(after.keywords).toEqual(['run', 'swim'])
  expect(after.color).toBe('#06B6D4')

  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Edit area' })).not.toBeInTheDocument())
  await user.click(screen.getByRole('button', { name: 'Edit area' }))
  await user.click(screen.getByRole('button', { name: 'Archive area' }))
  await user.click(screen.getByRole('button', { name: 'Archive Fitness? Its steps are kept.' }))
  await waitFor(() => expect(useApp.getState().ui.stack).toEqual([{ s: 'todo' }]))
  expect(data().areas.find((a) => a.id === gym.id)!.archived).toBe(true)
  await settled()
  expect(folderNames()).not.toContain('Fitness')
})

test('no axe violations', async () => {
  await openTodo()
  expect(await axe(last)).toHaveNoViolations()
})
