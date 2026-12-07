// One step (or routine) row: tap to tick. A long press (contextmenu: Android's long press, a right click, or the
// keyboard's menu key) opens its menu when onMenu is given.
import type { CSSProperties } from 'react'
import { cssVars } from '../../ui/cssVars'
import { Icon } from '../../ui/Icon'

export interface StepRowProps {
  text: string
  on: boolean
  onToggle: () => void
  onMenu?: () => void
  /** A small label above the text, e.g. "from past you". */
  tag?: string
  color?: string
}

export function StepRow({ text, on, onToggle, onMenu, tag, color }: StepRowProps) {
  const style: CSSProperties | undefined = color ? cssVars({ '--a': color }) : undefined
  return (
    <button
      type="button"
      className={`step${on ? ' on' : ''}`}
      style={style}
      aria-pressed={on}
      onClick={onToggle}
      onContextMenu={(e) => {
        e.preventDefault()
        onMenu?.()
      }}
    >
      <span className="tk">
        <Icon name="check" />
      </span>
      <span className="txt">
        {tag && <span className="tag">{tag}</span>}
        {text}
      </span>
    </button>
  )
}
