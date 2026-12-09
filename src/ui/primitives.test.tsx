import { act, fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import { PALETTE } from '../domain/palette'
import { useApp } from '../store/store'
import { readdirSync, readFileSync } from 'node:fs'
import { burst } from './Burst'
import { Chip } from './Chip'
import { Fab } from './Fab'
import { GlassFolder } from './GlassFolder'
import { HoldButton } from './HoldButton'
import { Icon, ICON_NAMES } from './Icon'
import { PageCard } from './PageCard'
import { Segmented } from './Segmented'
import { Swatches } from './Swatches'
import { Toast } from './Toast'
import { TopBar } from './TopBar'

// Vitest does not load CSS, so the stylesheets are read as text.
const css = (rel: string) => readFileSync(new URL(rel, import.meta.url), 'utf8')
const tokensCss = css('../styles/tokens.css')
const baseCss = css('../styles/base.css')
const glassCss = css('./GlassFolder.css')

beforeEach(() => useApp.setState((s) => ({ ui: { ...s.ui, toasts: [] } })))

test('GlassFolder is a button with an accessible name', async () => {
  const onOpen = vi.fn()
  const user = userEvent.setup()
  const { container } = render(
    <GlassFolder color="#3B82F6" icon="book" count="1/3" name="Study" line="Open Chapter 1, solve question 1" onOpen={onOpen} />,
  )
  const btn = screen.getByRole('button', { name: /Study/ })
  await user.click(btn)
  expect(onOpen).toHaveBeenCalledWith(btn)
  expect(await axe(container)).toHaveNoViolations()
})

test('GlassFolder with pics draws one photo per identity', async () => {
  const { container } = render(
    <GlassFolder color="#3B82F6" icon="book" count="2 identities" name="Study" line="Focused Student · Calm Learner" onOpen={() => {}}
      pics={[{ color: '#3B82F6' }, { color: '#06B6D4', photoId: null }]} />,
  )
  expect(container.querySelectorAll('.pp.pic')).toHaveLength(2)
  expect(await axe(container)).toHaveNoViolations()
})

test('PageCard is a button named by its title that calls go with itself', async () => {
  const go = vi.fn()
  const user = userEvent.setup()
  const { container } = render(<PageCard go={go} glow="#3B82F6" glow2="#22D3EE" title="To-do"><span className="ct">To-do</span></PageCard>)
  const btn = screen.getByRole('button', { name: 'To-do' })
  expect(btn.parentElement).toHaveClass('cw')
  expect(btn.parentElement).toHaveStyle({ '--a': '#3B82F6', '--b': '#22D3EE' })
  await user.click(btn)
  expect(go).toHaveBeenCalledWith(btn)
  expect(await axe(container)).toHaveNoViolations()
})

test('HoldButton fires onDone after a 650 ms hold', async () => {
  vi.useFakeTimers()
  try {
    const onDone = vi.fn()
    const { container } = render(<HoldButton label="Hold to mark done" onDone={onDone} accent="#3B82F6" />)
    const btn = screen.getByRole('button', { name: 'Hold to mark done' })
    fireEvent.pointerDown(btn)
    expect(btn).toHaveClass('holding')
    act(() => vi.advanceTimersByTime(650))
    expect(onDone).toHaveBeenCalledTimes(1)
    expect(btn).not.toHaveClass('holding')
    vi.useRealTimers()
    expect(await axe(container)).toHaveNoViolations()
  } finally {
    vi.useRealTimers()
  }
})

test('HoldButton can be held with the keyboard', () => {
  vi.useFakeTimers()
  try {
    const onDone = vi.fn()
    render(<HoldButton label="Hold to mark done" onDone={onDone} accent="#3B82F6" />)
    const btn = screen.getByRole('button', { name: 'Hold to mark done' })
    fireEvent.keyDown(btn, { key: ' ' })
    act(() => vi.advanceTimersByTime(650))
    expect(onDone).toHaveBeenCalledTimes(1)
  } finally {
    vi.useRealTimers()
  }
})

test('TopBar has a Back button, a heading and the small line', async () => {
  const onBack = vi.fn()
  const user = userEvent.setup()
  const { container } = render(<TopBar title="To-do" small="Today" onBack={onBack} />)
  expect(screen.getByRole('heading', { name: 'To-do' })).toBeInTheDocument()
  expect(screen.getByText('Today')).toBeInTheDocument()
  await user.click(screen.getByRole('button', { name: 'Back' }))
  expect(onBack).toHaveBeenCalledTimes(1)
  expect(await axe(container)).toHaveNoViolations()
})

test('Segmented marks the chosen option pressed', async () => {
  const onChange = vi.fn()
  const user = userEvent.setup()
  const { container } = render(
    <Segmented options={[{ value: 'dots', label: 'Dots' }, { value: 'pics', label: 'Flowers' }]} value="dots" onChange={onChange} />,
  )
  expect(screen.getByRole('button', { name: 'Dots' })).toHaveAttribute('aria-pressed', 'true')
  expect(screen.getByRole('button', { name: 'Flowers' })).toHaveAttribute('aria-pressed', 'false')
  await user.click(screen.getByRole('button', { name: 'Flowers' }))
  expect(onChange).toHaveBeenCalledWith('pics')
  expect(await axe(container)).toHaveNoViolations()
})

test('Chip is a toggle button', async () => {
  const onClick = vi.fn()
  const user = userEvent.setup()
  const { container } = render(<Chip pressed onClick={onClick}>Focused</Chip>)
  const btn = screen.getByRole('button', { name: 'Focused' })
  expect(btn).toHaveAttribute('aria-pressed', 'true')
  await user.click(btn)
  expect(onClick).toHaveBeenCalledTimes(1)
  expect(await axe(container)).toHaveNoViolations()
})

test('Swatches shows the 20 colours and picks one', async () => {
  const onPick = vi.fn()
  const user = userEvent.setup()
  const { container } = render(<Swatches value="#8B5CF6" onPick={onPick} />)
  const all = screen.getAllByRole('button', { name: /^Colour #/ })
  expect(all).toHaveLength(PALETTE.length)
  expect(screen.getByRole('button', { name: 'Colour #8B5CF6' })).toHaveAttribute('aria-pressed', 'true')
  await user.click(screen.getByRole('button', { name: 'Colour #F97316' }))
  expect(onPick).toHaveBeenCalledWith('#F97316')
  expect(await axe(container)).toHaveNoViolations()
})

test('Fab: a tap is Quick capture, a 650 ms hold is settings and not also a tap', async () => {
  const onTap = vi.fn()
  const onHold = vi.fn()
  const user = userEvent.setup()
  const { container } = render(<Fab onTap={onTap} onHold={onHold} />)
  const plus = screen.getByRole('button', { name: 'Quick capture. Hold for settings' })
  await user.click(plus)
  expect(onTap).toHaveBeenCalledTimes(1)
  expect(onHold).not.toHaveBeenCalled()

  fireEvent.pointerDown(plus)
  expect(plus).toHaveClass('holding')
  await act(() => new Promise((r) => setTimeout(r, 700)))
  fireEvent.pointerUp(plus)
  fireEvent.click(plus)
  expect(onHold).toHaveBeenCalledTimes(1)
  expect(onTap).toHaveBeenCalledTimes(1)
  expect(plus).not.toHaveClass('holding')

  fireEvent.pointerDown(plus) // a short press after a hold is a tap again
  fireEvent.pointerUp(plus)
  fireEvent.click(plus)
  expect(onTap).toHaveBeenCalledTimes(2)
  expect(await axe(container)).toHaveNoViolations()
})

test('review fix: + can be held from the keyboard (Space or Enter) to open settings; a short press is a tap', async () => {
  const onTap = vi.fn()
  const onHold = vi.fn()
  render(<Fab onTap={onTap} onHold={onHold} />)
  const plus = screen.getByRole('button', { name: 'Quick capture. Hold for settings' })
  fireEvent.keyDown(plus, { key: 'Enter' })
  expect(plus).toHaveClass('holding')
  await act(() => new Promise((r) => setTimeout(r, 700)))
  fireEvent.keyUp(plus, { key: 'Enter' })
  expect(onHold).toHaveBeenCalledTimes(1)
  expect(onTap).not.toHaveBeenCalled()

  fireEvent.keyDown(plus, { key: ' ' })
  fireEvent.keyUp(plus, { key: ' ' })
  expect(onTap).toHaveBeenCalledTimes(1)
  expect(onHold).toHaveBeenCalledTimes(1)
  expect(plus).not.toHaveClass('holding')
})

test('Icon draws every prototype icon, hidden from screen readers', async () => {
  const { container } = render(<>{ICON_NAMES.map((n) => <Icon key={n} name={n} />)}</>)
  const svgs = container.querySelectorAll('svg.i')
  expect(svgs).toHaveLength(ICON_NAMES.length)
  svgs.forEach((s) => {
    expect(s).toHaveAttribute('aria-hidden', 'true')
    expect(s.children.length).toBeGreaterThan(0)
  })
  expect(ICON_NAMES).toEqual(expect.arrayContaining(['back', 'check', 'plus', 'menu', 'book', 'shrink']))
  expect(await axe(container)).toHaveNoViolations()
})

test('Toast shows the newest store toast, then hides it', async () => {
  vi.useFakeTimers()
  try {
    const { container } = render(<Toast />)
    act(() => useApp.getState().toast('Saved'))
    expect(screen.getByRole('status')).toHaveTextContent('Saved')
    expect(screen.getByRole('status')).toHaveClass('on')
    act(() => vi.advanceTimersByTime(1700))
    expect(useApp.getState().ui.toasts).toEqual([])
    expect(screen.getByRole('status')).not.toHaveClass('on')
    vi.useRealTimers()
    expect(await axe(container)).toHaveNoViolations()
  } finally {
    vi.useRealTimers()
  }
})

test('burst adds 16 pieces and removes them when they finish', () => {
  const el = document.createElement('div')
  document.body.append(el)
  const finishers: (() => void)[] = []
  const animate = vi.fn(() => {
    const a = { onfinish: null as null | (() => void) }
    finishers.push(() => a.onfinish?.())
    return a as unknown as Animation
  })
  const orig = Element.prototype.animate
  Element.prototype.animate = animate as unknown as typeof orig
  try {
    burst(el, '#3B82F6')
    expect(document.querySelectorAll('.burst')).toHaveLength(16)
    const keys = new Set((animate.mock.calls as unknown as [Keyframe[]][]).flatMap(([kf]) => kf.flatMap((k) => Object.keys(k))))
    expect([...keys].every((k) => ['transform', 'opacity'].includes(k))).toBe(true)
    finishers.forEach((f) => f())
    expect(document.querySelectorAll('.burst')).toHaveLength(0)
  } finally {
    Element.prototype.animate = orig
    el.remove()
  }
})

test('tokens and base carry the prototype values', () => {
  expect(tokensCss).toContain('--E:cubic-bezier(.22,1,.36,1)')
  expect(tokensCss).toContain('--bg:#060608')
  expect(tokensCss).toContain('--card:#121217')
  expect(baseCss).toMatch(/prefers-reduced-motion/)
})

// v0.8 (docs/perf/m13.md): the folder glass is one look at all times, with no live blur and no fade, so nothing
// repaints when a zoom lands (that repaint stalled the M13 for 100-300 ms). v0.8.1: the frost is back as a picture
// (--frost, frost.ts) over the tint, which shows alone where there is no picture.
test('the glass folder front is its frosted papers as a picture over a tint, never a live blur', () => {
  const front = glassCss.match(/\.fd \.front\{([^}]*)\}/)
  expect(front![1]).toMatch(/background-color:color-mix\(in srgb,var\(--a\) \d+%,#[0-9a-f]{6}\)/i)
  expect(front![1]).toContain('var(--frost)')
  expect(front![1]).not.toContain('backdrop-filter')
  expect(front![1]).not.toContain('transition')
  expect(glassCss).not.toMatch(/\.(moving|prep) \.fd/)
})

test('GlassFolder hands its frost picture to the front', () => {
  const { container } = render(<GlassFolder color="#3B82F6" icon="book" count="1/3" name="Study" line="x" onOpen={() => {}} />)
  // jsdom has no 2D canvas: no picture, so the folder falls back to the tint.
  expect((container.querySelector('.fd') as HTMLElement).style.getPropertyValue('--frost')).toBe('')
})

// v0.8: no style may change when a layer starts or stops moving (.prep, .moving): each change repainted a whole page
// on the M13 at the tap and again when the zoom landed. Glass panels and Priorities rows are one flat look.
test('nothing looks different while a page is prepared or moving, and panels use no live blur', () => {
  const all = (dir: string): string[] =>
    readdirSync(dir, { withFileTypes: true }).flatMap((e) => (e.isDirectory() ? all(`${dir}/${e.name}`) : e.name.endsWith('.css') ? [`${dir}/${e.name}`] : []))
  for (const f of all('src')) expect(readFileSync(f, 'utf8'), f).not.toMatch(/\.(moving|prep) \./)
  const base = readFileSync('src/styles/base.css', 'utf8')
  const cards = readFileSync('src/screens/cards/cards.css', 'utf8')
  expect(base.match(/\.glass\{([^}]*)\}/)![1]).not.toContain('backdrop-filter')
  expect(cards.match(/\.prow\{([^}]*)\}/)![1]).not.toContain('backdrop-filter')
})

// The CSS minifier keeps only the LAST of backdrop-filter / -webkit-backdrop-filter.
// With the webkit one last, Chrome on Android got no blur at all. The minifier adds
// the prefix itself, so source CSS must never write it.
test('source CSS never writes -webkit-backdrop-filter', () => {
  const src = `${process.cwd()}/src/`
  const files = (readdirSync(src, { recursive: true }) as string[]).filter((f) => f.endsWith('.css'))
  const bad = files.filter((f) => readFileSync(src + f, 'utf8').includes('-webkit-backdrop-filter'))
  expect(files.length).toBeGreaterThan(3)
  expect(bad).toEqual([])
})

test('Fab: a key-up whose key went down elsewhere is not a tap (Enter that closed a sheet)', () => {
  const onTap = vi.fn()
  render(<Fab onTap={onTap} onHold={() => {}} />)
  const fab = screen.getByRole('button', { name: /Quick capture/ })
  fab.focus()
  fireEvent.keyUp(fab, { key: 'Enter' })
  expect(onTap).not.toHaveBeenCalled()
  fireEvent.keyDown(fab, { key: 'Enter' })
  fireEvent.keyUp(fab, { key: 'Enter' })
  expect(onTap).toHaveBeenCalledTimes(1)
})

test('every blur that turns off while moving is already off on the pre-drawn page (.prep)', () => {
  const src = `${process.cwd()}/src/`
  const files = (readdirSync(src, { recursive: true }) as string[]).filter((f) => f.endsWith('.css'))
  for (const f of files) {
    const text = readFileSync(src + f, 'utf8')
    for (const m of text.matchAll(/(^|[},])\.moving ([^{,]+)[{,]/g)) {
      if (/backdrop/.test(text.slice(m.index, text.indexOf('}', m.index)))) expect(text, f).toContain(`.prep ${m[2]!.trim()}`)
    }
  }
})
