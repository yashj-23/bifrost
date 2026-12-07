import { describe, expect, it, vi } from 'vitest'
import type { Settings } from '../domain/types'
import { createFakePlatform } from '../platform/fake'
import { createFakeAudio } from '../test/fakeAudio'
import { createFeedback, type Moment } from './feedback'
import { createSound } from './sound'

// Old documents still carry sound / volume / vibration; feedback ignores them.
// The argument is the old saved settings the feedback must ignore; it is not passed anywhere on purpose.
function setup(old: Partial<Settings> = {}) {
  void old
  const fake = createFakeAudio()
  const sound = createSound(fake.asContext)
  const platform = createFakePlatform()
  const fb = createFeedback(sound, platform.haptics)
  const patterns = () => platform.calls.filter((c) => c.name === 'haptics.pattern').map((c) => c.args[0])
  return { fake, platform, fb, patterns, sound }
}

describe('createFeedback', () => {
  it('always plays sound at full volume and vibrates, whatever old saved settings say', () => {
    // v0.2.1: Yash removed the Sound and Vibration settings: sound is always on at full, vibration always on.
    const { fake, fb, patterns, sound } = setup({ sound: false, vibration: false, volume: 0.2 })
    const vol = vi.spyOn(sound, 'setVolume')
    fb.play('on')
    fb.hold()()
    expect(vol).toHaveBeenCalledWith(1)
    expect(fake.counts.createOscillator).toBeGreaterThan(0)
    expect(patterns()).toEqual([[10, 40, 14], [4, 140, 4, 140, 4, 140, 4]])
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

  it('sets the master gain to full on every play', () => {
    const { fake, fb } = setup({ volume: 0.3 })
    fb.play('tap')
    expect(fake.gains.map((g) => g.gain.value)).toContain(1)
    expect(fake.gains.map((g) => g.gain.value)).not.toContain(0.3)
  })

  it('resumes a suspended context on play', () => {
    const fake = createFakeAudio('suspended')
    const sound = createSound(fake.asContext)
    sound.warm()
    createFeedback(sound, createFakePlatform().haptics).play('tap')
    expect(fake.counts.resume).toBe(1)
  })

  it('warm() makes the audio context ahead of the first sound, without playing anything', () => {
    let made = 0
    const fake = createFakeAudio()
    const sound = createSound(() => { made++; return fake.asContext() })
    const platform = createFakePlatform()
    const fb = createFeedback(sound, platform.haptics)
    fb.warm()
    expect(made).toBe(1)
    expect(fake.counts.createOscillator).toBe(0)
    expect(platform.calls).toEqual([])
    fb.play('tap')
    expect(made).toBe(1)
  })
})
