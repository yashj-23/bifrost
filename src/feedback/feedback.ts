// One call per moment: sound + haptic pattern (TECH-DESIGN §7, APP-GUIDE §10). The only feedback API screens use.
// Since v0.2.1 there are no Sound or Vibration settings (Yash, 2026-12-07): sound always plays at full volume and
// vibration is always on. Old documents still carry settings.sound / volume / vibration; nothing reads them.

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

const FULL = 1

export interface Feedback {
  play(m: Moment): void
  /** Starts the hold swell and hold ticks; the returned cancel stops both. */
  hold(): () => void
  /** Makes the AudioContext now (it takes ~100+ ms on a slow phone) so the first tap does not pay for it. */
  warm(): void
}

export function createFeedback(sound: Sound, haptics: Platform['haptics']): Feedback {
  function prepare(): void {
    sound.resume()
    sound.setVolume(FULL)
  }

  function hold(): () => void {
    prepare()
    const stopSwell = sound.swell()
    const stopBuzz = haptics.pattern(HAPTICS.holdStart)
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
      prepare()
      // holdStart has no one-shot sound: the swell needs a stop, so it lives in hold().
      if (m !== 'holdStart') sound.S[m as SoundName]()
      haptics.pattern(HAPTICS[m])
    },
    hold,
    warm: () => sound.warm(),
  }
}
