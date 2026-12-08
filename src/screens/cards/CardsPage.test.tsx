// Slice D Task 3: Playbook section, the shared cards page, card and folder sheets.
import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { removeFolderWithUndo } from '../../domain/overview'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'
import { CardsPage } from './CardsPage'

const NOW = new Date(2026, 11, 8, 10)

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], playing: null },
  }))
})

const data = () => useApp.getState().data
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const top = () => [...document.querySelectorAll<HTMLElement>('.layer')].at(-1)!
const folder = (name: string) => data().folders.find((f) => f.name === name)!
const cardsIn = (name: string) => data().cards.filter((c) => c.folderId === folder(name).id).sort((a, b) => a.order - b.order)
const toast = (text: string) => useApp.getState().ui.toasts.find((t) => t.text === text)

async function openFolder(name: string) {
  const user = userEvent.setup()
  render(<App />)
  await user.click(screen.getByRole('button', { name: 'Playbook' }))
  await settled()
  await user.click(document.querySelector<HTMLElement>(`[data-nav="folder:${folder(name).id}"]`)!)
  await settled()
  return user
}

test('the Playbook section shows each folder with its count and first card', async () => {
  const user = userEvent.setup()
  const { container } = render(<App />)
  await user.click(screen.getByRole('button', { name: 'Playbook' }))
  await settled()
  const env = within(top()).getByRole('button', { name: /Environment/ })
  expect(env).toHaveTextContent('3 cards')
  expect(env).toHaveTextContent('Work at the desk, never on the bed.')
  expect(await axe(container)).toHaveNoViolations()
})

test('write a card: it goes on top', async () => {
  const user = await openFolder('Environment')
  await user.type(within(top()).getByRole('textbox', { name: 'New card' }), 'Lights on, music off{Enter}')
  expect(cardsIn('Environment')[0]!.text).toBe('Lights on, music off')
  expect(within(top()).getAllByRole('button', { name: /./ }).find((b) => b.classList.contains('rule'))).toHaveTextContent('Lights on, music off')
})

test('tap a card to edit it', async () => {
  const user = await openFolder('Environment')
  await user.click(within(top()).getByRole('button', { name: 'Work at the desk, never on the bed.' }))
  const box = screen.getByRole('textbox', { name: 'Card text' })
  await user.clear(box)
  await user.type(box, 'Desk only')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(cardsIn('Environment')[0]!.text).toBe('Desk only')
})

test('delete a card, then Undo brings it back in place', async () => {
  const user = await openFolder('Environment')
  const before = cardsIn('Environment').map((c) => c.id)
  await user.click(within(top()).getByRole('button', { name: 'Phone in another room while studying.' }))
  await user.click(screen.getByRole('button', { name: 'Delete card' }))
  expect(cardsIn('Environment')).toHaveLength(2)
  toast('Card deleted')!.action!.run()
  expect(cardsIn('Environment').map((c) => c.id)).toEqual(before)
})

test('new folder from the dashed folder', async () => {
  const user = userEvent.setup()
  render(<App />)
  await user.click(screen.getByRole('button', { name: 'Playbook' }))
  await settled()
  await user.click(within(top()).getByRole('button', { name: 'New folder' }))
  await user.type(screen.getByRole('textbox', { name: 'Folder name' }), 'Exams')
  await user.click(screen.getByRole('button', { name: 'Create' }))
  expect(folder('Exams').section).toBe('playbook')
  expect(within(top()).getByRole('button', { name: /Exams/ })).toHaveTextContent('Empty')
})

test('rename a folder with the pen; delete asks once, goes back, and Undo restores it with its cards', async () => {
  const user = await openFolder('Knowledge')
  const id = folder('Knowledge').id
  const n = cardsIn('Knowledge').length
  await user.click(within(top()).getByRole('button', { name: 'Edit folder' }))
  const name = screen.getByRole('textbox', { name: 'Folder name' })
  await user.clear(name)
  await user.type(name, 'Learned')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(folder('Learned').id).toBe(id)

  await user.click(within(top()).getByRole('button', { name: 'Edit folder' }))
  await user.click(screen.getByRole('button', { name: 'Delete folder' }))
  expect(data().folders.some((f) => f.id === id)).toBe(true)
  await user.click(screen.getByRole('button', { name: 'Delete Learned and everything in it?' }))
  expect(data().folders.some((f) => f.id === id)).toBe(false)
  await settled()
  expect(useApp.getState().ui.stack).toHaveLength(1)
  toast('Folder deleted')!.action!.run()
  expect(cardsIn('Learned')).toHaveLength(n)
})

test('a deleted folder keeps its page drawn while it zooms away', () => {
  const env = folder('Environment')
  render(<CardsPage folderId={env.id} />)
  act(() => useApp.getState().act((s) => removeFolderWithUndo(s, env.id).state))
  expect(screen.getByRole('heading', { name: 'Environment' })).toBeInTheDocument()
  expect(screen.getByText('Work at the desk, never on the bed.')).toBeInTheDocument()
})

test('the how-to line fades out (it is a Hint)', async () => {
  await openFolder('Environment')
  expect(within(top()).getByText('Tap a card to edit or delete it.')).toHaveClass('hint')
})
