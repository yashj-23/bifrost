// Slice C Task 7: the identity page (level 3): 4 hold tiles, the photo ring, chips, the hero link from an area.
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { ticksOf } from '../../domain/identities'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'
import { FULL_FLOWER } from './IdentityPage'

vi.mock('./photo', async (orig) => {
  const real = await orig<typeof import('./photo')>()
  return {
    ...real,
    resizePhoto: vi.fn(async (f: Blob) => {
      if ((f as File).name?.endsWith('.heic')) throw new real.PhotoError()
      return new Blob(['small'], { type: 'image/jpeg' })
    }),
  }
})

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
const byName = (n: string) => data().identities.find((i) => i.name === n)!
const toasts = () => useApp.getState().ui.toasts.map((t) => t.text)
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const page = () => document.querySelectorAll<HTMLElement>('.layer')[1]!
const tile = (name: string) => within(page()).getByRole('button', { name: new RegExp(`^${name}:`) })
const lit = () => [...page().querySelectorAll('.pr .arc path')].filter((p) => p.getAttribute('stroke') !== '#ffffff1f').length

let container: HTMLElement
async function openIdentity(folder: string) {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'Identity' }))
  await settled()
  const f = within(document.querySelector<HTMLElement>('.layer .folders')!)
    .getAllByRole('button')
    .find((b) => b.querySelector('b')?.textContent === folder)!
  await user.click(f)
  await settled()
  return user
}

async function hold(btn: HTMLElement, pressed: boolean) {
  fireEvent.keyDown(btn, { key: ' ' })
  await waitFor(() => expect(btn).toHaveAttribute('aria-pressed', String(pressed)), { timeout: 2000 })
  fireEvent.keyUp(btn, { key: ' ' })
}

test('the page shows the header, I am, Day and the 4 tiles with their first lines', async () => {
  await openIdentity('Coding')
  const i = byName('Independent Engineer')
  expect(within(page()).getByRole('heading', { name: 'Independent Engineer' })).toBeInTheDocument()
  expect(page()).toHaveTextContent('Coding · identity')
  expect(page()).toHaveTextContent(i.iam)
  expect(page().querySelector('.mh')).toHaveTextContent('Day 0 · best 0')
  expect(tile('Behavior')).toHaveTextContent(i.lists.behavior[0]!)
  expect(within(page()).getByRole('group', { name: 'Last 31 days' })).toBeInTheDocument()
  expect(within(page()).queryByRole('group', { name: 'Identities in this area' })).not.toBeInTheDocument()
})

test('hold a tile ticks and lights the arc', async () => {
  await openIdentity('Coding')
  const id = byName('Independent Engineer').id
  expect(lit()).toBe(0)
  await hold(tile('Choice'), true)
  expect(ticksOf(data(), id, TODAY)).toEqual([false, true, false, false])
  expect(lit()).toBe(1)
  expect(page().querySelector('.mh')).toHaveTextContent('Day 1 · best 1')
  expect(within(page()).getByRole('img', { name: /· 1 · sprout$/ })).toHaveClass('t')
})

test('fourth tick shows the full-flower toast', async () => {
  await openIdentity('Coding')
  for (const n of ['Thought', 'Choice', 'Behavior']) await hold(tile(n), true)
  expect(toasts()).not.toContain(FULL_FLOWER)
  await hold(tile('Feeling'), true)
  expect(toasts()).toContain(FULL_FLOWER)
  expect(lit()).toBe(4)
})

test('hold again unticks', async () => {
  await openIdentity('Coding')
  await hold(tile('Thought'), true)
  await hold(tile('Thought'), false)
  expect(ticksOf(data(), byName('Independent Engineer').id, TODAY)).toEqual([false, false, false, false])
  expect(lit()).toBe(0)
})

test('chips switch identity and keep the depth', async () => {
  const user = await openIdentity('Study')
  const chips = within(page()).getByRole('group', { name: 'Identities in this area' })
  expect(within(chips).getByRole('button', { name: /Focused/ })).toHaveAttribute('aria-pressed', 'true')
  await user.click(within(chips).getByRole('button', { name: /Calm/ }))
  await waitFor(() => expect(within(page()).getByRole('heading', { name: 'Calm Learner' })).toBeInTheDocument())
  expect(useApp.getState().ui.stack).toEqual([{ s: 'identity' }, { p: 'identity', id: byName('Calm Learner').id }])
})

test('photo pick stores and shows; a bad photo shows the toast', async () => {
  vi.stubGlobal('URL', Object.assign(URL, { createObjectURL: () => 'blob:face', revokeObjectURL: () => {} }))
  const user = await openIdentity('Coding')
  const input = page().querySelector<HTMLInputElement>('.pr input[type=file]')!
  expect(input).toHaveAttribute('accept', 'image/*')
  await user.upload(input, new File(['x'], 'face.jpg', { type: 'image/jpeg' }))
  await waitFor(() => expect(byName('Independent Engineer').photoId).not.toBeNull())
  await waitFor(() => expect(page().querySelector<HTMLElement>('.pr .ph')!.style.backgroundImage).toContain('blob:face'))
  const before = byName('Independent Engineer').photoId
  await user.upload(input, new File(['x'], 'broken.heic', { type: 'image/heic' }))
  await waitFor(() => expect(toasts()).toContain("Couldn't read that photo. Try another one."))
  expect(byName('Independent Engineer').photoId).toBe(before)
  vi.unstubAllGlobals()
})

