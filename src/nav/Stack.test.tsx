import { readFileSync } from 'node:fs'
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
  useApp.setState((s) => ({ ui: { ...s.ui, stack: [], moving: false, sheet: null, playing: null } }))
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

function App({ version = 0, gone = false }: { version?: number; gone?: boolean }) {
  return <Stack home={gone ? <p>No cards</p> : <Home version={version} />} render={(r) => <Page route={r} />} />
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

  expect(calls.length).toBeGreaterThanOrEqual(5) // in: page + Home; out: page + Home + the card's bounce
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

test('pop closes without a zoom when its card is gone (an archived area), not into the top-left corner', async () => {
  const user = userEvent.setup()
  const { rerender } = render(<App />)
  await user.click(screen.getByRole('button', { name: 'To-do card' }))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  rerender(<App gone />)
  const home = document.querySelector<HTMLElement>('.view')!
  const cover = { cancel: vi.fn() }
  home.getAnimations = () => [cover as unknown as Animation]
  home.style.opacity = '0.5'

  calls = []
  act(() => pop())
  await waitFor(() => expect(stackLength()).toBe(0))
  expect(calls.some((c) => c.el.classList.contains('ghost'))).toBe(false)
  expect(cover.cancel).toHaveBeenCalled()
  expect(home.style.opacity).toBe('')
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
})

// v0.5.2: hidden by opacity (with will-change), not visibility, so the phone draws the page before the zoom starts
// instead of on its first frame.
test('prepare renders the hidden layer transparent, untouchable and out of the accessibility tree', async () => {
  const user = userEvent.setup()
  render(<App />)
  act(() => prepare(TODO))
  const heading = screen.getByText('Section todo')
  const layer = heading.closest('.layer') as HTMLElement
  expect(layer).toHaveClass('prep')
  expect(layer.style.visibility).toBe('')
  expect(layer).toHaveAttribute('aria-hidden', 'true')
  expect(layer).toHaveAttribute('inert')
  expect(screen.queryByRole('heading', { name: 'Section todo' })).toBeNull()
  expect(stackLength()).toBe(0)

  await user.click(screen.getByRole('button', { name: 'To-do card' }))
  expect(screen.getByRole('heading', { name: 'Section todo' })).toBe(heading)
  expect(layer).not.toHaveClass('prep')
})

test('the prepared layer is hidden by opacity, never by visibility', () => {
  const css = readFileSync(`${process.cwd()}/src/nav/Stack.css`, 'utf8')
  expect(css).toMatch(/\.layer\.prep\{[^}]*pointer-events:none/)
  // v0.8: nearly 0 (NEAR0 in zoom.ts), so Chrome still paints it.
  expect(css).toMatch(/\.layer\.prep>\.view\{[^}]*opacity:\.004/)
  expect(css).toMatch(/will-change:opacity/)
})

test('push throws in dev when a level would be skipped, or a non-folder goes past level 2', async () => {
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
  act(() => push({ p: 'folder', id: 'a' }, el))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  expect(useApp.getState().ui.stack).toHaveLength(3)
})

test('layers two or more under the top are hidden (deep); the one just under is not', async () => {
  render(<App />)
  const el = screen.getByRole('button', { name: 'To-do card' })
  act(() => push(TODO, el))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  act(() => push({ p: 'notes' }, el))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  act(() => push({ p: 'folder', id: 'a' }, el))
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
  const layers = document.querySelectorAll('.layer')
  expect(layers[0]).toHaveClass('deep')
  expect(layers[1]).not.toHaveClass('deep')
  expect(document.querySelector('.zstack > .view')).toHaveClass('deep')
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

test('pop measures the card after the shrunk layer underneath is let go, so the page lands on the real card', async () => {
  // Live (not cancelled) animations per element; Home's view is held at scale(.92) by zoomIn's fill-forwards.
  const live = new Map<Element, Set<Animation>>()
  Element.prototype.animate = function (this: Element, keyframes: Keyframe[] | PropertyIndexedKeyframes | null) {
    const set = live.get(this) ?? new Set<Animation>()
    live.set(this, set)
    const anim = { finished: Promise.resolve(), cancel: () => set.delete(anim) } as unknown as Animation
    set.add(anim)
    calls.push({ el: this, keyframes: keyframes as Keyframe[], resolve: () => {} })
    return anim
  } as Element['animate']
  Element.prototype.getAnimations = function (this: Element) {
    return [...(live.get(this) ?? [])]
  }
  const rect = (left: number, top: number, width: number, height: number) =>
    ({ left, top, width, height, right: left + width, bottom: top + height, x: left, y: top }) as DOMRect
  const getRect = Element.prototype.getBoundingClientRect
  Element.prototype.getBoundingClientRect = function (this: Element) {
    if (this.classList.contains('layer')) return rect(0, 0, 400, 800)
    if (this.getAttribute('data-nav') === navKey(TODO)) {
      const home = this.closest('.zstack > .view')
      const shrunk = home ? (live.get(home)?.size ?? 0) > 0 : false
      // Under a scale(.92) with origin 50% 30%: smaller and moved toward the origin.
      return shrunk ? rect(32 + 0.08 * 168, 400 - 0.08 * 160, 200 * 0.92, 100 * 0.92) : rect(40, 400, 200, 100)
    }
    return getRect.call(this)
  }
  try {
    const user = userEvent.setup()
    const { container } = render(<App />)
    await user.click(screen.getByRole('button', { name: 'To-do card' }))
    await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
    const homeView = container.querySelector('.zstack > .view') as HTMLElement
    expect(homeView.getAnimations()).toHaveLength(1)

    calls = []
    act(() => pop())
    await waitFor(() => expect(stackLength()).toBe(0))
    const page = calls.find((c) => c.el.classList.contains('view') && c.keyframes.length === 3)
    expect(page?.keyframes.at(-1)).toEqual({ transform: 'translate(40px, 400px) scale(0.5, 0.125)', opacity: 0 })
  } finally {
    Element.prototype.getBoundingClientRect = getRect
    delete (Element.prototype as Partial<Element>).getAnimations
  }
})
