import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useApp } from '../store/store'
import type { Route } from './routes'
import { navKey } from './routes'
import { pop, prepare, push, Stack } from './Stack'

type Call = { el: Element; keyframes: Keyframe[]; resolve: () => void }
let calls: Call[]
/** When true, every animation finishes at once; otherwise it waits for its resolve(). */
let instant: boolean

beforeEach(() => {
  calls = []
  instant = true
  Element.prototype.animate = function (this: Element, keyframes: Keyframe[] | PropertyIndexedKeyframes | null) {
    let resolve = () => {}
    const finished = instant ? Promise.resolve() : new Promise<void>((r) => (resolve = r))
    calls.push({ el: this, keyframes: keyframes as Keyframe[], resolve })
    return { finished, cancel() {} } as unknown as Animation
  } as Element['animate']
  useApp.setState((s) => ({ ui: { ...s.ui, stack: [], moving: false, sheet: null, ritualOpen: false } }))
})

afterEach(() => {
  delete (Element.prototype as Partial<Element>).animate
})

const TODO: Route = { s: 'todo' }

function Page({ route }: { route: Route }) {
  if (!('s' in route)) return <h1>{`Page ${route.p}`}</h1>
  return (
    <>
      <h1>{`Section ${route.s}`}</h1>
      <button type="button" data-nav="notes" onClick={(e) => push({ p: 'notes' }, e.currentTarget)}>
        Notes folder
      </button>
    </>
  )
}

/** Home with one card; `version` re-creates the card element (a re-render with a new node). */
function Home({ version = 0 }: { version?: number }) {
  return (
    <button
      key={version}
      type="button"
      data-nav={navKey(TODO)}
      onPointerDown={() => prepare(TODO)}
      onClick={(e) => push(TODO, e.currentTarget)}
    >
      To-do card
    </button>
  )
}

function App({ version = 0 }: { version?: number }) {
  return <Stack home={<Home version={version} />} render={(r) => <Page route={r} />} />
}

const stackLength = () => useApp.getState().ui.stack.length

test('push then pop returns to home', async () => {
  const user = userEvent.setup()
  render(<App />)
  await user.click(screen.getByRole('button', { name: 'To-do card' }))
  expect(screen.getByRole('heading', { name: 'Section todo' })).toBeInTheDocument()
  expect(useApp.getState().ui.stack).toEqual([TODO])
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))

  act(() => pop())
  await waitFor(() => expect(stackLength()).toBe(0))
  expect(screen.queryByRole('heading', { name: 'Section todo' })).not.toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'To-do card' })).toBeVisible()
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
})

test('ignores taps while moving', async () => {
  instant = false
  render(<App />)
  const card = screen.getByRole('button', { name: 'To-do card' })
  // Two quick taps: the second lands before the first push has settled.
  fireEvent.click(card)
  fireEvent.click(card)
  expect(stackLength()).toBe(1)
  expect(screen.getAllByRole('heading', { name: 'Section todo' })).toHaveLength(1)
  // A tap on the new page's folder and a back while the zoom still runs are ignored too.
  fireEvent.click(screen.getByRole('button', { name: 'Notes folder' }))
  act(() => pop())
  expect(stackLength()).toBe(1)
  act(() => calls.forEach((c) => c.resolve()))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  expect(useApp.getState().ui.stack).toEqual([TODO])
})

test('zoom animates only transform and opacity', async () => {
  const user = userEvent.setup()
  render(<App />)
  await user.click(screen.getByRole('button', { name: 'To-do card' }))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  act(() => pop())
  await waitFor(() => expect(stackLength()).toBe(0))

  expect(calls.length).toBeGreaterThanOrEqual(6)
  const keys = new Set(calls.flatMap((c) => c.keyframes.flatMap((k) => Object.keys(k))))
  for (const k of keys) expect(['transform', 'opacity', 'offset', 'easing']).toContain(k)
  expect(keys).toContain('transform')
  expect(keys).toContain('opacity')
})

