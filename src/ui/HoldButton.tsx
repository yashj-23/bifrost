// The prototype's .hold button: hold 650 ms to confirm; the white fill sweeps across while held.
import type { KeyboardEvent } from 'react'
import { cssVars } from './cssVars'
import { Icon } from './Icon'
import { useHold } from './useHold'
import './HoldButton.css'

export interface HoldButtonProps {
  label: string
  onDone: () => void
  accent: string
}

const isHoldKey = (e: KeyboardEvent) => e.key === ' ' || e.key === 'Enter'

export function HoldButton({ label, onDone, accent }: HoldButtonProps) {
  const h = useHold(onDone)
  return (
    <button
      type="button"
      className={`hold${h.holding ? ' holding' : ''}`}
      style={cssVars({ '--a': accent })}
      onPointerDown={h.onPointerDown}
      onPointerUp={h.onPointerUp}
      onPointerLeave={h.onPointerLeave}
      onPointerCancel={h.onPointerCancel}
      onKeyDown={(e) => {
        if (!isHoldKey(e) || e.repeat) return
        e.preventDefault()
        h.onPointerDown()
      }}
      onKeyUp={(e) => {
        if (isHoldKey(e)) h.onPointerUp()
      }}
      onBlur={h.onPointerCancel}
      onContextMenu={(e) => e.preventDefault()}
    >
      <span>{label}</span>
      <Icon name="check" />
    </button>
  )
}
