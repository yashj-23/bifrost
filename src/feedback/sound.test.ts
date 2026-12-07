import { describe, expect, it, vi } from 'vitest'
import { createFakeAudio } from '../test/fakeAudio'
import { createSound, snap } from './sound'

describe('snap', () => {
  it('snaps to the nearest C-pentatonic note', () => {
    expect(snap(260)).toBeCloseTo(261.63, 2)
    expect(snap(500)).toBeCloseTo(523.26, 2)
  })

  it('covers octaves -2..+3 like the prototype', () => {
    expect(snap(60)).toBeCloseTo(65.4075, 2) // 261.63 / 4
    expect(snap(3500)).toBeCloseTo(3520, 2) // 440 * 8
    expect(snap(10000)).toBeCloseTo(3520, 2) // nothing above octave +3
  })
})

describe('createSound', () => {
  it('builds the prototype chain: compressor -20/3, echo .19/.28/1700/.22', () => {
    const fake = createFakeAudio()
    const nodes: Record<string, unknown>[] = []
    const ctx = fake.ctx
    const wrap = <T extends (...a: never[]) => unknown>(fn: T) => ((...a: Parameters<T>) => { const n = fn(...a) as Record<string, unknown>; nodes.push(n); return n }) as T
    ctx.createDynamicsCompressor = wrap(ctx.createDynamicsCompressor)
    ctx.createDelay = wrap(ctx.createDelay)
    ctx.createBiquadFilter = wrap(ctx.createBiquadFilter)
    const s = createSound(fake.asContext)
    s.warm()
    const comp = nodes.find((n) => n.kind === 'compressor') as { threshold: { value: number }; ratio: { value: number } }
    expect(comp.threshold.value).toBe(-20)
    expect(comp.ratio.value).toBe(3)
    const delay = nodes.find((n) => n.kind === 'delay') as { delayTime: { value: number } }
    expect(delay.delayTime.value).toBe(0.19)
    const lp = nodes.find((n) => n.kind === 'biquad') as { type: string; frequency: { value: number } }
    expect(lp.type).toBe('lowpass')
    expect(lp.frequency.value).toBe(1700)
    const gainValues = fake.gains.map((g) => g.gain.value)
    expect(gainValues).toContain(0.28)
    expect(gainValues).toContain(0.22)
  })

  it('note mixes the partials [1,1,sine] [4,.16,sine] [2,.1,triangle]', () => {
    const fake = createFakeAudio()
    const s = createSound(fake.asContext)
    s.note(440)
    expect(fake.oscillators.map((o) => [o.frequency.value, o.type])).toEqual([[440, 'sine'], [1760, 'sine'], [880, 'triangle']])
    expect(fake.oscillators.every((o) => o.started.length === 1 && o.stopped.length === 1)).toBe(true)
  })

  it('done plays 5 notes', () => {
    const fake = createFakeAudio()
    createSound(fake.asContext).S.done()
    expect(fake.counts.createOscillator).toBe(15)
    const fundamentals = fake.oscillators.filter((_, i) => i % 3 === 0).map((o) => o.frequency.value)
    expect(fundamentals).toEqual([523.25, 659.25, 783.99, 1046.5, 1318.5])
  })

  it('fx plays one snapped note', () => {
    const fake = createFakeAudio()
    createSound(fake.asContext).fx(800)
    expect(fake.oscillators[0]!.frequency.value).toBeCloseTo(784, 2)
    expect(fake.counts.createOscillator).toBe(3)
  })

  it('setVolume sets the master gain', () => {
    const fake = createFakeAudio()
    const s = createSound(fake.asContext)
    s.setVolume(0.4)
    s.warm()
    expect(fake.gains.map((g) => g.gain.value)).toContain(0.4)
    s.setVolume(0.7)
    expect(fake.gains.map((g) => g.gain.value)).toContain(0.7)
  })

  it('swell rises 261.63 → 523.25 over .65 s and its stop fades and stops the oscillator', () => {
    const fake = createFakeAudio()
    const stop = createSound(fake.asContext).swell()
    const o = fake.oscillators[0]!
    expect(o.type).toBe('triangle')
    expect(o.frequency.events).toEqual([{ name: 'set', args: [261.63, 0] }, { name: 'exp', args: [523.25, 0.65] }])
    expect(o.stopped).toEqual([])
    stop()
    expect(o.stopped).toEqual([0.15])
  })

  it('resume() calls ctx.resume when suspended', async () => {
    const fake = createFakeAudio('suspended')
    const s = createSound(fake.asContext)
    s.resume() // no context yet: nothing to resume, and none is created
    expect(fake.counts.resume).toBe(0)
    s.warm()
    s.resume()
    expect(fake.counts.resume).toBe(1)
    await Promise.resolve()
    s.resume() // running now
    expect(fake.counts.resume).toBe(1)
  })

  it('warm() creates the context once', () => {
    const fake = createFakeAudio()
    const factory = vi.fn(fake.asContext)
    const s = createSound(factory)
    expect(factory).not.toHaveBeenCalled()
    s.warm()
    s.warm()
    s.S.tap()
    s.swell()()
    expect(factory).toHaveBeenCalledTimes(1)
  })

  it('a factory that throws leaves the kit silent instead of crashing', () => {
    const s = createSound(() => { throw new Error('no audio') })
    expect(() => { s.warm(); s.S.done(); s.swell()(); s.fx(500); s.resume() }).not.toThrow()
  })
})