test('moving class is set during animation and removed after', async () => {
  instant = false
  const user = userEvent.setup()
  const { container } = render(<App />)
  await user.click(screen.getByRole('button', { name: 'To-do card' }))
  const layer = container.querySelector('.layer')
  expect(layer).toHaveClass('moving')
  expect(useApp.getState().ui.moving).toBe(true)

  act(() => calls.forEach((c) => c.resolve()))
  await waitFor(() => expect(layer).not.toHaveClass('moving'))
  expect(useApp.getState().ui.moving).toBe(false)
  expect(container.querySelector('.moving')).toBeNull()

  calls = []
  act(() => pop())
  expect(layer).toHaveClass('moving')
  expect(stackLength()).toBe(1)
  act(() => calls.forEach((c) => c.resolve()))
  await waitFor(() => expect(stackLength()).toBe(0))
  expect(container.querySelector('.moving')).toBeNull()
})

test('pop re-finds the source by data-nav after re-render and gives it the bounce', async () => {
  const user = userEvent.setup()
  const { rerender } = render(<App version={0} />)
  const first = screen.getByRole('button', { name: 'To-do card' })
  await user.click(first)
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))

  rerender(<App version={1} />)
  const second = screen.getByRole('button', { name: 'To-do card', hidden: true })
  expect(second).not.toBe(first)

  calls = []
  act(() => pop())
  await waitFor(() => expect(stackLength()).toBe(0))
  const bounce = calls.find((c) => c.el === second && c.keyframes.length === 3)
  expect(bounce?.keyframes).toEqual([{ transform: 'scale(.96)' }, { transform: 'scale(1.015)' }, { transform: 'none' }])
  expect(calls.some((c) => c.el === first)).toBe(false)
  expect(second.style.visibility).toBe('')
})

test('prepare renders the hidden layer with visibility:hidden', async () => {
  const user = userEvent.setup()
  render(<App />)
  act(() => prepare(TODO))
  // A visibility:hidden node has no accessible name, so find it by its text.
  const heading = screen.getByText('Section todo')
  const layer = heading.closest('.layer') as HTMLElement
  expect(layer.style.visibility).toBe('hidden')
  expect(screen.queryByRole('heading', { name: 'Section todo' })).toBeNull()
  expect(stackLength()).toBe(0)

  await user.click(screen.getByRole('button', { name: 'To-do card' }))
  expect(screen.getByRole('heading', { name: 'Section todo' })).toBe(heading)
  expect(layer.style.visibility).toBe('')
})

test('push throws in dev when a level would be skipped or a 4th added', async () => {
  render(<App />)
  const el = screen.getByRole('button', { name: 'To-do card' })
  expect(() => push({ p: 'notes' }, el)).toThrow()
  act(() => push(TODO, el))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  expect(() => push({ s: 'streaks' }, el)).toThrow()
  act(() => push({ p: 'notes' }, el))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  expect(() => push({ p: 'routines' }, el)).toThrow()
  expect(useApp.getState().ui.stack).toEqual([TODO, { p: 'notes' }])
})

test('a page layer carries the card colour as --a, never :root', async () => {
  const user = userEvent.setup()
  function Tinted() {
    return (
      <button type="button" style={{ ['--a' as string]: '#22C55E' }} data-nav="todo" onClick={(e) => push(TODO, e.currentTarget)}>
        Tinted
      </button>
    )
  }
  const { container } = render(<Stack home={<Tinted />} render={(r) => <Page route={r} />} />)
  await user.click(screen.getByRole('button', { name: 'Tinted' }))
  const layer = container.querySelector('.layer') as HTMLElement
  expect(layer.style.getPropertyValue('--a')).toBe('#22C55E')
  expect(document.documentElement.style.getPropertyValue('--a')).toBe('')
})
