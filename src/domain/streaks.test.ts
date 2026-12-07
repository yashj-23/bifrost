// Slice C Task 2: streak maths. The most tested code in the app.
import { addDays, dayKey, weekday } from './dates'
import { createIdentity, setOnHome, toggleTick } from './identities'
import { addRoutine, toggleRoutine } from './routines'
import { createSeed } from './seed'
import { allIdentityDays, allRoutineDays, homeDayN, identityDays, perTickCounts, routineDays, streakStats, type DayLevels } from './streaks'
import type { AppState, Id } from './types'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08' // a Tuesday

/**
 * One character per day, oldest first, the last one is `end`:
 * '0'–'4' = a level, '-' = before the start, '.' = an inactive day (a routine's day off).
 */
function L(pattern: string, end = TODAY): DayLevels {
  const n = pattern.length
  return [...pattern].map((c, i) => ({
    day: addDays(end, i - n + 1),
    level: c === '-' || c === '.' ? 0 : (Number(c) as 0 | 1 | 2 | 3 | 4),
    active: c !== '.',
    beforeStart: c === '-',
  }))
}

describe.each([
  ['no data', '', 1, 0, 0],
  ['all zero', '0000', 1, 0, 0],
  ['today only counts', '0001', 1, 1, 1],
  ['today not yet, yesterday counts', '01110', 1, 3, 3],
  ['today counts, run continues', '01111', 1, 4, 4],
  ['yesterday missed, today not yet', '11100', 1, 0, 3],
  ['one-day gap breaks', '11011', 1, 2, 2],
  ['best keeps the longest', '1111101', 1, 1, 5],
  ['min 3 ignores level 2', '3323', 3, 1, 2],
  ['min 3 counts 3 and 4', '3434', 3, 4, 4],
  ['min 4 needs full flowers', '4443', 4, 3, 3],
  ['before the start never breaks', '----11', 1, 2, 2],
  ['inactive days neither count nor break', '11.1.1', 1, 4, 4],
  ['missed active day breaks', '11.0.1', 1, 1, 2],
  ['today inactive keeps yesterday', '1111.', 1, 4, 4],
])('%s', (_name, pattern, min, current, best) => {
  test(`current ${current}, best ${best}`, () => {
    const r = streakStats(L(pattern), min, TODAY)
    expect(r.current).toBe(current)
    expect(r.best).toBe(best)
  })
})

test('blooms = level 4 count; counted and activeDays skip days before the start and days off', () => {
  const r = streakStats(L('--4.3041'), 1, TODAY)
  expect(r.blooms).toBe(2)
  expect(r.counted).toBe(4)
  expect(r.activeDays).toBe(5)
})

test('month and year boundary runs carry across', () => {
  expect(streakStats(L('1111', '2026-12-02'), 1, '2026-12-02').current).toBe(4)
  expect(streakStats(L('11111', '2027-01-02'), 1, '2027-01-02').current).toBe(5)
})

// ---- built from state ----

const seed = () => createSeed(NOW)

function withTicks(s: AppState, id: Id, days: string[], k: number): AppState {
  let out = s
  for (const d of days) for (let t = 0; t < k; t++) out = toggleTick(out, id, t as 0 | 1 | 2 | 3, d)
  return out
}

/** A fresh identity created `daysAgo` days before TODAY at 10:00. */
function fresh(s: AppState, daysAgo: number): { s: AppState; id: Id } {
  const created = new Date(2026, 11, 8 - daysAgo, 10)
  const out = createIdentity(s, { name: 'New', iam: '', areaId: s.areas[0]!.id, color: undefined }, created)
  return { s: out, id: out.identities.at(-1)!.id }
}

test('identityDays gives n days ending today with levels = number of ticks', () => {
  const { s, id } = fresh(seed(), 40)
  const t = withTicks(withTicks(s, id, [TODAY], 3), id, [addDays(TODAY, -1)], 4)
  const days = identityDays(t, id, TODAY)
  expect(days).toHaveLength(31)
  expect(days.at(-1)).toEqual({ day: TODAY, level: 3, active: true, beforeStart: false })
  expect(days.at(-2)!.level).toBe(4)
  expect(days[0]!.day).toBe(addDays(TODAY, -30))
})

test('created mid-month: earlier days are beforeStart, Day 0, best 0', () => {
  const { s, id } = fresh(seed(), 0)
  const days = identityDays(s, id, TODAY)
  expect(days.slice(0, 30).every((d) => d.beforeStart)).toBe(true)
  expect(days.at(-1)!.beforeStart).toBe(false)
  const all = allIdentityDays(s, id, TODAY)
  expect(all).toHaveLength(1)
  expect(streakStats(all, 1, TODAY)).toMatchObject({ current: 0, best: 0, counted: 0, activeDays: 1 })
})

