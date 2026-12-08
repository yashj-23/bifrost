import type { UiState } from '../store/store'
import { useApp } from '../store/store'
import { handleBack, runBack } from './back'

const base: UiState = { stack: [], sheet: null, toasts: [], moving: false, banner: null, playing: null }

test('back order', () => {
  const all: UiState = { ...base, sheet: { kind: 'edit' }, playing: 'f1', stack: [{ s: 'todo' }] }
  expect(handleBack(all)).toBe('close-sheet')
  expect(handleBack({ ...all, sheet: null })).toBe('close-player')
  expect(handleBack({ ...all, sheet: null, playing: null })).toBe('pop')
  expect(handleBack({ ...all, sheet: null, playing: null, stack: [{ s: 'todo' }, { p: 'notes' }] })).toBe('pop')
  expect(handleBack(base)).toBe('minimize')
})

test('runBack minimizes at Home and closes the card player', () => {
  const minimize = vi.fn()
  useApp.setState({ ui: { ...base } })
  runBack(minimize)
  expect(minimize).toHaveBeenCalledTimes(1)

  useApp.setState({ ui: { ...base, playing: 'f1' } })
  runBack(minimize)
  expect(useApp.getState().ui.playing).toBeNull()
  expect(minimize).toHaveBeenCalledTimes(1)

  useApp.setState({ ui: { ...base, sheet: { kind: 'settings' }, playing: 'f1' } })
  runBack(minimize)
  expect(useApp.getState().ui).toMatchObject({ sheet: null, playing: 'f1' })
})
