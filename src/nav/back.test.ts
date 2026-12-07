import type { UiState } from '../store/store'
import { useApp } from '../store/store'
import { handleBack, runBack } from './back'

const base: UiState = { stack: [], sheet: null, toasts: [], moving: false, banner: null, ritualOpen: false }

test('back order', () => {
  const all: UiState = { ...base, sheet: { kind: 'edit' }, ritualOpen: true, stack: [{ s: 'todo' }] }
  expect(handleBack(all)).toBe('close-sheet')
  expect(handleBack({ ...all, sheet: null })).toBe('skip-ritual')
  expect(handleBack({ ...all, sheet: null, ritualOpen: false })).toBe('pop')
  expect(handleBack({ ...all, sheet: null, ritualOpen: false, stack: [{ s: 'todo' }, { p: 'notes' }] })).toBe('pop')
  expect(handleBack(base)).toBe('minimize')
})

test('runBack minimizes at Home and skips an open ritual', () => {
  const minimize = vi.fn()
  useApp.setState({ ui: { ...base } })
  runBack(minimize)
  expect(minimize).toHaveBeenCalledTimes(1)

  useApp.setState({ ui: { ...base, ritualOpen: true } })
  runBack(minimize)
  expect(useApp.getState().ui.ritualOpen).toBe(false)
  expect(minimize).toHaveBeenCalledTimes(1)

  useApp.setState({ ui: { ...base, sheet: { kind: 'settings' }, ritualOpen: true } })
  runBack(minimize)
  expect(useApp.getState().ui).toMatchObject({ sheet: null, ritualOpen: true })
})
