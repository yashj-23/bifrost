// The one Zustand store (TECH-DESIGN §5): { data: AppState, ui: UiState }. `ui` is never saved.
// Every domain action goes through act(), which updates data and schedules a save.
import { create } from 'zustand'
import { dayKey } from '../domain/dates'
import { newId } from '../domain/ids'
import { createSeed } from '../domain/seed'
import type { AppState, DayKey, Id } from '../domain/types'
import type { Stack } from '../nav/routes'
import type { Saver } from './saver'
import type { SheetSpec, Toast } from './uiTypes'

export type UiState = {
  stack: Stack
  sheet: SheetSpec | null
  toasts: Toast[]
  moving: boolean
  banner: 'save-failed' | null
  /** The folder whose cards play one by one (full screen), or null. */
  playing: Id | null
}

export type AppStore = {
  data: AppState
  ui: UiState
  today: DayKey
  act(fn: (s: AppState, today: DayKey) => AppState, kind?: 'normal' | 'important'): void
  toast(text: string, action?: Toast['action']): void
  setUi(p: Partial<UiState>): void
  setToday(d: DayKey): void
}

export const SAVE_FAILED_TOAST = "Couldn't save. Trying again…"
const BANNER_AFTER = 3

let saver: Saver | null = null

/** boot() hands the store its saver; until then act() only updates memory. */
export function setSaver(s: Saver | null): void {
  saver = s
}

const initialNow = new Date()

export const useApp = create<AppStore>()((set, get) => ({
  // Placeholder until boot() puts the loaded document in.
  data: createSeed(initialNow),
  ui: { stack: [], sheet: null, toasts: [], moving: false, banner: null, playing: null },
  today: dayKey(initialNow, 4),
  act(fn, kind = 'normal') {
    set((s) => ({ data: fn(s.data, s.today) }))
    saver?.schedule(kind)
  },
  toast(text, action) {
    const t: Toast = action ? { id: newId(), text, action } : { id: newId(), text }
    set((s) => ({ ui: { ...s.ui, toasts: [...s.ui.toasts, t] } }))
  },
  setUi(p) {
    set((s) => ({ ui: { ...s.ui, ...p } }))
  },
  setToday(d) {
    if (get().today !== d) set({ today: d })
  },
}))

/** The saver's onError: a toast on every failure, the sticky banner from the 3rd, hidden after a good write (0). */
export function handleSaveError(failures: number): void {
  const { toast, setUi, ui } = useApp.getState()
  if (failures === 0) {
    if (ui.banner === 'save-failed') setUi({ banner: null })
    return
  }
  toast(SAVE_FAILED_TOAST)
  if (failures >= BANNER_AFTER && ui.banner !== 'save-failed') setUi({ banner: 'save-failed' })
}
