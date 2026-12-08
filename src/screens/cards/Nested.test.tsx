// v0.7.0: folders inside folders (any depth), the long-press folder menu, and Play cards.
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { treeCards } from '../../domain/folders'
import { createSeed } from '../../domain/seed'
import { runBack } from '../../nav/back'
import { useApp } from '../../store/store'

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

async function playbook() {
  const user = userEvent.setup()
  const { container } = render(<App />)
  await user.click(screen.getByRole('button', { name: 'Playbook' }))
  await settled()
  return { user, container }
}

async function newFolderInside(user: ReturnType<typeof userEvent.setup>, name: string) {
  await user.type(screen.getByRole('textbox', { name: 'Folder name' }), name)
  await user.click(screen.getByRole('button', { name: 'Create' }))
}

test('long press a folder → New folder inside; the tile then counts it', async () => {
  const { user } = await playbook()
  fireEvent.contextMenu(within(top()).getByRole('button', { name: /Knowledge/ }))
  await user.click(screen.getByRole('button', { name: 'New folder inside' }))
  await newFolderInside(user, 'Physics')
  expect(folder('Physics')).toMatchObject({ parentId: folder('Knowledge').id, section: 'playbook' })
  expect(within(top()).getByRole('button', { name: /Knowledge/ })).toHaveTextContent('1 folder · 3 cards')
  expect(within(top()).queryByRole('button', { name: /Physics/ })).toBeNull()

  fireEvent.contextMenu(within(top()).getByRole('button', { name: /Knowledge/ }))
  await user.click(screen.getByRole('button', { name: 'New folder inside' }))
  await newFolderInside(user, 'Coding')
  expect(within(top()).getByRole('button', { name: /Knowledge/ })).toHaveTextContent('2 folders · 3 cards')
})

test('folders open inside folders, three deep, and Back climbs out one at a time', async () => {
  const { user, container } = await playbook()
  await user.click(within(top()).getByRole('button', { name: /Knowledge/ }))
  await settled()
  await user.click(within(top()).getByRole('button', { name: '+ New folder inside' }))
  await newFolderInside(user, 'Physics')
  await user.click(within(top()).getByRole('button', { name: /Physics/ }))
  await settled()
  expect(within(top()).getByText('Playbook · Knowledge')).toBeInTheDocument()
  await user.click(within(top()).getByRole('button', { name: '+ New folder inside' }))
  await newFolderInside(user, 'Mechanics')
  await user.click(within(top()).getByRole('button', { name: /Mechanics/ }))
  await settled()
  await user.type(within(top()).getByRole('textbox', { name: 'New card' }), 'v = u + a t{Enter}')
  expect(data().cards.find((c) => c.text === 'v = u + a t')!.folderId).toBe(folder('Mechanics').id)
  expect(useApp.getState().ui.stack).toHaveLength(4)
  expect(await axe(container)).toHaveNoViolations()

  await user.click(within(top()).getByRole('button', { name: 'Back' }))
  await settled()
  expect(within(top()).getByRole('heading', { name: 'Physics' })).toBeInTheDocument()
  expect(within(top()).getByRole('button', { name: /Mechanics/ })).toHaveTextContent('1 card')
})

test('Play shows the cards one by one; swipe goes back; Done closes', async () => {
  const { user } = await playbook()
  await user.click(within(top()).getByRole('button', { name: /Environment/ }))
  await settled()
  await user.click(within(top()).getByRole('button', { name: 'Play cards' }))
  const texts = treeCards(data(), folder('Environment').id).map((c) => c.text)
  const dialog = () => screen.getByRole('dialog', { name: 'Environment' })
  expect(dialog()).toHaveTextContent(texts[0]!)
  expect(dialog()).toHaveTextContent(`1 of ${texts.length}`)
  await user.click(within(dialog()).getByRole('button', { name: 'Next' }))
  expect(dialog()).toHaveTextContent(texts[1]!)
  fireEvent.pointerDown(dialog(), { clientX: 100 })
  fireEvent.pointerUp(dialog(), { clientX: 220 })
  expect(dialog()).toHaveTextContent(texts[0]!)
  await user.click(within(dialog()).getByRole('button', { name: 'Next' }))
  await user.click(within(dialog()).getByRole('button', { name: 'Next' }))
  await user.click(within(dialog()).getByRole('button', { name: 'Done' }))
  expect(screen.queryByRole('dialog')).toBeNull()
})

test('Android back closes Play', async () => {
  const { user } = await playbook()
  fireEvent.contextMenu(within(top()).getByRole('button', { name: /Rules/ }))
  await user.click(screen.getByRole('button', { name: 'Play cards' }))
  expect(screen.getByRole('dialog', { name: 'Rules' })).toBeInTheDocument()
  act(() => runBack(() => {}))
  expect(useApp.getState().ui.playing).toBeNull()
  expect(screen.queryByRole('dialog')).toBeNull()
  expect(useApp.getState().ui.stack).toHaveLength(1)
})

test('a folder with no cards anywhere inside has no Play', async () => {
  const { user } = await playbook()
  await user.click(within(top()).getByRole('button', { name: 'New folder' }))
  await newFolderInside(user, 'Empty one')
  await user.click(within(top()).getByRole('button', { name: /Empty one/ }))
  await settled()
  expect(within(top()).queryByRole('button', { name: 'Play cards' })).toBeNull()
})

test('a folder that only holds folders hides the card box until "+ New card here"', async () => {
  const { user } = await playbook()
  await user.click(within(top()).getByRole('button', { name: /Knowledge/ }))
  await settled()
  await user.click(within(top()).getByRole('button', { name: '+ New folder inside' }))
  await newFolderInside(user, 'Physics')
  // Knowledge has its own cards: the box stays.
  expect(within(top()).getByRole('textbox', { name: 'New card' })).toBeInTheDocument()
  await user.click(within(top()).getByRole('button', { name: /Physics/ }))
  await settled()
  // An empty folder still offers the box first.
  expect(within(top()).getByRole('textbox', { name: 'New card' })).toBeInTheDocument()
  await user.click(within(top()).getByRole('button', { name: '+ New folder inside' }))
  await newFolderInside(user, 'Mechanics')
  expect(within(top()).queryByRole('textbox', { name: 'New card' })).toBeNull()
  expect(within(top()).queryByText(/No cards yet/)).toBeNull()
  await user.click(within(top()).getByRole('button', { name: '+ New card here' }))
  await user.type(within(top()).getByRole('textbox', { name: 'New card' }), 'F = m a{Enter}')
  expect(data().cards.find((c) => c.text === 'F = m a')!.folderId).toBe(folder('Physics').id)
  expect(within(top()).getByRole('textbox', { name: 'New card' })).toBeInTheDocument()
})
