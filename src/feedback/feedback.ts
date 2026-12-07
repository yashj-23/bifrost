// One call per moment: sound + haptic pattern, respecting settings.sound / vibration / volume
// (TECH-DESIGN §7, APP-GUIDE §10). The only feedback API screens use.

import type { Settings } from '../domain/types'
import type { Platform } from '../platform/types'
import type { Sound, SoundName } from './sound'

export type Moment = 'tap' | 'open' | 'close' | 'on' | 'off' | 'done' | 'holdStart'

/** Vibration patterns from the prototype's buzz() calls (on, off, on… in ms). */
export const HAPTICS: Record<Moment, number[]> = {
  tap: [5],
  open: [7],
  close: [5],
  on: [10, 40, 14],
  off: [7],
  done: [12, 60, 12, 60, 30],
  holdStart: [4, 140, 4, 140, 4, 140, 4],
}

export interface Feedback {
  play(m: Moment): void
  /** Starts the hold swell and hold ticks; the returned cancel stops both. */
  hold(): () => void
}

export function createFeedback(sound: Sound, haptics: Platform['haptics'], getSettings: () => Settings): Feedback {
  function prepare(): Settings {
    const s = getSettings()
    if (s.sound) {
      sound.resume()
      sound.setVolume(s.volume)
    }
    return s
  }

  function hold(): () => void {
    const s = prepare()
    const stopSwell = s.sound ? sound.swell() : () => {}
    const stopBuzz = s.vibration ? haptics.pattern(HAPTICS.holdStart) : () => {}
    let done = false
    return () => {
      if (done) return
      done = true
      stopSwell()
      stopBuzz()
    }
  }

  return {
    play(m) {
      const s = prepare()
      // holdStart has no one-shot sound: the swell needs a stop, so it lives in hold().
      if (s.sound && m !== 'holdStart') sound.S[m as SoundName]()
      if (s.vibration) haptics.pattern(HAPTICS[m])
    },
    hold,
  }
}
