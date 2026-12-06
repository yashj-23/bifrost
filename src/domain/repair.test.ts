import { repairDoc } from './repair'
import { AppStateSchema, DEFAULT_SETTINGS } from './schema'
import { createSeed } from './seed'
import type { AppState } from './types'

const NOW = new Date(2026, 11, 7, 9, 0)

/** A loosely typed copy of the seed, so a test can break any field. */
function rawSeed(): Record<string, unknown> & AppState {
  return structuredClone(createSeed(NOW)) as Record<string, unknown> & AppState
}

describe('repairDoc', () => {
  it('valid doc → no fixes', () => {
    const doc = rawSeed()
    const result = repairDoc(structuredClone(doc))
    expect(result).not.toBeNull()
    expect(result!.fixes).toEqual([])
    expect(result!.state).toEqual(doc)
  })

  it('one broken step dropped, the rest kept', () => {
    const doc = rawSeed()
    const [a, b, c] = doc.steps as [AppState['steps'][number], AppState['steps'][number], AppState['steps'][number]]
    doc.steps = [a, { ...b, text: 5 as unknown as string }, c]
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.steps).toEqual([a, c])
    expect(result!.fixes).toContain('Removed 1 broken step')
  })

  it('missing settings → defaults', () => {
    const doc = rawSeed()
    delete (doc as Record<string, unknown>).settings
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.settings).toEqual(DEFAULT_SETTINGS)
    expect(result!.fixes.length).toBeGreaterThan(0)
  })

  it('partial settings merged', () => {
    const doc = rawSeed()
    ;(doc as Record<string, unknown>).settings = { sound: false }
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.settings).toEqual({ ...DEFAULT_SETTINGS, sound: false })
    expect(result!.fixes.length).toBeGreaterThan(0)
  })

  it('invalid setting value resets only that key', () => {
    const doc = rawSeed()
    doc.settings = { ...DEFAULT_SETTINGS, sound: false, volume: 7 }
    const result = repairDoc(doc)
    expect(result!.state.settings).toEqual({ ...DEFAULT_SETTINGS, sound: false })
    expect(result!.fixes).toContain('Reset 1 setting to its default')
  })

  it('long text shortened', () => {
    const doc = rawSeed()
    doc.steps[0] = { ...doc.steps[0]!, text: 'a'.repeat(150) }
    doc.cards[0] = { ...doc.cards[0]!, text: '👨‍👩‍👧'.repeat(300) }
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.steps[0]!.text).toBe('a'.repeat(100))
    expect(result!.state.cards[0]!.text).toBe('👨‍👩‍👧'.repeat(280))
    expect(result!.fixes).toContain('Shortened 2 long lines')
  })

  it('dangling priority removed', () => {
    const doc = rawSeed()
    const kept = doc.priorities
    doc.priorities = [...kept, { areaId: 'nope', line: 'Gone area' }]
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.priorities).toEqual(kept)
    expect(result!.fixes).toContain('Removed 1 priority for a missing area')
  })

  it('dangling pinAreaIds and identityId cleared, identity areaId kept', () => {
    const doc = rawSeed()
    const areaId = doc.areas[0]!.id
    doc.cards[0] = { ...doc.cards[0]!, pinAreaIds: [areaId, 'gone'], identityId: 'missing' }
    doc.identities[0] = { ...doc.identities[0]!, areaId: 'deleted-area' }
    const result = repairDoc(doc)
    expect(result!.state.cards[0]!.pinAreaIds).toEqual([areaId])
    expect(result!.state.cards[0]!.identityId).toBeNull()
    expect(result!.state.identities[0]!.areaId).toBe('deleted-area')
    expect(result!.fixes).toContain('Removed 1 pin to a missing area')
    expect(result!.fixes).toContain('Unlinked 1 card from a missing identity')
  })

  it('more than 4 onHome trimmed to 4', () => {
    const doc = rawSeed()
    doc.identities = doc.identities.map((i) => ({ ...i, onHome: true }))
    expect(doc.identities.length).toBeGreaterThan(4)
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    const onHome = result!.state.identities.filter((i) => i.onHome)
    expect(onHome).toHaveLength(4)
    const firstFour = [...doc.identities].sort((x, y) => x.order - y.order).slice(0, 4).map((i) => i.id)
    expect(onHome.map((i) => i.id).sort()).toEqual(firstFour.sort())
    expect(result!.fixes).toContain('Took 1 identity off Home (max 4)')
  })

  it('broken record entries dropped, the rest kept', () => {
    const doc = rawSeed()
    const rid = doc.routines[0]!.id
    ;(doc as Record<string, unknown>).routineLog = { [rid]: ['2026-12-06'], bad: 'x' }
    const result = repairDoc(doc)
    expect(result!.state.routineLog).toEqual({ [rid]: ['2026-12-06'] })
    expect(result!.fixes).toContain('Removed 1 broken routine log entry')
  })

  it('one broken check-in day dropped, the other days kept', () => {
    const doc = rawSeed()
    const iid = doc.identities[0]!.id
    const days: Record<string, unknown> = {}
    for (let d = 1; d <= 28; d++) days[`2026-11-${String(d).padStart(2, '0')}`] = [true, false, true, false]
    const good = structuredClone(days)
    days['2026-11-29'] = [true]
    ;(doc as Record<string, unknown>).checkins = { [iid]: days }
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.checkins).toEqual({ [iid]: good })
    expect(result!.fixes).toContain('Removed 1 broken check-in')
  })

  it('a check-in entry that is not an object is dropped whole', () => {
    const doc = rawSeed()
    const iid = doc.identities[0]!.id
    ;(doc as Record<string, unknown>).checkins = { [iid]: { '2026-11-01': [true, true, true, true] }, bad: 'x' }
    const result = repairDoc(doc)
    expect(result!.state.checkins).toEqual({ [iid]: { '2026-11-01': [true, true, true, true] } })
    expect(result!.fixes).toContain('Removed 1 broken check-in')
  })

  it('one broken routine log day dropped, the rest kept', () => {
    const doc = rawSeed()
    const rid = doc.routines[0]!.id
    ;(doc as Record<string, unknown>).routineLog = { [rid]: ['2026-01-01', '2026-01-02', 7] }
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(result!.state.routineLog).toEqual({ [rid]: ['2026-01-01', '2026-01-02'] })
    expect(result!.fixes).toContain('Removed 1 broken routine log entry')
  })

  it('missing top-level array → empty, with a fix line', () => {
    const doc = rawSeed()
    delete (doc as Record<string, unknown>).dump
    const result = repairDoc(doc)
    expect(result!.state.dump).toEqual([])
    expect(result!.fixes).toContain('Restored missing dump items')
  })

  it('the result passes AppStateSchema', () => {
    const doc = rawSeed()
    ;(doc as Record<string, unknown>).ritual = 'broken'
    ;(doc as Record<string, unknown>).schemaVersion = 'x'
    const result = repairDoc(doc)
    expect(result).not.toBeNull()
    expect(() => AppStateSchema.parse(result!.state)).not.toThrow()
  })

  it('garbage returns null', () => {
    expect(repairDoc(rawSeed())).not.toBeNull()
    expect(repairDoc('hello')).toBeNull()
    expect(repairDoc(null)).toBeNull()
    expect(repairDoc([])).toBeNull()
    expect(repairDoc(42)).toBeNull()
  })

  it('an object with none of our fields returns null', () => {
    expect(repairDoc({ areas: [] })).not.toBeNull()
    expect(repairDoc({})).toBeNull()
    expect(repairDoc({ foo: 1 })).toBeNull()
  })
})
