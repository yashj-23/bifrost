import { act, fireEvent, render, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import type { Feedback } from '../feedback/feedback'
import { FeedbackProvider } from './feedbackContext'
import { useHold } from './useHold'

function spyFeedback() {
  const cancel = vi.fn()
  const fb: Feedback = { play: vi.fn(), hold: vi.fn(() => cancel), warm: vi.fn() }
  return { fb, cancel }
}

function Probe({ onDone }: { onDone: () => void }) {
  const h = useHold(onDone)
  return (
    <button
      type="button"
      onPointerDown={h.onPointerDown}
      onPointerUp={h.onPointerUp}
      onPointerLeave={h.onPointerLeave}
      onPointerCancel={h.onPointerCancel}
      data-holding={h.holding}
    >
      Hold
    </button>
  )
}

function setup() {
  const onDone = vi.fn()
  const { fb, cancel } = spyFeedback()
  const wrap = ({ children }: { children: ReactNode }) => <FeedbackProvider value={fb}>{children}</FeedbackProvider>
  render(<Probe onDone={onDone} />, { wrapper: wrap })
  return { onDone, fb, cancel, btn: screen.getByRole('button', { name: 'Hold' }) }
}

beforeEach(() => vi.useFakeTimers())
afterEach(() => vi.useRealTimers())

test('hold fires after 650 ms', () => {
  const { onDone, fb, btn } = setup()
  fireEvent.pointerDown(btn)
  expect(fb.hold).toHaveBeenCalledTimes(1)
  expect(btn).toHaveAttribute('data-holding', 'true')
  act(() => vi.advanceTimersByTime(649))
  expect(onDone).not.toHaveBeenCalled()
  act(() => vi.advanceTimersByTime(1))
  expect(onDone).toHaveBeenCalledTimes(1)
  expect(btn).toHaveAttribute('data-holding', 'false')
})

test('release at 400 ms → no fire', () => {
  const { onDone, cancel, btn } = setup()
  fireEvent.pointerDown(btn)
  act(() => vi.advanceTimersByTime(400))
  fireEvent.pointerUp(btn)
  expect(cancel).toHaveBeenCalled()
  act(() => vi.advanceTimersByTime(2000))
  expect(onDone).not.toHaveBeenCalled()
  expect(btn).toHaveAttribute('data-holding', 'false')
})

test('pointerleave cancels', () => {
  const { onDone, cancel, btn } = setup()
  fireEvent.pointerDown(btn)
  act(() => vi.advanceTimersByTime(300))
  fireEvent.pointerLeave(btn)
  expect(cancel).toHaveBeenCalled()
  act(() => vi.advanceTimersByTime(2000))
  expect(onDone).not.toHaveBeenCalled()
})

test('fires once even if held 2 s', () => {
  const { onDone, btn } = setup()
  fireEvent.pointerDown(btn)
  act(() => vi.advanceTimersByTime(2000))
  fireEvent.pointerUp(btn)
  act(() => vi.advanceTimersByTime(2000))
  expect(onDone).toHaveBeenCalledTimes(1)
})
