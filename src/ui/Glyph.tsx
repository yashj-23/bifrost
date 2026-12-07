// One day's growth stage (prototype glyph()): a <use> of the g0–g4 symbols, drawn in `color`.
import type { Level } from '../domain/streaks'

export function Glyph({ level, color }: { level: Level; color: string }) {
  return (
    <svg width="100%" height="100%" style={{ display: 'block', color }} aria-hidden="true">
      <use href={`#g${level}`} />
    </svg>
  )
}
