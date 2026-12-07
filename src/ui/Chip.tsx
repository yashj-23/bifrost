// The prototype's .chip: a pill toggle, optionally led by a small identity photo.
import type { ReactNode } from 'react'
import type { Id } from '../domain/types'
import { Photo } from './PhotoRing'
import './Chip.css'

export interface ChipProps {
  pressed: boolean
  onClick: () => void
  children: ReactNode
  /** With a colour the chip leads with the identity's small photo (its gradient when it has none). */
  color?: string
  photoId?: Id | null
}

export function Chip({ pressed, onClick, children, color, photoId }: ChipProps) {
  return (
    <button type="button" className="chip" aria-pressed={pressed} onClick={onClick}>
      {color && <Photo photoId={photoId ?? null} color={color} />}
      {children}
    </button>
  )
}
