// The prototype's .chip: a pill toggle, optionally led by a small identity photo.
import type { ReactNode } from 'react'
import { cssVars } from './cssVars'
import './Chip.css'

export interface ChipProps {
  pressed: boolean
  onClick: () => void
  children: ReactNode
  /** Colour of the small photo (--a); with `photo` the chip leads with it. */
  color?: string
  photo?: string | null
}

export function Chip({ pressed, onClick, children, color, photo }: ChipProps) {
  return (
    <button type="button" className="chip" aria-pressed={pressed} onClick={onClick}>
      {color && (
        <span
          className="ph"
          style={{ ...cssVars({ '--a': color }), ...(photo ? { backgroundImage: `url(${photo})` } : {}) }}
        />
      )}
      {children}
    </button>
  )
}
