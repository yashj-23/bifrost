// Slice B Task 4: the brain dump and Sort it.
import { laterSteps } from './areas'
import { addDump, sortItem, suggestArea, TYPES } from './dump'
import { createSeed } from './seed'
import type { AppState, Area } from './types'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08'
const seed = () => createSeed(NOW)
const area = (s: AppState, name: string) => s.areas.find((a) => a.name === name)!

test('type colours', () => {
  expect(TYPES).toEqual({ Task: '#3B82F6', Idea: '#FACC15', Worry: '#F472B6', Note: '#A78BFA', Question: '#34D399' })
})

test('add puts newest first, trimmed, typed; blank adds nothing', () => {
  const s = seed()
  const after = addDump(s, '  call mum  ', 'Task', NOW)
  expect(after.dump[0]).toMatchObject({ text: 'call mum', type: 'Task', createdAt: NOW.toISOString() })
  expect(after.dump.length).toBe(s.dump.length + 1)
  expect(addDump(s, '   ', 'Idea', NOW)).toBe(s)
  expect(addDump(s, 'q'.repeat(150), 'Idea', NOW).dump[0]!.text.length).toBe(100)
})

test('suggestArea matches whole words, case-insensitive', () => {
  const s = seed()
  const areas = s.areas
  expect(suggestArea('solve PYQ 2023', areas)?.name).toBe('Study')
  expect(suggestArea('Recode the page', areas)).toBeNull()
  expect(suggestArea('fix the BUG, now', areas)?.name).toBe('Coding')
})

test('suggestArea ties go to the first area in the order given', () => {
  const s = seed()
  const [study, coding] = [area(s, 'Study'), area(s, 'Coding')]
  const both: Area[] = [{ ...coding, keywords: ['plan'] }, { ...study, keywords: ['plan'] }]
  expect(suggestArea('plan it', both)?.name).toBe('Coding')
})

test('no keywords → null; odd characters in keywords are safe', () => {
  const s = seed()
  const bare = s.areas.map((a) => ({ ...a, keywords: [] }))
  expect(suggestArea('study the chapter', bare)).toBeNull()
  expect(suggestArea('c++ notes', [{ ...area(s, 'Coding'), keywords: ['c++'] }])?.name).toBe('Coding')
  expect(suggestArea('a ++ b', [{ ...area(s, 'Coding'), keywords: ['++', '.*'] }])).toBeNull()
  expect(suggestArea('learn c++ today', [{ ...area(s, 'Coding'), keywords: ['c'] }])?.name).toBe('Coding')
})

test('sort to area: a new step at the end of its Later, the item removed', () => {
  const s0 = addDump(seed(), 'solve PYQ 2023', 'Task', NOW)
  const item = s0.dump[0]!
  const study = area(s0, 'Study')
  const s = sortItem(s0, item.id, { kind: 'area', areaId: study.id }, TODAY)
  expect(laterSteps(s, study.id, TODAY).at(-1)!.text).toBe('solve PYQ 2023')
  expect(s.dump.some((d) => d.id === item.id)).toBe(false)
})

test('sort to notes: a card in the Notes folder with no identity', () => {
  const s0 = seed()
  const item = s0.dump[0]!
  const s = sortItem(s0, item.id, { kind: 'notes' }, TODAY)
  const notes = s.folders.find((f) => f.kind === 'notes')!
  const card = s.cards.filter((c) => c.folderId === notes.id).at(-1)!
  expect(card).toMatchObject({ text: item.text, identityId: null, pinAreaIds: [] })
  expect(s.dump.some((d) => d.id === item.id)).toBe(false)
})

test('bin removes the item; keep leaves it; an unknown item changes nothing', () => {
  const s0 = seed()
  const item = s0.dump[0]!
  expect(sortItem(s0, item.id, { kind: 'bin' }, TODAY).dump.some((d) => d.id === item.id)).toBe(false)
  expect(sortItem(s0, item.id, { kind: 'keep' }, TODAY)).toBe(s0)
  expect(sortItem(s0, 'nope', { kind: 'bin' }, TODAY)).toBe(s0)
})
