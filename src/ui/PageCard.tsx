// A glowing page in the Home stack (prototype .pgc.glow). `go` gets the card element, the zoom's source rect.
import type { CSSProperties, ReactNode } from 'react'
import { cssVars } from './cssVars'
import './PageCard.css'

export interface PageCardProps {
  go: (from: HTMLElement) => void
  /** The page's glow colour (--a). */
  glow: string
  /** The accessible name: the section it opens. */
  title: string
  className?: string
  /** data-nav: the navKey of the route it opens, so pop() can find this card again after a re-render. */
  nav?: string
  /** On pointerdown: pre-render the page it opens (nav prepare()). */
  onPrepare?: () => void
  style?: CSSProperties
  children?: ReactNode
}

export function PageCard({ go, glow, title, className, nav, onPrepare, style, children }: PageCardProps) {
  return (
    <button
      type="button"
      className={`pgc glow${className ? ` ${className}` : ''}`}
      style={{ ...style, ...cssVars({ '--a': glow }) }}
      aria-label={title}
      data-nav={nav}
      onPointerDown={onPrepare}
      onClick={(e) => go(e.currentTarget)}
    >
      {children}
    </button>
  )
}
