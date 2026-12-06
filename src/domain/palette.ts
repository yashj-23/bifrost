import type { AppState } from './types'

/** The 20 colours of the prototype's PALETTE, in order. */
export const PALETTE: readonly string[] = [
  '#3B82F6', '#8B5CF6', '#F97316', '#EC4899', '#06B6D4',
  '#22C55E', '#FACC15', '#F43F5E', '#A3E635', '#6366F1',
  '#D946EF', '#14B8A6', '#FB923C', '#0EA5E9', '#C084FC',
  '#10B981', '#FF5C8A', '#FDE047', '#7DD3FC', '#E11D48',
]

/**
 * The first palette colour not used by any area, identity, routine or folder
 * that isn't archived (case-insensitive). When all 20 are taken, the least-used
 * colour, earliest in the palette on a tie (TECH-DESIGN §3.3).
 */
export function nextColor(state: AppState): string {
  const uses = new Map<string, number>()
  const live = [
    ...state.areas.filter((a) => !a.archived),
    ...state.identities.filter((i) => !i.archived),
    ...state.routines.filter((r) => !r.archived),
    ...state.folders,
  ]
  for (const { color } of live) {
    const key = color.toUpperCase()
    uses.set(key, (uses.get(key) ?? 0) + 1)
  }
  let best = PALETTE[0]!
  let bestCount = Infinity
  for (const c of PALETTE) {
    const n = uses.get(c) ?? 0
    if (n < bestCount) {
      best = c
      bestCount = n
    }
  }
  return best
}