test('remove photo goes back to the gradient, with Undo', async () => {
  vi.stubGlobal('URL', Object.assign(URL, { createObjectURL: () => 'blob:face', revokeObjectURL: () => {} }))
  const user = await openIdentity('Coding')
  expect(within(page()).queryByRole('button', { name: 'Remove photo' })).toBeNull()
  await user.upload(page().querySelector<HTMLInputElement>('.pr input[type=file]')!, new File(['x'], 'face.jpg', { type: 'image/jpeg' }))
  await waitFor(() => expect(byName('Independent Engineer').photoId).not.toBeNull())
  const photo = byName('Independent Engineer').photoId
  await user.click(within(page()).getByRole('button', { name: 'Remove photo' }))
  expect(byName('Independent Engineer').photoId).toBeNull()
  await waitFor(() => expect(page().querySelector<HTMLElement>('.pr .ph')!.style.backgroundImage).not.toContain('blob:'))
  const t = useApp.getState().ui.toasts.at(-1)!
  expect(t.text).toBe('Photo removed')
  t.action!.run()
  expect(byName('Independent Engineer').photoId).toBe(photo)
  vi.unstubAllGlobals()
})

test('hero line from area page opens identity at depth 3', async () => {
  const user = userEvent.setup()
  render(<App />)
  await user.click(screen.getByRole('button', { name: 'To-do' }))
  await settled()
  const coding = data().areas.find((a) => a.name === 'Coding')!
  await user.click(document.querySelector<HTMLElement>(`[data-nav="area:${coding.id}"]`)!)
  await settled()
  await user.click(within(page()).getByRole('button', { name: byName('Independent Engineer').iam }))
  await waitFor(() => expect(within(page()).getByRole('heading', { name: 'Independent Engineer' })).toBeInTheDocument())
  expect(useApp.getState().ui.stack).toHaveLength(2)
  expect(useApp.getState().ui.stack[1]).toEqual({ p: 'identity', id: byName('Independent Engineer').id })
})

function tap(btn: HTMLElement) {
  fireEvent.pointerDown(btn)
  fireEvent.pointerUp(btn)
  fireEvent.click(btn, { detail: 1 })
}
const sheet = () => document.querySelector<HTMLElement>('.sheet.on')

test('double-tap a tile shows every line of that list; one tap does nothing', async () => {
  useApp.setState((s) => ({
    data: { ...s.data, identities: s.data.identities.map((i) => (i.name === 'Independent Engineer' ? { ...i, lists: { ...i.lists, thought: ['One', 'Two', 'Three'] } } : i)) },
  }))
  await openIdentity('Coding')
  expect(tile('Thought')).toHaveTextContent('+2')
  expect(tile('Choice')).toHaveTextContent('+1')
  expect(tile('Feeling')).not.toHaveTextContent(/\+\d/)
  tap(tile('Thought'))
  expect(sheet()).toBeNull()
  tap(tile('Thought'))
  await waitFor(() => expect(sheet()).not.toBeNull())
  const s = within(sheet()!)
  expect(s.getByRole('heading', { name: 'Thought cues' })).toBeInTheDocument()
  expect(s.getAllByRole('listitem').map((li) => li.textContent)).toEqual(['One', 'Two', 'Three'])
  expect(ticksOf(data(), byName('Independent Engineer').id, TODAY)).toEqual([false, false, false, false])
})

test('a long press then one tap is not a double-tap', async () => {
  await openIdentity('Coding')
  const t = tile('Thought')
  let now = 1_000_000
  const spy = vi.spyOn(Date, 'now').mockImplementation(() => now)
  fireEvent.pointerDown(t)
  now += 700
  fireEvent.pointerUp(t)
  fireEvent.click(t, { detail: 1 })
  now += 100
  tap(t)
  spy.mockRestore()
  expect(sheet()).toBeNull()
})

test('the list view opens Edit', async () => {
  const user = await openIdentity('Coding')
  tap(tile('Feeling'))
  tap(tile('Feeling'))
  await waitFor(() => expect(sheet()).not.toBeNull())
  await user.click(within(sheet()!).getByRole('button', { name: 'Edit' }))
  await waitFor(() => expect(within(sheet()!).getByRole('heading', { name: 'Edit identity' })).toBeInTheDocument())
})

test('the slab says how to read all lines', async () => {
  await openIdentity('Coding')
  expect(page()).toHaveTextContent('hold to tick · double-tap to read all')
})

test('no axe violations', async () => {
  await openIdentity('Study')
  expect(await axe(container)).toHaveNoViolations()
})
