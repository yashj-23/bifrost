// A glowing page in the Home stack (prototype .pgc.glow). `go` gets the card element, the zoom's source rect.
// v0.2.1 (Yash's picks G2 + B1): the light lives in the card's rim, and the .cw wrapper casts a blurred pool of the
// card's two colours onto the ground under it.
import type { CSSProperties, ReactNode } from 'react'
import { cssVars } from './cssVars'
import './PageCard.css'

export interface PageCardProps {
  go: (from: HTMLElement) => void
  /** The page's glow colour (--a). */
  glow: string
  /** The second hue of its rim and light pool (--b). */
  glow2: string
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

export function PageCard({ go, glow, glow2, title, className, nav, onPrepare, style, children }: PageCardProps) {
  return (
    <div className="cw" style={cssVars({ '--a': glow, '--b': glow2 })}>
      <button
        type="button"
        className={`pgc glow${className ? ` ${className}` : ''}`}
        style={style}
        aria-label={title}
        data-nav={nav}
        onPointerDown={onPrepare}
        onClick={(e) => go(e.currentTarget)}
      >
        {children}
      </button>
    </div>
  )
}
