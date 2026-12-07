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
