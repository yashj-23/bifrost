// Test helper: gives an identity a streak run ending on TODAY (2026-12-08).
import { addDays } from '../domain/dates'
import type { AppState, Ticks } from '../domain/types'

const TODAY = '2026-12-08'

/** `name` gets `days` days ending today: the newest `hi` days at level 3, the rest at level 1. */
export function withRun(s: AppState, name: string, days: number, hi: number): AppState {
  const i = s.identities.find((x) => x.name === name)!
  const log: Record<string, Ticks> = {}
  for (let k = 0; k < days; k++) log[addDays(TODAY, -k)] = k < hi ? [true, true, true, false] : [true, false, false, false]
  return {
    ...s,
    identities: s.identities.map((x) => (x.id === i.id ? { ...x, createdAt: new Date(2026, 8, 1, 10).toISOString() } : x)),
    checkins: { ...s.checkins, [i.id]: log },
  }
}
