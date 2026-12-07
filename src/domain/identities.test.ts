// Slice C Task 1: identities, the 4 daily ticks and tile lines.
import { archiveArea } from './areas'
import {
  archiveIdentity,
  createIdentity,
  editIdentity,
  fillTicks,
  identitiesByArea,
  setOnHome,
  setPhoto,
  tileLines,
  ticksOf,
  toggleTick,
} from './identities'
import { nextColor } from './palette'
import { createSeed } from './seed'
import type { AppState } from './types'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08'
const seed = () => createSeed(NOW)
const first = (s: AppState) => s.identities[0]!

test('toggle on and off', () => {
  const s = seed()
  const id = first(s).id
  expect(ticksOf(s, id, TODAY)).toEqual([false, false, false, false])
  const on = toggleTick(s, id, 2, TODAY)
  expect(ticksOf(on, id, TODAY)).toEqual([false, false, true, false])
  expect(ticksOf(on, id, '2026-12-07')).toEqual([false, false, false, false])
  const off = toggleTick(on, id, 2, TODAY)
  expect(ticksOf(off, id, TODAY)).toEqual([false, false, false, false])
})

test('tile lines use first lines, an empty list says "Add one in Edit"', () => {
  const i = first(seed())
  expect(tileLines(i)).toEqual([i.lists.thought[0], i.lists.choice[0], i.lists.behavior[0], i.lists.feel[0]])
  const empty = { ...i, lists: { ...i.lists, choice: [], feel: ['  '] } }
  const [, c, , f] = tileLines(empty)
  expect(c).toBe('Add one in Edit')
  expect(f).toBe('Add one in Edit')
})

test('edit drops empty lines, trims and clamps to 100', () => {
  const s = seed()
  const id = first(s).id
  const long = 'x'.repeat(150)
  const e = editIdentity(s, id, { name: '  Coder  ', lists: { ...first(s).lists, behavior: ['  Ship it ', '', '   ', long] } })
  const i = e.identities[0]!
  expect(i.name).toBe('Coder')
  expect(i.lists.behavior).toEqual(['Ship it', 'x'.repeat(100)])
  expect(editIdentity(s, id, { name: '   ' }).identities[0]!.name).toBe(first(s).name)
  expect(editIdentity(s, id, { iam: 'y'.repeat(200) }).identities[0]!.iam).toHaveLength(120)
})

test('create uses next colour, empty lists, no history', () => {
  const s = seed()
  const areaId = s.areas[0]!.id
  const color = nextColor(s)
  const c = createIdentity(s, { name: 'Reader', iam: 'I am someone who reads', areaId, color: undefined }, NOW)
  const i = c.identities.at(-1)!
  expect(c.identities).toHaveLength(s.identities.length + 1)
  expect(i).toMatchObject({ name: 'Reader', iam: 'I am someone who reads', areaId, color, photoId: null, archived: false, onHome: false })
  expect(i.lists).toEqual({ thought: [], choice: [], behavior: [], feel: [], drop: [] })
  expect(i.createdAt).toBe(NOW.toISOString())
  expect(c.checkins[i.id]).toBeUndefined()
  expect(createIdentity(s, { name: '  ', iam: '', areaId, color: undefined }, NOW)).toBe(s)
})

test('setPhoto stores the photo id', () => {
  const s = seed()
  expect(setPhoto(s, first(s).id, 'p1').identities[0]!.photoId).toBe('p1')
  expect(setPhoto(setPhoto(s, first(s).id, 'p1'), first(s).id, null).identities[0]!.photoId).toBeNull()
})

test('onHome max 4: a fifth is blocked and the state is unchanged', () => {
  const s = seed()
  expect(s.identities.filter((i) => i.onHome)).toHaveLength(4)
  const fifth = s.identities.find((i) => !i.onHome)!
  const r = setOnHome(s, fifth.id, true)
  expect(r.blocked).toBe(true)
  expect(r.state).toBe(s)
  const off = setOnHome(s, first(s).id, false)
  expect(off.blocked).toBe(false)
  const r2 = setOnHome(off.state, fifth.id, true)
  expect(r2.blocked).toBe(false)
  expect(r2.state.identities.find((i) => i.id === fifth.id)!.onHome).toBe(true)
})

test('archive removes from home', () => {
  const s = seed()
  const a = archiveIdentity(s, first(s).id).identities[0]!
  expect(a.archived).toBe(true)
  expect(a.onHome).toBe(false)
})

test('grouping puts archived-area identities in Other, drops archived identities and empty groups', () => {
  const s = seed()
  const groups = identitiesByArea(s)
  expect(groups.every((g) => g.identities.length > 0)).toBe(true)
  expect(groups.some((g) => g.area === null)).toBe(false)
  const gone = first(s).areaId
  const archived = archiveArea(s, gone)
  const g2 = identitiesByArea(archived)
  const other = g2.find((g) => g.area === null)!
  expect(other.identities.map((i) => i.id)).toEqual(s.identities.filter((i) => i.areaId === gone).map((i) => i.id))
  expect(g2.at(-1)!.area).toBeNull()
  const hidden = identitiesByArea(archiveIdentity(s, first(s).id))
  expect(hidden.flatMap((g) => g.identities).some((i) => i.id === first(s).id)).toBe(false)
})

test('fillTicks sets all 4 for today only', () => {
  const s0 = seed()
  const id = first(s0).id
  const s = toggleTick(s0, id, 0, '2026-12-07')
  const f = fillTicks(s, id, TODAY)
  expect(ticksOf(f, id, TODAY)).toEqual([true, true, true, true])
  expect(ticksOf(f, id, '2026-12-07')).toEqual([true, false, false, false])
})
