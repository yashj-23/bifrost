// The Android back button (TECH-DESIGN §6): closes, in order, the open sheet, the card player, the top layer;
// at Home it minimizes the app.
import { useApp, type UiState } from '../store/store'
import { closeTopSheet, hasOpenSheet } from '../ui/Sheet'
import { pop } from './Stack'

export type BackAction = 'close-sheet' | 'close-player' | 'pop' | 'minimize'

export function handleBack(ui: UiState): BackAction {
  if (ui.sheet !== null || hasOpenSheet()) return 'close-sheet'
  if (ui.playing) return 'close-player'
  if (ui.stack.length > 0) return 'pop'
  return 'minimize'
}

/** Does what handleBack decides. `minimize` is the platform's (App.minimizeApp on Android). */
export function runBack(minimize: () => void | Promise<void>): void {
  const { ui, setUi } = useApp.getState()
  switch (handleBack(ui)) {
    case 'close-sheet':
      closeTopSheet()
      if (ui.sheet !== null) setUi({ sheet: null })
      return
    case 'close-player':
      setUi({ playing: null })
      return
    case 'pop':
      pop()
      return
    case 'minimize':
      void minimize()
  }
}