test('ticks stored before the creation day do not count', () => {
  const { s, id } = fresh(seed(), 2)
  const t = withTicks(s, id, [addDays(TODAY, -5), addDays(TODAY, -2), TODAY], 1)
  expect(streakStats(allIdentityDays(t, id, TODAY), 1, TODAY)).toMatchObject({ current: 1, best: 1, counted: 2, activeDays: 3 })
})

test('1 am tick counts for the previous day (dayStartHour 4)', () => {
  const at1am = new Date(2026, 11, 7, 1, 0)
  const today = dayKey(at1am, 4)
  expect(today).toBe('2026-12-06')
  const { s, id } = fresh(seed(), 10)
  const t = toggleTick(s, id, 0, today)
  expect(identityDays(t, id, '2026-12-06').at(-1)!.level).toBe(1)
  expect(identityDays(t, id, '2026-12-07').at(-1)!.level).toBe(0)
})

test('a 20-day run from state', () => {
  const { s, id } = fresh(seed(), 60)
  const days = Array.from({ length: 20 }, (_, i) => addDays(TODAY, -i))
  const t = withTicks(s, id, days, 2)
  expect(streakStats(allIdentityDays(t, id, TODAY), 1, TODAY)).toMatchObject({ current: 20, best: 20 })
  expect(streakStats(allIdentityDays(t, id, TODAY), 3, TODAY)).toMatchObject({ current: 0, best: 0 })
})

function routineFrom(s: AppState, daysAgo: number, days: number[]): { s: AppState; id: Id } {
  const out = addRoutine(s, 'Walk', undefined, new Date(2026, 11, 8 - daysAgo, 10), days)
  return { s: out, id: out.routines.at(-1)!.id }
}

test('routine day off neither counts nor breaks: Mon–Fri ticked for 2 weeks → 10', () => {
  const { s, id } = routineFrom(seed(), 30, [1, 2, 3, 4, 5])
  // TODAY is a Tuesday: the two weeks before it, plus today, minus weekends.
  let t = s
  const ticked: string[] = []
  for (let i = 0; i < 14; i++) {
    const d = addDays(TODAY, -i)
    if (weekday(d) !== 0 && weekday(d) !== 6) ticked.push(d)
  }
  for (const d of ticked.slice(0, 10)) t = toggleRoutine(t, id, d)
  const all = allRoutineDays(t, id, TODAY)
  expect(streakStats(all, 1, TODAY).current).toBe(10)
  const window = routineDays(t, id, TODAY)
  expect(window).toHaveLength(31)
  const sunday = window.find((d) => weekday(d.day) === 0)!
  expect(sunday.active).toBe(false)
  expect(window.find((d) => d.day === TODAY)!.level).toBe(4)
})

test('routine missed active day breaks', () => {
  const { s, id } = routineFrom(seed(), 30, [0, 1, 2, 3, 4, 5, 6])
  let t = s
  for (const i of [0, 1, 3, 4]) t = toggleRoutine(t, id, addDays(TODAY, -i))
  expect(streakStats(allRoutineDays(t, id, TODAY), 4, TODAY)).toMatchObject({ current: 2, best: 2 })
})

test('perTickCounts counts each tick over the window', () => {
  const { s, id } = fresh(seed(), 60)
  let t = toggleTick(s, id, 0, TODAY)
  t = toggleTick(t, id, 0, addDays(TODAY, -1))
  t = toggleTick(t, id, 3, addDays(TODAY, -1))
  t = toggleTick(t, id, 1, addDays(TODAY, -40)) // outside 31 days
  expect(perTickCounts(t, id, TODAY)).toEqual([2, 0, 0, 1])
})

test('homeDayN picks the max current among Home identities, 0 if none', () => {
  const s0 = seed()
  const homes = s0.identities.filter((i) => i.onHome)
  // Seed identities are created at NOW (today).
  expect(homeDayN(s0, TODAY)).toBe(0)
  const a = withTicks(s0, homes[0]!.id, [TODAY], 1)
  const b = withTicks(a, homes[1]!.id, [TODAY], 1)
  expect(homeDayN(b, TODAY)).toBe(1)
  const off = homes.reduce((st, i) => setOnHome(st, i.id, false).state, b)
  expect(homeDayN(off, TODAY)).toBe(0)
})

test('homeDayN uses the streak rule', () => {
  const s0 = seed()
  const id = s0.identities.find((i) => i.onHome)!.id
  const t = withTicks(s0, id, [TODAY], 2)
  expect(homeDayN(t, TODAY)).toBe(1)
  expect(homeDayN({ ...t, settings: { ...t.settings, streakMinTicks: 3 } }, TODAY)).toBe(0)
})
