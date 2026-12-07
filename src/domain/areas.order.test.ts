// Slice B Task 2: priority order and area management (TECH-DESIGN §8.1).
import { addArea, archiveArea, editArea, homeTodoArea, orderedAreas, rankOf } from './areas'
import { addDays } from './dates'
import { nextColor } from './palette'
import { createSeed } from './seed'
import type { AppState } from './types'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08'
const seed = () => createSeed(NOW)
const names = (s: AppState) => orderedAreas(s, TODAY).map((a) => a.name)
const id = (s: AppState, name: string) => s.areas.find((a) => a.name === name)!.id

test('ranked first in rank order, unranked after in manual order', () => {
  const s0 = seed()
  const s = { ...s0, priorities: [{ areaId: id(s0, 'Gym'), line: '' }, { areaId: id(s0, 'Study'), line: '' }] }
  expect(names(s)).toEqual(['Gym', 'Study', 'Coding', 'Friends'])
  expect(rankOf(s, id(s, 'Gym'))).toBe(1)
  expect(rankOf(s, id(s, 'Coding'))).toBeNull()
})

test('ritual areas first today only', () => {
  const s = seed()
  const gym = id(s, 'Gym')
  const normal = names(s)
  expect(names({ ...s, ritual: { doneOn: TODAY, day: TODAY, areaIds: [gym] } })[0]).toBe('Gym')
  expect(names({ ...s, ritual: { doneOn: null, day: addDays(TODAY, -1), areaIds: [gym] } })).toEqual(normal)
})

test('archive area: gone from the list, priorities and Home; steps kept; pins trimmed', () => {
  const s0 = seed()
  const study = id(s0, 'Study')
  const card = { ...s0.cards[0]!, pinAreaIds: [study, id(s0, 'Gym')] }
  const s1 = { ...s0, cards: [card, ...s0.cards.slice(1)], priorities: [{ areaId: study, line: 'x' }, ...s0.priorities.filter((p) => p.areaId !== study)] }
  const stepsBefore = s1.steps.filter((x) => x.areaId === study).length
  const s = archiveArea(s1, study)
  expect(names(s)).not.toContain('Study')
  expect(s.priorities.some((p) => p.areaId === study)).toBe(false)
  expect(homeTodoArea(s, TODAY)?.id).not.toBe(study)
  expect(s.steps.filter((x) => x.areaId === study).length).toBe(stepsBefore)
  expect(s.cards[0]!.pinAreaIds).toEqual([id(s0, 'Gym')])
})

test('a card pinned to "all" stays "all" after an archive', () => {
  const s0 = seed()
  const s1 = { ...s0, cards: [{ ...s0.cards[0]!, pinAreaIds: 'all' as const }] }
  expect(archiveArea(s1, id(s0, 'Study')).cards[0]!.pinAreaIds).toBe('all')
})

test('homeTodoArea: ritual area, else priority #1, else the first area', () => {
  const s = seed()
  const gym = id(s, 'Gym')
  const coding = id(s, 'Coding')
  expect(homeTodoArea({ ...s, ritual: { doneOn: TODAY, day: TODAY, areaIds: [gym] } }, TODAY)?.id).toBe(gym)
  expect(homeTodoArea({ ...s, priorities: [{ areaId: coding, line: '' }] }, TODAY)?.id).toBe(coding)
  expect(homeTodoArea({ ...s, priorities: [] }, TODAY)?.id).toBe(s.areas[0]!.id)
  expect(homeTodoArea({ ...s, areas: [] }, TODAY)).toBeNull()
})

test('addArea uses nextColor and seeds no steps', () => {
  const s = seed()
  const after = addArea(s, '  Music  ', undefined, NOW)
  const music = after.areas.at(-1)!
  expect(music.name).toBe('Music')
  expect(music.color).toBe(nextColor(s))
  expect(music.archived).toBe(false)
  expect(after.steps.length).toBe(s.steps.length)
  expect(names(after).at(-1)).toBe('Music')
})

test('name clamped to 32; a blank name adds nothing', () => {
  const s = seed()
  expect(addArea(s, 'n'.repeat(40), '#3B82F6', NOW).areas.at(-1)!.name.length).toBe(32)
  expect(addArea(s, '  ', undefined, NOW)).toBe(s)
})

test('editArea renames, recolours and sets keywords (trimmed, lower case, unique, max 10)', () => {
  const s = seed()
  const study = id(s, 'Study')
  const kw = [' PYQ ', 'pyq', '', ...Array.from({ length: 12 }, (_, i) => `k${i}`)]
  const after = editArea(s, study, { name: 'Exams', color: '#22C55E', keywords: kw })
  const a = after.areas.find((x) => x.id === study)!
  expect(a.name).toBe('Exams')
  expect(a.color).toBe('#22C55E')
  expect(a.keywords).toEqual(['pyq', 'k0', 'k1', 'k2', 'k3', 'k4', 'k5', 'k6', 'k7', 'k8'])
  expect(editArea(s, study, { name: ' ' }).areas.find((x) => x.id === study)!.name).toBe('Study')
})
