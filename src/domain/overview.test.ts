// Slice D Task 1: Overview priorities, cards and folders (plan 04, with Yash's scope cuts).
import { addCard, addFolder, addPriority, editCard, editFolder, mainLine, movePriorityUp, removeCardWithUndo, removeFolderWithUndo, removePriority, setPriorityLine } from './overview'
import { archiveArea } from './areas'
import { createSeed } from './seed'
import type { AppState } from './types'

const NOW = new Date(2026, 11, 8, 10)
const seed = () => createSeed(NOW)
const names = (s: AppState) => s.priorities.map((p) => s.areas.find((a) => a.id === p.areaId)!.name)
const area = (s: AppState, n: string) => s.areas.find((a) => a.name === n)!
const notes = (s: AppState) => s.folders.find((f) => f.kind === 'notes')!
const cardsIn = (s: AppState, folderId: string) => s.cards.filter((c) => c.folderId === folderId).sort((a, b) => a.order - b.order)

test('move up swaps with previous; no-op at #1', () => {
  const s = seed()
  expect(names(s)).toEqual(['Study', 'Coding', 'Gym'])
  const up = movePriorityUp(s, area(s, 'Gym').id)
  expect(names(up)).toEqual(['Study', 'Gym', 'Coding'])
  expect(movePriorityUp(s, area(s, 'Study').id)).toBe(s)
})

test('add appends last; ignores duplicates and archived areas', () => {
  const s = seed()
  const friends = area(s, 'Friends').id
  const added = addPriority(s, friends, 'Call one friend')
  expect(names(added)).toEqual(['Study', 'Coding', 'Gym', 'Friends'])
  expect(added.priorities.at(-1)!.line).toBe('Call one friend')
  expect(addPriority(added, friends)).toBe(added)
  const gone = archiveArea(s, friends)
  expect(addPriority(gone, friends)).toBe(gone)
})

test('remove; set line clamps to 100 and trims', () => {
  const s = seed()
  const gym = area(s, 'Gym').id
  expect(names(removePriority(s, gym))).toEqual(['Study', 'Coding'])
  const long = setPriorityLine(s, gym, `  ${'x'.repeat(120)}  `)
  expect(long.priorities.find((p) => p.areaId === gym)!.line).toHaveLength(100)
})

test('card newest first, trimmed, clamped to 280; blank adds nothing', () => {
  const s = seed()
  const f = notes(s).id
  const a = addCard(s, f, '  First  ', NOW)
  const b = addCard(a, f, 'x'.repeat(300), NOW)
  const list = cardsIn(b, f)
  expect(list[0]!.text).toHaveLength(280)
  expect(list[1]!.text).toBe('First')
  expect(addCard(s, f, '   ', NOW)).toBe(s)
})

test('edit card text keeps the old text when blank', () => {
  const s0 = seed()
  const s = addCard(s0, notes(s0).id, 'hello', NOW)
  const id = s.cards.find((c) => c.text === 'hello')!.id
  expect(editCard(s, id, ' bye ').cards.find((c) => c.id === id)!.text).toBe('bye')
  expect(editCard(s, id, '  ').cards.find((c) => c.id === id)!.text).toBe('hello')
})

test('mainLine is the first non-empty line', () => {
  expect(mainLine('\n  \nHello\nworld')).toBe('Hello')
  expect(mainLine('')).toBe('')
})

test('new folder goes last in its section; built-ins cannot be renamed or removed', () => {
  const s = seed()
  const made = addFolder(s, 'overview', '  Goals ', '#ff0000')
  const f = made.folders.at(-1)!
  expect(f).toMatchObject({ section: 'overview', name: 'Goals', color: '#ff0000', kind: 'cards' })
  expect(f.order).toBe(Math.max(...s.folders.filter((x) => x.section === 'overview').map((x) => x.order)) + 1)
  expect(addFolder(s, 'overview', '  ', '#fff')).toBe(s)
  const prio = s.folders.find((x) => x.kind === 'priorities')!
  expect(editFolder(s, prio.id, { name: 'X' })).toBe(s)
  expect(removeFolderWithUndo(s, notes(s).id).state).toBe(s)
  expect(editFolder(made, f.id, { name: 'Dreams', color: '#00ff00' }).folders.at(-1)).toMatchObject({ name: 'Dreams', color: '#00ff00' })
})

test('folder undo: 12 cards come back in order, a note added meanwhile survives', () => {
  let s = addFolder(seed(), 'overview', 'Goals', '#ff0000')
  const f = s.folders.at(-1)!.id
  for (let i = 0; i < 12; i++) s = addCard(s, f, `g${i}`, NOW)
  const before = cardsIn(s, f).map((c) => c.text)
  const { state, undo } = removeFolderWithUndo(s, f)
  expect(state.folders.some((x) => x.id === f)).toBe(false)
  expect(state.cards.some((c) => c.folderId === f)).toBe(false)
  const later = addCard(state, notes(state).id, 'meanwhile', NOW)
  const back = undo(later)
  expect(back.folders.some((x) => x.id === f)).toBe(true)
  expect(cardsIn(back, f).map((c) => c.text)).toEqual(before)
  expect(back.cards.some((c) => c.text === 'meanwhile')).toBe(true)
})

test('card delete with undo', () => {
  const s0 = seed()
  const s = addCard(s0, notes(s0).id, 'bye', NOW)
  const id = s.cards.find((c) => c.text === 'bye')!.id
  const { state, undo } = removeCardWithUndo(s, id)
  expect(state.cards.some((c) => c.id === id)).toBe(false)
  expect(undo(state).cards.some((c) => c.id === id)).toBe(true)
})
