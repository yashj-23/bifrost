// A glowing page in the Home stack (prototype .pgc.glow). `go` gets the card element, the zoom's source rect.
import type { ReactNode } from 'react'
import { cssVars } from './cssVars'
import './PageCard.css'

export interface PageCardProps {
  go: (from: HTMLElement) => void
  /** The page's glow colour (--a). */
  glow: string
  /** The accessible name: the section it opens. */
  title: string
  className?: string
  children?: ReactNode
}

export function PageCard({ go, glow, title, className, children }: PageCardProps) {
  return (
    <button
      type="button"
      className={`pgc glow${className ? ` ${className}` : ''}`}
      style={cssVars({ '--a': glow })}
      aria-label={title}
      onClick={(e) => go(e.currentTarget)}
    >
      {children}
    </button>
  )
}
