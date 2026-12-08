// Slice D Task 2: the Playbook's 7-day daily plan (plan 04; area pins cut on 2026-12-08).
import { addDays } from './dates'
import { createSeed } from './seed'
import { planDays, playbookCards, todaysCards } from './playbook'
import type { AppState, Card } from './types'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08'

/** The seed with its Playbook replaced by `n` cards c0..c(n-1) in one folder. */
function withCards(n: number, count = 3): AppState {
  const s = createSeed(NOW)
  const folder = s.folders.find((f) => f.section === 'playbook')!
  const cards: Card[] = Array.from({ length: n }, (_, i) => ({
    id: `c${i}`, folderId: folder.id, text: `c${i}`, identityId: null, pinAreaIds: [], lastPinnedOn: null, lastPlannedOn: null, order: i, createdAt: NOW.toISOString(),
  }))
  const notes = s.cards.filter((c) => s.folders.find((f) => f.id === c.folderId)!.section === 'overview')
  return { ...s, cards: [...notes, ...cards], dailyPlan: [], settings: { ...s.settings, dailyCount: count } }
}
const day = (s: AppState, d: string) => s.dailyPlan.find((p) => p.day === d)?.cardIds

test('playbook cards: folder order, then card order; overview cards left out', () => {
  const s = createSeed(NOW)
  const texts = playbookCards(s).map((c) => c.text)
  expect(texts[0]).toBe('Work at the desk, never on the bed.')
  expect(texts).not.toContain('My best study time is 7 to 9 am.')
})

test('plans 7 days with dailyCount cards each, stamping them', () => {
  const s = planDays(withCards(30), TODAY)
  expect(s.dailyPlan.map((p) => p.day)).toEqual(Array.from({ length: 7 }, (_, i) => addDays(TODAY, i)))
  expect(s.dailyPlan.every((p) => p.cardIds.length === 3)).toBe(true)
  expect(day(s, TODAY)).toEqual(['c0', 'c1', 'c2'])
  expect(s.cards.find((c) => c.id === 'c0')!.lastPlannedOn).toBe(TODAY)
})

test('never-planned first, then the oldest planned', () => {
  const base = withCards(5, 2)
  const s0 = { ...base, cards: base.cards.map((c) => (c.id === 'c0' ? { ...c, lastPlannedOn: '2026-12-01' } : c.id === 'c1' ? { ...c, lastPlannedOn: '2026-11-01' } : c)) }
  const s = planDays(s0, TODAY, 1)
  expect(day(s, TODAY)).toEqual(['c2', 'c3'])
  expect(day(planDays(s, TODAY, 2), addDays(TODAY, 1))).toEqual(['c4', 'c1'])
})

test('running it twice keeps planned days', () => {
  const once = planDays(withCards(30), TODAY)
  expect(planDays(once, TODAY)).toEqual(once)
})

test('prunes past days and plans the new one', () => {
  const s = planDays(withCards(30), TODAY)
  const tomorrow = planDays(s, addDays(TODAY, 1))
  expect(tomorrow.dailyPlan[0]!.day).toBe(addDays(TODAY, 1))
  expect(day(tomorrow, addDays(TODAY, 1))).toEqual(day(s, addDays(TODAY, 1)))
  expect(tomorrow.dailyPlan).toHaveLength(7)
})

test('every card comes back: 9 cards, 3 a day, 3 days', () => {
  const s = planDays(withCards(9), TODAY, 3)
  expect(s.dailyPlan.flatMap((p) => p.cardIds).sort()).toEqual(Array.from({ length: 9 }, (_, i) => `c${i}`).sort())
})

test('few cards: 1 card fills each day with itself; 0 cards gives empty days', () => {
  expect(planDays(withCards(1), TODAY).dailyPlan.every((p) => p.cardIds.length === 1)).toBe(true)
  const none = planDays(withCards(0), TODAY)
  expect(none.dailyPlan.every((p) => p.cardIds.length === 0)).toBe(true)
  expect(todaysCards(none, TODAY)).toEqual([])
})

test("a deleted planned card is skipped, and its day isn't refilled", () => {
  const s = planDays(withCards(30), TODAY)
  const gone = { ...s, cards: s.cards.filter((c) => c.id !== 'c1') }
  expect(todaysCards(gone, TODAY).map((c) => c.id)).toEqual(['c0', 'c2'])
  expect(day(planDays(gone, TODAY), TODAY)).toEqual(['c0', 'c2'])
})
