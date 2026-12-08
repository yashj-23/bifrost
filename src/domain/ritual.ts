// The morning ritual (plan 04, cut down on 2026-12-08): it opens only when tapped, so the one rule left is that
// Start marks it done for today. Skip changes nothing.
import type { AppState, DayKey } from './types'

export function finishRitual(s: AppState, today: DayKey): AppState {
  return { ...s, ritual: { ...s.ritual, doneOn: today } }
}
