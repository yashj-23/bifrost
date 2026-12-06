import { AppStateSchema, DEFAULT_SETTINGS } from './schema'
import { clampText, graphemeCount, LIMITS } from './limits'
import type { AppState } from './types'

function minimalState(): AppState {
  return {
    schemaVersion: 1,
    createdAt: '2026-12-07T08:00:00.000Z',
    areas: [
      {
        id: 'a1',
        name: 'Study',
        color: '#3B82F6',
        icon: 'book',
        keywords: ['exam'],
        archived: false,
        createdAt: '2026-12-07T08:00:00.000Z',
      },
    ],
    steps: [],
    routines: [],
    routineLog: {},
    identities: [],
    checkins: {},
    priorities: [],
    folders: [],
    cards: [],
    dump: [],
    dailyPlan: [],
    pinSeen: {},
    ritual: { doneOn: null, day: null, areaIds: [] },
    settings: { ...DEFAULT_SETTINGS, reminders: { ...DEFAULT_SETTINGS.reminders } },
  }
}

test('parses a minimal valid state', () => {
  const r = AppStateSchema.safeParse(minimalState())
  expect(r.success).toBe(true)
})

test('structural schema ignores text length', () => {
  const s = minimalState()
  s.steps.push({ id: 's1', areaId: 'a1', text: 'x'.repeat(500), order: 0, doneOn: null })
  const r = AppStateSchema.safeParse(s)
  expect(r.success).toBe(true)
  expect(r.data?.steps[0]?.text).toHaveLength(500)
})

test('strips unknown keys', () => {
  const r = AppStateSchema.safeParse({ ...minimalState(), hacker: 1 })
  expect(r.success).toBe(true)
  expect(r.data).not.toHaveProperty('hacker')
})

test('rejects wrong types', () => {
  const r = AppStateSchema.safeParse({ ...minimalState(), steps: 'x' })
  expect(r.success).toBe(false)
})

test('clampText counts emoji as one', () => {
  const r = clampText('😀'.repeat(101), 100)
  expect([...r.text]).toHaveLength(100)
  expect(r.text).toBe('😀'.repeat(100))
  expect(r.cut).toBe(true)
  expect(clampText('abc', 100)).toEqual({ text: 'abc', cut: false })
  expect(LIMITS).toEqual({ line: 100, iam: 120, card: 280, name: 32 })
})

test('clampText counts and cuts by grapheme (ZWJ emoji, flags, Devanagari)', () => {
  const family = '👨‍👩‍👧'
  const r = clampText(family.repeat(101), 100)
  expect(r.text).toBe(family.repeat(100))
  expect(r.cut).toBe(true)
  expect(graphemeCount(r.text)).toBe(100)

  const flag = '🇮🇳'
  const f = clampText(flag.repeat(5), 3)
  expect(f).toEqual({ text: flag.repeat(3), cut: true })
  expect(clampText(flag.repeat(3), 3)).toEqual({ text: flag.repeat(3), cut: false })

  expect(graphemeCount('नमस्ते')).toBe(3)
  expect(clampText('नमस्ते', 3)).toEqual({ text: 'नमस्ते', cut: false })
  expect(graphemeCount('')).toBe(0)
})

test('DEFAULT_SETTINGS', () => {
  expect(DEFAULT_SETTINGS.dayStartHour).toBe(4)
  expect(DEFAULT_SETTINGS.streakMinTicks).toBe(1)
  expect(DEFAULT_SETTINGS.dailyCount).toBe(3)
  expect(DEFAULT_SETTINGS.ritualUntilHour).toBe(12)
  expect(DEFAULT_SETTINGS.reminders).toEqual({ morning: '08:00', night: '21:30' })
  expect(DEFAULT_SETTINGS.autoBackup).toBe(true)
  expect(DEFAULT_SETTINGS.sound).toBe(true)
  expect(DEFAULT_SETTINGS.vibration).toBe(true)
  expect(DEFAULT_SETTINGS.volume).toBe(0.9)
})
