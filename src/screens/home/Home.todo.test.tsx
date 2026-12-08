// Slice B Task 10: the Home To-do card reads the same NEXT as the area page (domain/areas via selectHomeTodo).
import { act, render, screen, within } from '@testing-library/react'
import App from '../../App'
import { addArea, markDone, nextStep } from '../../domain/areas'
import { addDays, dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = dayKey(NOW, 4)

beforeEach(() => {
  useApp.setState((s) => ({ data: createSeed(NOW), today: TODAY, ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [] } }))
})

const data = () => useApp.getState().data
const todoCard = () => screen.getByRole('button', { name: 'To-do' })
const first = () => data().areas.find((a) => a.id === data().priorities[0]!.areaId)!

test('home card shows next of priority #1', () => {
  render(<App />)
  expect(within(todoCard()).queryByText(`${first().name} · next`)).toBeNull()
  expect(todoCard().querySelector('.nx')).toHaveTextContent(nextStep(data(), first().id, TODAY)!.text)
})

test('updates after done', () => {
  render(<App />)
  const before = nextStep(data(), first().id, TODAY)!
  act(() => useApp.getState().act((s, t) => markDone(s, before.id, t)))
  expect(todoCard().querySelector('.nx')).toHaveTextContent(nextStep(data(), first().id, TODAY)!.text)
})

test('a left note is not shown before its day', () => {
  const area = first()
  useApp.setState((s) => ({
    data: { ...s.data, steps: [...s.data.steps, { id: 'n1', areaId: area.id, text: 'Tomorrow thing', order: -99, doneOn: null, origin: 'leftNote', activeFrom: addDays(TODAY, 1) }] },
  }))
  render(<App />)
  expect(todoCard().querySelector('.nx')).not.toHaveTextContent('Tomorrow thing')
})

test('the area boxes hold every area and swipe when more than 4', () => {
  useApp.setState((s) => ({ data: addArea(s.data, 'Swimming', undefined, NOW) }))
  render(<App />)
  const row = todoCard().querySelector('.areas')!
  expect(row.querySelectorAll(':scope > span')).toHaveLength(5)
  expect(row).toHaveTextContent('Swimming')
  // Longer names step down a size so they fit the box (v0.5.2).
  expect([...row.querySelectorAll('b')].find((b) => b.textContent === 'Swimming')).toHaveClass('l')
  expect([...row.querySelectorAll('b')].find((b) => b.textContent === 'Study')).not.toHaveClass('l')
})
