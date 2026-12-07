// Slice B Task 3: daily routines with active days.
import { addDays, weekday } from './dates'
import { activeToday, addRoutine, archiveRoutine, editRoutine, isTicked, routineProgress, routinesForToday, toggleRoutine } from './routines'
import { createSeed } from './seed'
import type { AppState } from './types'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08' // a Tuesday
const SUNDAY = '2026-12-06'
const seed = () => createSeed(NOW)
const first = (s: AppState) => s.routines[0]!.id

test('the test days are what they say', () => {
  expect(weekday(TODAY)).toBe(2)
  expect(weekday(SUNDAY)).toBe(0)
})

test('toggle adds and removes today', () => {
  const s = seed()
  const on = toggleRoutine(s, first(s), TODAY)
  expect(on.routineLog[first(s)]).toEqual([TODAY])
  expect(isTicked(on, first(s), TODAY)).toBe(true)
  const off = toggleRoutine(on, first(s), TODAY)
  expect(isTicked(off, first(s), TODAY)).toBe(false)
  expect(off.routineLog[first(s)]).toEqual([])
})

test('not active on a day off', () => {
  const s = editRoutine(seed(), first(seed()), {})
  const weekdays = editRoutine(s, first(s), { days: [1, 2, 3, 4, 5] })
  const r = weekdays.routines[0]!
  expect(activeToday(r, TODAY)).toBe(true)
  expect(activeToday(r, SUNDAY)).toBe(false)
  expect(routinesForToday(weekdays, SUNDAY).map((x) => x.id)).not.toContain(r.id)
})

test('resets by itself: ticked yesterday is not ticked today', () => {
  const s = seed()
  const y = toggleRoutine(s, first(s), addDays(TODAY, -1))
  expect(isTicked(y, first(s), TODAY)).toBe(false)
})

test('progress counts only routines active today', () => {
  const s0 = seed()
  const s1 = editRoutine(s0, s0.routines[1]!.id, { days: [0] }) // Sundays only
  const s = toggleRoutine(toggleRoutine(s1, first(s1), TODAY), s1.routines[1]!.id, TODAY)
  expect(routineProgress(s, TODAY)).toEqual({ done: 1, total: s0.routines.length - 1 })
})

test('log stays sorted and unique', () => {
  const s0 = seed()
  const s = { ...s0, routineLog: { [first(s0)]: [TODAY, addDays(TODAY, -3), addDays(TODAY, -3)] } }
  const after = toggleRoutine(s, first(s), addDays(TODAY, -1))
  expect(after.routineLog[first(s)]).toEqual([addDays(TODAY, -3), addDays(TODAY, -1), TODAY])
})

test('add, edit and archive', () => {
  const s0 = seed()
  const s1 = addRoutine(s0, '  Floss  ', undefined, NOW)
  const r = s1.routines.at(-1)!
  expect(r.name).toBe('Floss')
  expect(r.days).toEqual([0, 1, 2, 3, 4, 5, 6])
  expect(addRoutine(s0, ' ', undefined, NOW)).toBe(s0)
  const s2 = editRoutine(s1, r.id, { name: 'Floss teeth', color: '#22C55E', days: [3, 1, 1] })
  expect(s2.routines.at(-1)).toMatchObject({ name: 'Floss teeth', color: '#22C55E', days: [1, 3] })
  const s3 = archiveRoutine(s2, r.id)
  expect(routinesForToday(s3, TODAY).map((x) => x.id)).not.toContain(r.id)
})

test('routines for today follow their order', () => {
  const s0 = seed()
  const s = { ...s0, routines: [...s0.routines].reverse() }
  expect(routinesForToday(s, TODAY).map((x) => x.name)).toEqual(s0.routines.map((x) => x.name))
})
