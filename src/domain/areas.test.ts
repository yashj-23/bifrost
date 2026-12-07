// Slice B Task 1: the step logic of one area (TECH-DESIGN §8.1, plan 02 Global Constraints).
import { addStep, editStep, laterSteps, leaveNote, makeSmaller, markDone, nextStep, progress, todaySteps, toggleStep } from './areas'
import { addDays } from './dates'
import { createSeed } from './seed'
import type { AppState, Step } from './types'

const TODAY = '2026-12-08'
const YESTERDAY = addDays(TODAY, -1)
const A = 'area-a'

let n = 0
const step = (text: string, order: number, more: Partial<Step> = {}): Step => ({ id: `s${n++}`, areaId: A, text, order, doneOn: null, ...more })

function state(steps: Step[]): AppState {
  const s = createSeed(new Date(2026, 11, 8, 10))
  return { ...s, steps: [...steps, step('other area', -5, { areaId: 'area-b' })] }
}
const texts = (xs: Step[]) => xs.map((x) => x.text)
const mine = (s: AppState) => s.steps.filter((x) => x.areaId === A)

test('next is lowest open active order', () => {
  const s = state([step('c', 3), step('a', 1, { doneOn: TODAY }), step('b', 2), step('note', 0, { activeFrom: addDays(TODAY, 1), origin: 'leftNote' })])
  expect(nextStep(s, A, TODAY)?.text).toBe('b')
})

test('today has at most 3 open, plus the steps done today', () => {
  const s = state([step('d1', 0, { doneOn: TODAY }), step('a', 1), step('b', 2), step('c', 3), step('d', 4)])
  expect(texts(todaySteps(s, A, TODAY))).toEqual(['d1', 'a', 'b', 'c'])
  expect(progress(s, A, TODAY)).toEqual({ done: 1, total: 4 })
})

test('later holds the rest, inactive left notes included', () => {
  const note = step('note', -1, { activeFrom: addDays(TODAY, 1), origin: 'leftNote' })
  const s = state([step('a', 1), step('b', 2), step('c', 3), step('d', 4), note])
  expect(texts(laterSteps(s, A, TODAY))).toEqual(['note', 'd'])
})

test('all done: no next, progress is full', () => {
  const s = state([step('a', 1, { doneOn: TODAY }), step('b', 2, { doneOn: TODAY })])
  expect(nextStep(s, A, TODAY)).toBeNull()
  expect(progress(s, A, TODAY)).toEqual({ done: 2, total: 2 })
})

test('done yesterday is hidden from today and later, but still stored', () => {
  const s = state([step('old', 0, { doneOn: YESTERDAY }), step('a', 1)])
  expect(texts(todaySteps(s, A, TODAY))).toEqual(['a'])
  expect(texts(laterSteps(s, A, TODAY))).toEqual([])
  expect(texts(mine(s))).toContain('old')
})

test('markDone moves next forward', () => {
  const s = state([step('a', 1), step('b', 2)])
  const after = markDone(s, nextStep(s, A, TODAY)!.id, TODAY)
  expect(nextStep(after, A, TODAY)?.text).toBe('b')
  expect(mine(after).find((x) => x.text === 'a')?.doneOn).toBe(TODAY)
})

test('toggleStep flips open and done today only', () => {
  const s = state([step('a', 1), step('old', 0, { doneOn: YESTERDAY })])
  const a = mine(s).find((x) => x.text === 'a')!.id
  const once = toggleStep(s, a, TODAY)
  expect(mine(once).find((x) => x.id === a)?.doneOn).toBe(TODAY)
  expect(mine(toggleStep(once, a, TODAY)).find((x) => x.id === a)?.doneOn).toBeNull()
  const old = mine(s).find((x) => x.text === 'old')!.id
  expect(toggleStep(s, old, TODAY)).toBe(s)
})

test('makeSmaller becomes next, the big step right after', () => {
  const s = state([step('done', 0, { doneOn: TODAY }), step('big', 1), step('b', 2)])
  const after = makeSmaller(s, A, 'Just open it', TODAY)
  const small = mine(after).find((x) => x.text === 'Just open it')!
  expect(small.origin).toBe('smaller')
  expect(small.activeFrom).toBeUndefined()
  expect(texts(todaySteps(after, A, TODAY))).toEqual(['done', 'Just open it', 'big', 'b'])
})

test('makeSmaller with nothing before next goes just before it', () => {
  const s = state([step('big', 1)])
  expect(nextStep(makeSmaller(s, A, 'tiny', TODAY), A, TODAY)?.text).toBe('tiny')
})

test('leaveNote is not next today, is next tomorrow, from past you', () => {
  const s = leaveNote(state([step('a', 1), step('b', 2)]), A, 'start with b', TODAY)
  expect(nextStep(s, A, TODAY)?.text).toBe('a')
  const note = nextStep(s, A, addDays(TODAY, 1))!
  expect(note.text).toBe('start with b')
  expect(note.origin).toBe('leftNote')
  expect(note.activeFrom).toBe(addDays(TODAY, 1))
})

test('two notes keep write order, both before the other steps', () => {
  let s = state([step('a', 1)])
  s = leaveNote(s, A, 'first', TODAY)
  s = leaveNote(s, A, 'second', TODAY)
  expect(texts(todaySteps(s, A, addDays(TODAY, 1)))).toEqual(['first', 'second', 'a'])
})

test('addStep end vs top', () => {
  let s = state([step('a', 1), step('b', 2)])
  s = addStep(s, A, 'last', TODAY, 'end')
  s = addStep(s, A, 'first', TODAY, 'top')
  expect(texts(todaySteps(s, A, TODAY))).toEqual(['first', 'a', 'b'])
  expect(texts(laterSteps(s, A, TODAY))).toEqual(['last'])
})

test('blank text adds nothing; text is trimmed and clamped to 100', () => {
  const s = state([step('a', 1)])
  expect(addStep(s, A, '   ', TODAY, 'end')).toBe(s)
  const long = addStep(s, A, `  ${'x'.repeat(130)}  `, TODAY, 'end')
  expect(mine(long).at(-1)!.text).toBe('x'.repeat(100))
  expect(mine(leaveNote(s, A, 'y'.repeat(120), TODAY)).find((x) => x.origin)!.text.length).toBe(100)
})

test('editStep changes text, clamped; blank keeps the old text', () => {
  const s = state([step('a', 1)])
  const id = mine(s)[0]!.id
  expect(mine(editStep(s, id, 'new'))[0]!.text).toBe('new')
  expect(mine(editStep(s, id, 'z'.repeat(150)))[0]!.text.length).toBe(100)
  expect(editStep(s, id, ' ')).toBe(s)
})
