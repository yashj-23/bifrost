import { render, screen } from '@testing-library/react'
import { useRef } from 'react'
import { usePinch } from './usePinch'

function Page({ onClose }: { onClose: () => void }) {
  const ref = useRef<HTMLDivElement>(null)
  usePinch(ref, onClose)
  return <div ref={ref} data-testid="view" />
}

/** A synthetic touch event with the given finger positions (jsdom has no Touch constructor). */
function touch(el: Element, type: string, xs: number[]): void {
  const e = new Event(type, { bubbles: true, cancelable: true })
  Object.defineProperty(e, 'touches', { value: xs.map((x) => ({ clientX: x, clientY: 0 })) })
  el.dispatchEvent(e)
}

/** Two fingers start 100 px apart, end `end` px apart, then lift. */
function pinch(el: Element, end: number): void {
  touch(el, 'touchstart', [0, 100])
  touch(el, 'touchmove', [0, end])
  touch(el, 'touchend', [])
}

let animate: ReturnType<typeof vi.fn>

beforeEach(() => {
  animate = vi.fn(() => ({ finished: Promise.resolve(), cancel() {} }))
  Element.prototype.animate = animate as unknown as Element['animate']
})

afterEach(() => {
  delete (Element.prototype as Partial<Element>).animate
})

test('pinch closes below 0.88, springs back at 0.9', () => {
  const onClose = vi.fn()
  render(<Page onClose={onClose} />)
  const view = screen.getByTestId('view')

  pinch(view, 90)
  expect(onClose).not.toHaveBeenCalled()
  expect(animate).toHaveBeenCalledTimes(1)
  expect(animate.mock.calls[0]?.[0]).toEqual([{ transform: 'scale(0.9)' }, { transform: 'none' }])
  expect(view.style.transform).toBe('')

  pinch(view, 87)
  expect(onClose).toHaveBeenCalledTimes(1)
})

test('the view follows the fingers between 0.7 and 1', () => {
  render(<Page onClose={() => {}} />)
  const view = screen.getByTestId('view')
  touch(view, 'touchstart', [0, 100])
  touch(view, 'touchmove', [0, 80])
  expect(view.style.transform).toBe('scale(0.8)')
  touch(view, 'touchmove', [0, 40])
  expect(view.style.transform).toBe('scale(0.7)')
  touch(view, 'touchmove', [0, 140])
  expect(view.style.transform).toBe('scale(1)')
})

test('one finger never pinches', () => {
  const onClose = vi.fn()
  render(<Page onClose={onClose} />)
  const view = screen.getByTestId('view')
  touch(view, 'touchstart', [0])
  touch(view, 'touchmove', [50])
  touch(view, 'touchend', [])
  expect(onClose).not.toHaveBeenCalled()
  expect(view.style.transform).toBe('')
})

test('trackpad pinch (ctrl+wheel) closes below 0.9', () => {
  vi.useFakeTimers()
  try {
    const onClose = vi.fn()
    render(<Page onClose={onClose} />)
    const view = screen.getByTestId('view')
    const wheel = (dy: number) => view.dispatchEvent(new WheelEvent('wheel', { deltaY: dy, ctrlKey: true, cancelable: true }))
    wheel(5)
    vi.advanceTimersByTime(200)
    expect(onClose).not.toHaveBeenCalled()
    expect(view.style.transform).toBe('')
    wheel(6)
    wheel(6)
    vi.advanceTimersByTime(200)
    expect(onClose).toHaveBeenCalledTimes(1)
  } finally {
    vi.useRealTimers()
  }
})

function Live(props: { onClose: () => void; onProgress: (q: number) => void; onSpringBack: () => void }) {
  const ref = useRef<HTMLDivElement>(null)
  usePinch(ref, props.onClose, { origin: () => ({ x: 120, y: 300 }), onProgress: props.onProgress, onSpringBack: props.onSpringBack })
  return <div ref={ref} data-testid="view" />
}

test('v0.2.1 live pinch: shrinks toward its card, rounds its corners, drives the layer underneath', async () => {
  const onProgress = vi.fn()
  const onSpringBack = vi.fn()
  render(<Live onClose={() => {}} onProgress={onProgress} onSpringBack={onSpringBack} />)
  const view = screen.getByTestId('view')
  touch(view, 'touchstart', [0, 100])
  expect(view.style.transformOrigin).toBe('120px 300px')
  expect(view).toHaveClass('pinching')
  touch(view, 'touchmove', [0, 85])
  expect(view.style.transform).toBe('scale(0.85)')
  expect(onProgress).toHaveBeenLastCalledWith(expect.closeTo(0.5, 5))
  touch(view, 'touchmove', [0, 40])
  expect(onProgress).toHaveBeenLastCalledWith(1)
  touch(view, 'touchmove', [0, 95])
  touch(view, 'touchend', [])
  expect(onSpringBack).toHaveBeenCalledTimes(1)
  await Promise.resolve()
  await Promise.resolve()
  expect(view).not.toHaveClass('pinching')
  expect(view.style.transformOrigin).toBe('')
})

test('review fix: a pinch the stack cannot take now (no origin, e.g. mid-zoom) is ignored, never left half-shrunk', () => {
  const onClose = vi.fn()
  function Busy() {
    const ref = useRef<HTMLDivElement>(null)
    usePinch(ref, onClose, { origin: () => null, onProgress: () => {}, onSpringBack: () => {} })
    return <div ref={ref} data-testid="view" />
  }
  render(<Busy />)
  const view = screen.getByTestId('view')
  pinch(view, 70)
  expect(view.style.transform).toBe('')
  expect(view).not.toHaveClass('pinching')
  expect(onClose).not.toHaveBeenCalled()
  view.dispatchEvent(new WheelEvent('wheel', { deltaY: 20, ctrlKey: true, cancelable: true }))
  expect(view.style.transform).toBe('')
})
