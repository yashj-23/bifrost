import type { CSSProperties } from 'react'

/** Inline CSS custom properties ({ '--a': '#3B82F6' }) typed as a style. Theme vars go on the element, never :root. */
export function cssVars(v: Record<`--${string}`, string>): CSSProperties {
  return v as CSSProperties
}
