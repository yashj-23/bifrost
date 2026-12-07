// The prototype's topbar(): a round Back button, the small line above the title, and an optional right slot.
import type { ReactNode } from 'react'
import { Icon } from './Icon'
import './TopBar.css'

export interface TopBarProps {
  title: string
  small: string
  right?: ReactNode
  onBack: () => void
}

export function TopBar({ title, small, right, onBack }: TopBarProps) {
  return (
    <div className="top">
      <button type="button" className="ib" aria-label="Back" onClick={onBack}>
        <Icon name="back" />
      </button>
      <div className="t">
        <small>{small}</small>
        <h2>{title}</h2>
      </div>
      {right}
    </div>
  )
}
