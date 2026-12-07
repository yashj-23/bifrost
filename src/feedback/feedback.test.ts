import { describe, expect, it } from 'vitest'
import { DEFAULT_SETTINGS } from '../domain/schema'
import type { Settings } from '../domain/types'
import { createFakePlatform } from '../platform/fake'
import { createFakeAudio } from '../test/fakeAudio'
import { createFeedback, type Moment } from './feedback'
import { createSound } from './sound'

function setup(over: Partial<Settings> = {}) {
  const fake = createFakeAudio()
  const sound = createSound(fake.asContext)
  const platform = createFakePlatform()
  const settings: Settings = { ...DEFAULT_SETTINGS, ...over }
  const fb = createFeedback(sound, platform.haptics, () => settings)
  const patterns = () => platform.calls.filter((c) => c.name === 'haptics.pattern').map((c) => c.args[0])
  return { fake, platform, fb, patterns, settings }
}

describe('createFeedback', () => {
  it('sound off → no notes, no haptics', () => {
    // The prototype's one "Sounds and vibration" switch turned off = both settings off.
    const { fake, platform, fb } = setup({ sound: false, vibration: false })
    for (const m of ['tap', 'open', 'close', 'on', 'off', 'done', 'holdStart'] as Moment[]) fb.play(m)
    fb.hold()()
    expect(fake.counts.createOscillator).toBe(0)
    expect(platform.calls.filter((c) => c.name.startsWith('haptics'))).toEqual([])
  })

  it('sound off, vibration on → haptics only', () => {
    const { fake, fb, patterns } = setup({ sound: false, vibration: true })
    fb.play('on')
    expect(fake.counts.createOscillator).toBe(0)
    expect(patterns()).toEqual([[10, 40, 14]])
  })

  it('vibration off → sound plays, no haptics', () => {
    const { fake, platform, fb } = setup({ vibration: false })
    fb.play('tap')
    fb.hold()()
    expect(fake.counts.createOscillator).toBe(4) // tap note (3 partials) + swell
    expect(platform.calls.filter((c) => c.name.startsWith('haptics'))).toEqual([])
  })

  it('done plays 5 notes and the done pattern', () => {
    const { fake, fb, patterns } = setup()
    fb.play('done')
    expect(fake.counts.createOscillator).toBe(15)
    expect(patterns()).toEqual([[12, 60, 12, 60, 30]])
  })

  it('maps each moment to its haptic pattern', () => {
    const { fb, patterns } = setup()
    for (const m of ['tap', 'open', 'close', 'on', 'off', 'done'] as Moment[]) fb.play(m)
    expect(patterns()).toEqual([[5], [7], [5], [10, 40, 14], [7], [12, 60, 12, 60, 30]])
  })

  it("play('holdStart') gives the hold ticks but no swell that could never be stopped", () => {
    const { fake, fb, patterns } = setup()
    fb.play('holdStart')
    expect(patterns()).toEqual([[4, 140, 4, 140, 4, 140, 4]])
    expect(fake.counts.createOscillator).toBe(0)
  })

  it('hold() returns a cancel that stops the swell and calls the haptics cancel', () => {
    const { fake, platform, fb, patterns } = setup()
    const cancel = fb.hold()
    expect(patterns()).toEqual([[4, 140, 4, 140, 4, 140, 4]])
    const swell = fake.oscillators[0]!
    expect(swell.stopped).toEqual([])
    expect(platform.calls.some((c) => c.name === 'haptics.cancel')).toBe(false)
    cancel()
    expect(swell.stopped.length).toBe(1)
    expect(platform.calls.filter((c) => c.name === 'haptics.cancel').length).toBe(1)
    cancel() // a second cancel is harmless
    expect(swell.stopped.length).toBe(1)
    expect(platform.calls.filter((c) => c.name === 'haptics.cancel').length).toBe(1)
  })

  it('applies settings.volume to the master gain and reads settings on every play', () => {
    const { fake, fb, settings } = setup({ volume: 0.3 })
    fb.play('tap')
    expect(fake.gains.map((g) => g.gain.value)).toContain(0.3)
    settings.sound = false
    const before = fake.counts.createOscillator
    fb.play('tap')
    expect(fake.counts.createOscillator).toBe(before)
  })

  it('resumes a suspended context on play', () => {
    const fake = createFakeAudio('suspended')
    const sound = createSound(fake.asContext)
    sound.warm()
    createFeedback(sound, createFakePlatform().haptics, () => DEFAULT_SETTINGS).play('tap')
    expect(fake.counts.resume).toBe(1)
  })
})
