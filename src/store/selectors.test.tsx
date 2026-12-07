// Slice B Task 5: memoised To-do selectors. Same inputs give the same object, so components only re-render when
// what they show changed.
import { act, renderHook } from '@testing-library/react'
import { homeTodoArea, nextStep } from '../domain/areas'
import { dayKey } from '../domain/dates'
import { createSeed } from '../domain/seed'
import { selectAreaView, selectHomeTodo, selectOrderedAreas, selectRoutinesToday, useAreaView } from './selectors'
import { useApp } from './store'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = dayKey(NOW, 4)

beforeEach(() => {
  useApp.setState((s) => ({ data: createSeed(NOW), today: TODAY, ui: { ...s.ui, stack: [] } }))
})

const data = () => useApp.getState().data
const study = () => data().areas.find((a) => a.name === 'Study')!.id

test('same inputs → same reference', () => {
  expect(selectOrderedAreas(data(), TODAY)).toBe(selectOrderedAreas(data(), TODAY))
  expect(selectAreaView(data(), TODAY, study())).toBe(selectAreaView(data(), TODAY, study()))
  expect(selectRoutinesToday(data(), TODAY)).toBe(selectRoutinesToday(data(), TODAY))
  expect(selectHomeTodo(data(), TODAY)).toBe(selectHomeTodo(data(), TODAY))
})

test('area view holds next, today, later, progress and the identity', () => {
  const v = selectAreaView(data(), TODAY, study())
  expect(v.area?.name).toBe('Study')
  expect(v.next).toBe(nextStep(data(), study(), TODAY))
  expect(v.today.length).toBeGreaterThan(0)
  expect(v.later.length).toBeGreaterThan(0)
  expect(v.progress.total).toBe(v.today.length)
  expect(v.identity?.areaId).toBe(study())
  expect(v.pin).toBeNull()
})

test('a tick elsewhere does not change the area view reference', () => {
  const { result } = renderHook(() => useAreaView(study()))
  const before = result.current
  act(() => useApp.getState().act((s) => ({ ...s, checkins: { ...s.checkins, x: {} } })))
  expect(result.current).toBe(before)
  act(() => useApp.getState().act((s) => ({ ...s, steps: s.steps.map((x) => (x.id === before.next!.id ? { ...x, doneOn: TODAY } : x)) })))
  expect(result.current).not.toBe(before)
})

test('two area views keep their own memo', () => {
  const gym = data().areas.find((a) => a.name === 'Gym')!.id
  const a = selectAreaView(data(), TODAY, study())
  selectAreaView(data(), TODAY, gym)
  expect(selectAreaView(data(), TODAY, study())).toBe(a)
})

test('home todo uses homeTodoArea, with 4 boxes in area order', () => {
  const h = selectHomeTodo(data(), TODAY)
  expect(h.area).toBe(homeTodoArea(data(), TODAY))
  expect(h.next).toBe(nextStep(data(), h.area!.id, TODAY))
  expect(h.boxes.map((b) => b.area.id)).toEqual(selectOrderedAreas(data(), TODAY).slice(0, 4).map((a) => a.id))
})

test('routines today carry their tick and the progress', () => {
  const r = selectRoutinesToday(data(), TODAY)
  expect(r.list.length).toBeGreaterThan(0)
  expect(r.list.every((x) => x.ticked === false)).toBe(true)
  expect(r.progress).toEqual({ done: 0, total: r.list.length })
})
