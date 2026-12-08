import { newId } from './ids'
import { nextColor, PALETTE } from './palette'
import { DEFAULT_SETTINGS } from './schema'
import type { AppState, Area } from './types'

const T = '2026-12-07T08:00:00.000Z'

function area(i: number, color: string, archived = false): Area {
  return { id: `a${i}`, name: `Area ${i}`, color, icon: 'book', keywords: [], archived, createdAt: T }
}

function stateWithAreas(colors: string[]): AppState {
  return {
    schemaVersion: 2,
    createdAt: T,
    areas: colors.map((c, i) => area(i, c)),
    steps: [],
    routines: [],
    routineLog: {},
    identities: [],
    checkins: {},
    priorities: [],
    folders: [],
    cards: [],
    dump: [],
    dailyPlan: [],
    pinSeen: {},
    ritual: { doneOn: null, day: null, areaIds: [] },
    settings: { ...DEFAULT_SETTINGS, reminders: { ...DEFAULT_SETTINGS.reminders } },
  }
}

describe('palette', () => {
  it('PALETTE has 20 unique colours', () => {
    expect(PALETTE).toHaveLength(20)
    expect(new Set(PALETTE.map((c) => c.toUpperCase())).size).toBe(20)
    expect(PALETTE[0]).toBe('#3B82F6')
    expect(PALETTE[19]).toBe('#E11D48')
  })

  it('nextColor skips colours in use', () => {
    const s = stateWithAreas(PALETTE.slice(0, 4))
    expect(nextColor(s)).toBe(PALETTE[4])
  })

  it('archived items free their colour', () => {
    const s = stateWithAreas(PALETTE.slice(0, 4))
    s.areas[0]!.archived = true
    expect(nextColor(s)).toBe(PALETTE[0])
  })

  it('counts identities, routines and folders too', () => {
    const s = stateWithAreas([PALETTE[0]!])
    s.identities.push({
      id: 'i1',
      name: 'Reader',
      areaId: 'a0',
      color: PALETTE[1]!,
      iam: '',
      lists: { thought: [], choice: [], behavior: [], feel: [], drop: [] },
      photoId: null,
      onHome: false,
      order: 0,
      archived: false,
      createdAt: T,
    })
    s.routines.push({ id: 'r1', name: 'Gym', color: PALETTE[2]!, days: [0], order: 0, archived: false, createdAt: T })
    s.folders.push({ id: 'f1', section: 'overview', name: 'Notes', color: PALETTE[3]!, icon: 'note', kind: 'notes', order: 0, parentId: null })
    expect(nextColor(s)).toBe(PALETTE[4])
  })

  it('case-insensitive', () => {
    const s = stateWithAreas(['#3b82f6'])
    expect(nextColor(s)).toBe(PALETTE[1])
  })

  it('all 20 used → least-used first', () => {
    const s = stateWithAreas([...PALETTE, PALETTE[3]!])
    const c = nextColor(s)
    expect(c).not.toBe(PALETTE[3])
    expect(PALETTE).toContain(c)
    // PALETTE[0] is used twice too → the first colour used once is PALETTE[1]
    s.areas.push(area(99, PALETTE[0]!))
    expect(nextColor(s)).toBe(PALETTE[1])
  })
})

describe('ids', () => {
  it('newId gives 1000 unique ids of length 10', () => {
    const ids = Array.from({ length: 1000 }, () => newId())
    expect(new Set(ids).size).toBe(1000)
    for (const id of ids) expect(id).toMatch(/^[0-9a-z]{10}$/)
  })
})
