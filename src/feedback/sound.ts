// Web Audio marimba kit, ported from the prototype's audio(), note(), S, fx() and swell()
// (design/prototype2/index.html). Soft marimba-like notes on the C major pentatonic scale with a
// small echo. This file only makes sound: settings and haptics live in feedback.ts.

const PENTA = [261.63, 293.66, 329.63, 392, 440]

/** The nearest C-pentatonic note to f, over octaves -2..+3 (prototype `snap`). */
export function snap(f: number): number {
  let best = f
  let dm = 9
  for (let o = -2; o <= 3; o++) {
    for (const p of PENTA) {
      const n = p * 2 ** o
      const d = Math.abs(Math.log(n / f))
      if (d < dm) { dm = d; best = n }
    }
  }
  return best
}

export interface NoteOptions { at?: number; dur?: number; vol?: number; bright?: number }
export type SoundName = 'tap' | 'open' | 'close' | 'on' | 'off' | 'done'

export interface Sound {
  note(f: number, o?: NoteOptions): void
  S: Record<SoundName, () => void>
  /** A soft rising tone for a hold; returns a stop that fades it out. */
  swell(): () => void
  fx(f: number): void
  setVolume(v: number): void
  /** Creates the AudioContext (call on the first pointerdown). */
  warm(): void
  /** Resumes the context if Android suspended it. Never creates one. */
  resume(): void
}

const PARTIALS: [number, number, OscillatorType][] = [[1, 1, 'sine'], [4, 0.16, 'sine'], [2, 0.1, 'triangle']]
const noop = () => {}

export function createSound(ctxFactory: () => AudioContext): Sound {
  let ac: AudioContext | null = null
  let out: GainNode | null = null
  let failed = false
  let volume = 0.9 // the prototype's master gain; feedback sets settings.volume

  function audio(): { a: AudioContext; out: GainNode } | null {
    if (ac && out) return { a: ac, out }
    if (failed) return null
    try {
      const a = ctxFactory()
      const comp = a.createDynamicsCompressor()
      comp.threshold.value = -20
      comp.ratio.value = 3
      comp.connect(a.destination)
      const o = a.createGain()
      o.gain.value = volume
      o.connect(comp)
      const dl = a.createDelay(), fb = a.createGain(), lp = a.createBiquadFilter(), wet = a.createGain()
      dl.delayTime.value = 0.19
      fb.gain.value = 0.28
      lp.type = 'lowpass'
      lp.frequency.value = 1700
      wet.gain.value = 0.22
      o.connect(dl); dl.connect(lp); lp.connect(fb); fb.connect(dl); lp.connect(wet); wet.connect(comp)
      ac = a
      out = o
      return { a, out: o }
    } catch {
      failed = true
      return null
    }
  }

  function note(f: number, { at = 0, dur = 0.45, vol = 0.13, bright = 1 }: NoteOptions = {}) {
    const au = audio()
    if (!au) return
    try {
      const { a } = au
      const t = a.currentTime + 0.01 + at, g = a.createGain(), lp = a.createBiquadFilter()
      lp.type = 'lowpass'
      lp.frequency.value = 2600 * bright
      lp.connect(g)
      g.connect(au.out)
      g.gain.setValueAtTime(0, t)
      g.gain.linearRampToValueAtTime(vol, t + 0.01)
      g.gain.exponentialRampToValueAtTime(0.0008, t + dur)
      for (const [m, v, type] of PARTIALS) {
        const o = a.createOscillator(), og = a.createGain()
        o.type = type
        o.frequency.value = f * m
        og.gain.setValueAtTime(v, t)
        og.gain.exponentialRampToValueAtTime(0.0005, t + (m > 1 ? dur * 0.35 : dur))
        o.connect(og).connect(lp)
        o.start(t)
        o.stop(t + dur + 0.05)
      }
    } catch { /* sound is never worth a crash */ }
  }

  const S: Record<SoundName, () => void> = {
    tap: () => { note(880, { dur: 0.25, vol: 0.07, bright: 0.7 }) },
    open: () => { note(523.25, { dur: 0.55, vol: 0.09 }); note(783.99, { at: 0.07, dur: 0.65, vol: 0.08 }) },
    close: () => { note(659.25, { dur: 0.45, vol: 0.08 }); note(392, { at: 0.06, dur: 0.55, vol: 0.08 }) },
    on: () => { note(783.99, { dur: 0.6, vol: 0.12 }); note(1174.66, { at: 0.06, dur: 0.5, vol: 0.05 }) },
    off: () => { note(329.63, { dur: 0.35, vol: 0.09, bright: 0.45 }) },
    done: () => { [523.25, 659.25, 783.99, 1046.5, 1318.5].forEach((f, i) => note(f, { at: i * 0.09, dur: 1.2, vol: 0.1 })) },
  }

  function swell(): () => void {
    const au = audio()
    if (!au) return noop
    try {
      const { a } = au
      const t = a.currentTime, o = a.createOscillator(), g = a.createGain(), lp = a.createBiquadFilter()
      o.type = 'triangle'
      o.frequency.setValueAtTime(261.63, t)
      o.frequency.exponentialRampToValueAtTime(523.25, t + 0.65)
      lp.type = 'lowpass'
      lp.frequency.value = 900
      g.gain.setValueAtTime(0, t)
      g.gain.linearRampToValueAtTime(0.05, t + 0.6)
      o.connect(lp).connect(g).connect(au.out)
      o.start(t)
      let stopped = false
      return () => {
        if (stopped) return
        stopped = true
        try {
          const n = a.currentTime
          g.gain.cancelScheduledValues(n)
          g.gain.setValueAtTime(g.gain.value, n)
          g.gain.linearRampToValueAtTime(0, n + 0.12)
          o.stop(n + 0.15)
        } catch { /* already gone */ }
      }
    } catch {
      return noop
    }
  }

  return {
    note,
    S,
    swell,
    fx: (f) => note(snap(f), { dur: 0.35, vol: 0.08 }),
    setVolume(v) {
      volume = v
      if (out) out.gain.value = v
    },
    warm() { audio() },
    resume() {
      if (ac && ac.state === 'suspended') ac.resume().catch(noop)
    },
  }
}
