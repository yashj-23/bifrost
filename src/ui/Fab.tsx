// The round + button (prototype #fab): a tap is Quick capture; holding it 650 ms opens Settings (v0.2.1: the
// top-right menu button is gone). A ring fills while it is held.
import { useRef, type KeyboardEvent } from 'react'
import { Icon } from './Icon'
import { useHold } from './useHold'
import './Fab.css'

const isHoldKey = (e: KeyboardEvent) => e.key === ' ' || e.key === 'Enter'

export function Fab({ onTap, onHold }: { onTap: () => void; onHold: () => void }) {
  // The click that follows the release of a finished hold is not a tap.
  const held = useRef(false)
  // A key-up only counts when its key went down here: focus returning from a sheet closed with Enter must not reopen it.
  const keyDown = useRef(false)
  const h = useHold(() => {
    held.current = true
    onHold()
  })
  return (
    <button
      type="button"
      className={`fab${h.holding ? ' holding' : ''}`}
      aria-label="Quick capture. Hold for settings"
      onPointerDown={() => {
        held.current = false
        h.onPointerDown()
      }}
      onPointerUp={h.onPointerUp}
      onPointerLeave={h.onPointerLeave}
      onPointerCancel={h.onPointerCancel}
      // Keyboard and switch users hold Space or Enter (as HoldButton): a short press is a tap, a long one is settings.
      // The browser's own key click is prevented, so each press is counted once, here.
      onKeyDown={(e) => {
        if (!isHoldKey(e)) return
        e.preventDefault()
        if (e.repeat) return
        keyDown.current = true
        held.current = false
        h.onPointerDown()
      }}
      onKeyUp={(e) => {
        if (!isHoldKey(e) || !keyDown.current) return
        keyDown.current = false
        e.preventDefault()
        h.onPointerUp()
        if (held.current) held.current = false
        else onTap()
      }}
      onBlur={() => {
        keyDown.current = false
        h.onPointerCancel()
      }}
      onContextMenu={(e) => e.preventDefault()}
      onClick={() => {
        if (held.current) held.current = false
        else onTap()
      }}
    >
      <Icon name="plus" />
      <svg className="ring" viewBox="0 0 72 72" aria-hidden="true">
        <circle cx="36" cy="36" r="33" />
      </svg>
    </button>
  )
}
