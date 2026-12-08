// A how-to line that shows when its page opens and fades out after about 3.5 s (pure CSS, so no timers).
import type { CSSProperties, ReactNode } from 'react'
import './Hint.css'

export function Hint({ children, style }: { children: ReactNode; style?: CSSProperties }) {
  return (
    <p className="intro hint" style={style}>
      {children}
    </p>
  )
}
