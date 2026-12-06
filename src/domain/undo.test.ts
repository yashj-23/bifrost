import { createSeed } from './seed'
import type { AppState } from './types'
import { removeWithUndo } from './undo'

// Local 09:00, so the day key is 2026-12-07 in any timezone.
const NOW = new Date(2026, 11, 7, 9, 0)
const TODAY = '2026-12-07'

function must<T>(x: T | undefined): T {
  if (x === undefined) throw new Error('missing test item')
  return x
}

function seed(): AppState {
  return createSeed(NOW)
}

function tick(s: AppState, identityId: string): AppState {
  return { ...s, checkins: { ...s.checkins, [identityId]: { [TODAY]: [true, false, false, false] } } }
}

describe('removeWithUndo', () => {
  it('undo restores at the same index', () => {
    const s = seed()
    const b = must(s.steps[1])
    const { state, undo } = removeWithUndo(s, 'steps', b.id)
    expect(state.steps).toHaveLength(s.steps.length - 1)
    expect(state.steps.some((x) => x.id === b.id)).toBe(false)
    const back = undo(state)
    expect(back.steps).toEqual(s.steps)
    expect(back.steps[1]).toEqual(b)
    // cards and dump use the same path
    const card = must(s.cards[2])
    const c = removeWithUndo(s, 'cards', card.id)
    expect(c.undo(c.state).cards).toEqual(s.cards)
    const item = must(s.dump[0])
    const d = removeWithUndo(s, 'dump', item.id)
    expect(d.state.dump.some((x) => x.id === item.id)).toBe(false)
    expect(d.undo(d.state).dump).toEqual(s.dump)
  })

  it('undo keeps changes made after the delete', () => {
    const s = seed()
    const b = must(s.steps[1])
    const identity = must(s.identities[0])
    const { state, undo } = removeWithUndo(s, 'steps', b.id)
    expect(state.steps.some((x) => x.id === b.id)).toBe(false)
    const later = tick(state, identity.id)
    const back = undo(later)
    expect(back.steps).toEqual(s.steps)
    expect(back.checkins[identity.id]?.[TODAY]).toEqual([true, false, false, false])
  })

  it('undo twice is harmless', () => {
    const s = seed()
    const b = must(s.steps[1])
    const { state, undo } = removeWithUndo(s, 'steps', b.id)
    expect(state.steps.some((x) => x.id === b.id)).toBe(false)
    const once = undo(state)
    const twice = undo(once)
    expect(twice.steps).toEqual(s.steps)
    expect(twice.steps.filter((x) => x.id === b.id)).toHaveLength(1)
    expect(twice).toBe(once)
  })

  it('undo after the list shrank clamps the index', () => {
    const s = seed()
    const last = must(s.steps[s.steps.length - 1])
    const { state, undo } = removeWithUndo(s, 'steps', last.id)
    const shrunk: AppState = { ...state, steps: state.steps.slice(0, 2) }
    const back = undo(shrunk)
    expect(back.steps).toHaveLength(3)
    expect(back.steps[2]).toEqual(last)
    expect(back.steps.slice(0, 2)).toEqual(s.steps.slice(0, 2))
  })

  it('removing a missing id changes nothing and undo is a no-op', () => {
    const s = seed()
    const { state, undo } = removeWithUndo(s, 'steps', 'nope')
    expect(state).toBe(s)
    expect(undo(state)).toBe(state)
  })

  it('does not mutate the input state', () => {
    const s = seed()
    const before = structuredClone(s)
    const { state, undo } = removeWithUndo(s, 'steps', must(s.steps[0]).id)
    undo(state)
    expect(s).toEqual(before)
  })
})
