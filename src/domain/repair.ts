import { z } from 'zod'
import { LIMITS, clampText } from './limits'
import { CURRENT_SCHEMA } from './migrations'
import {
  AppStateSchema,
  AreaSchema,
  CardSchema,
  DEFAULT_SETTINGS,
  DumpItemSchema,
  FolderSchema,
  IdentitySchema,
  RoutineSchema,
  SettingsSchema,
  StepSchema,
  TicksSchema,
} from './schema'
import type { AppState } from './types'

// Load-time repair (TECH-DESIGN §4.2): fix one field at a time and keep everything else.
// Each fix adds one plain-English line for the "We fixed {n} small problem(s)" notice.

type Raw = Record<string, unknown>
type Noun = readonly [one: string, many: string]

const count = (n: number, [one, many]: Noun) => `${n} ${n === 1 ? one : many}`

const broken = ([one, many]: Noun): Noun => [`broken ${one}`, `broken ${many}`]

const isObject = (v: unknown): v is Raw => typeof v === 'object' && v !== null && !Array.isArray(v)

const shape = AppStateSchema.shape

/** Top-level arrays: each entry is checked on its own; a broken entry is dropped. */
const ARRAYS = {
  areas: [AreaSchema, ['area', 'areas']],
  steps: [StepSchema, ['step', 'steps']],
  routines: [RoutineSchema, ['routine', 'routines']],
  identities: [IdentitySchema, ['identity', 'identities']],
  priorities: [shape.priorities.element, ['priority', 'priorities']],
  folders: [FolderSchema, ['folder', 'folders']],
  cards: [CardSchema, ['card', 'cards']],
  dump: [DumpItemSchema, ['dump item', 'dump items']],
  dailyPlan: [shape.dailyPlan.element, ['daily plan', 'daily plans']],
} as const satisfies Record<string, readonly [z.ZodType, Noun]>

/**
 * Repairs one record entry. Returns the kept value and how many inner items were dropped,
 * or null when the entry itself is broken and must go (counted as 1).
 */
type EntryRepair = (v: unknown) => { value: unknown; dropped: number } | null

/** Keeps the inner items that pass `schema` and drops only the bad ones. */
const keepGood =
  <S extends z.ZodType>(container: 'array' | 'object', schema: S): EntryRepair =>
  (v) => {
    if (container === 'array') {
      if (!Array.isArray(v)) return null
      const kept = v.flatMap((item) => {
        const p = schema.safeParse(item)
        return p.success ? [p.data] : []
      })
      return { value: kept, dropped: v.length - kept.length }
    }
    if (!isObject(v)) return null
    const kept: Raw = {}
    let dropped = 0
    for (const [k, item] of Object.entries(v)) {
      const p = schema.safeParse(item)
      if (p.success) kept[k] = p.data
      else dropped++
    }
    return { value: kept, dropped }
  }

const whole =
  (schema: z.ZodType): EntryRepair =>
  (v) => {
    const p = schema.safeParse(v)
    return p.success ? { value: p.data, dropped: 0 } : null
  }

/**
 * Top-level records: each key is checked on its own. Nested day lists/maps are repaired one
 * level deeper, so one bad day drops only that day, never a whole history (§4.2).
 */
const RECORDS = {
  routineLog: [keepGood('array', z.string()), ['routine log entry', 'routine log entries'], 'routine log'],
  checkins: [keepGood('object', TicksSchema), ['check-in', 'check-ins'], 'check-ins'],
  pinSeen: [whole(z.string()), ['pin record', 'pin records'], 'pin history'],
} as const satisfies Record<string, readonly [EntryRepair, Noun, string]>

const DEFAULT_RITUAL: AppState['ritual'] = { doneOn: null, day: null, areaIds: [] }

const KNOWN_KEYS = Object.keys(shape)

export function repairDoc(raw: unknown): { state: AppState; fixes: string[] } | null {
  // 1. Not an object, or an object that has none of our fields: nothing to repair.
  if (!isObject(raw) || !KNOWN_KEYS.some((k) => k in raw)) return null
  const fixes: string[] = []
  const out: Raw = {}

  const missingOrBroken = (key: string, label: string) =>
    fixes.push(raw[key] === undefined ? `Restored missing ${label}` : `Replaced broken ${label}`)

  // 2 + 3. Arrays: drop broken entries; a missing or invalid array becomes [].
  for (const [key, [schema, noun]] of Object.entries(ARRAYS)) {
    const value = raw[key]
    if (!Array.isArray(value)) {
      missingOrBroken(key, noun[1])
      out[key] = []
      continue
    }
    const kept: unknown[] = []
    for (const entry of value) {
      const parsed = schema.safeParse(entry)
      if (parsed.success) kept.push(parsed.data)
    }
    if (kept.length < value.length) fixes.push(`Removed ${count(value.length - kept.length, broken(noun))}`)
    out[key] = kept
  }

  // 2 + 3. Records: drop broken entries; a missing or invalid record becomes {}.
  for (const [key, [repairEntry, noun, label]] of Object.entries(RECORDS)) {
    const value = raw[key]
    if (!isObject(value)) {
      missingOrBroken(key, label)
      out[key] = {}
      continue
    }
    const kept: Raw = {}
    let dropped = 0
    for (const [k, v] of Object.entries(value)) {
      const repaired = repairEntry(v)
      if (repaired === null) dropped++
      else {
        kept[k] = repaired.value
        dropped += repaired.dropped
      }
    }
    if (dropped > 0) fixes.push(`Removed ${count(dropped, broken(noun))}`)
    out[key] = kept
  }

  // 3. Scalars.
  if (raw.schemaVersion !== CURRENT_SCHEMA) missingOrBroken('schemaVersion', 'data version')
  out.schemaVersion = CURRENT_SCHEMA
  if (typeof raw.createdAt === 'string') out.createdAt = raw.createdAt
  else {
    missingOrBroken('createdAt', 'start date')
    out.createdAt = new Date().toISOString()
  }

  // 3. Objects merged key by key: a bad value resets only its own key.
  out.settings = mergeByKey(raw, 'settings', SettingsSchema.shape, DEFAULT_SETTINGS, ['setting', 'settings'], fixes)
  out.ritual = mergeByKey(raw, 'ritual', shape.ritual.shape, DEFAULT_RITUAL, ['morning ritual field', 'morning ritual fields'], fixes)

  const state = out as AppState

  // 4. Text over the limit is cut by characters as the user sees them.
  let shortened = 0
  const clamp = (s: string, max: number) => {
    const r = clampText(s, max)
    if (r.cut) shortened++
    return r.text
  }
  state.areas = state.areas.map((a) => ({ ...a, name: clamp(a.name, LIMITS.name) }))
  state.steps = state.steps.map((s) => ({ ...s, text: clamp(s.text, LIMITS.line) }))
  state.routines = state.routines.map((r) => ({ ...r, name: clamp(r.name, LIMITS.line) }))
  state.identities = state.identities.map((i) => ({
    ...i,
    name: clamp(i.name, LIMITS.name),
    iam: clamp(i.iam, LIMITS.iam),
    lists: {
      thought: i.lists.thought.map((l) => clamp(l, LIMITS.line)),
      choice: i.lists.choice.map((l) => clamp(l, LIMITS.line)),
      behavior: i.lists.behavior.map((l) => clamp(l, LIMITS.line)),
      feel: i.lists.feel.map((l) => clamp(l, LIMITS.line)),
      drop: i.lists.drop.map((l) => clamp(l, LIMITS.line)),
    },
  }))
  state.folders = state.folders.map((f) => ({ ...f, name: clamp(f.name, LIMITS.name) }))
  state.cards = state.cards.map((c) => ({ ...c, text: clamp(c.text, LIMITS.card) }))
  state.dump = state.dump.map((d) => ({ ...d, text: clamp(d.text, LIMITS.line) }))
  state.priorities = state.priorities.map((p) => ({ ...p, line: clamp(p.line, LIMITS.line) }))
  if (shortened > 0) fixes.push(`Shortened ${count(shortened, ['long line', 'long lines'])}`)

  // 5. References to missing ids. Identity areaId is kept on purpose: the "Other" group shows it.
  const areaIds = new Set(state.areas.map((a) => a.id))
  const identityIds = new Set(state.identities.map((i) => i.id))

  const priorities = state.priorities.filter((p) => areaIds.has(p.areaId))
  const lostPriorities = state.priorities.length - priorities.length
  if (lostPriorities > 0) fixes.push(`Removed ${count(lostPriorities, ['priority', 'priorities'])} for a missing area`)
  state.priorities = priorities

  let lostPins = 0
  let unlinked = 0
  state.cards = state.cards.map((c) => {
    let card = c
    if (Array.isArray(card.pinAreaIds)) {
      const pins = card.pinAreaIds.filter((id) => areaIds.has(id))
      lostPins += card.pinAreaIds.length - pins.length
      if (pins.length !== card.pinAreaIds.length) card = { ...card, pinAreaIds: pins }
    }
    if (card.identityId !== null && !identityIds.has(card.identityId)) {
      unlinked++
      card = { ...card, identityId: null }
    }
    return card
  })
  if (lostPins > 0) fixes.push(`Removed ${count(lostPins, ['pin', 'pins'])} to a missing area`)
  if (unlinked > 0) fixes.push(`Unlinked ${count(unlinked, ['card', 'cards'])} from a missing identity`)

  // onHome > 4: keep the first 4 in the order the user sees them.
  const homeIds = state.identities
    .map((identity, index) => ({ identity, index }))
    .filter(({ identity }) => identity.onHome)
    .sort((x, y) => x.identity.order - y.identity.order || x.index - y.index)
    .map(({ identity }) => identity.id)
  if (homeIds.length > 4) {
    const keep = new Set(homeIds.slice(0, 4))
    state.identities = state.identities.map((i) => (i.onHome && !keep.has(i.id) ? { ...i, onHome: false } : i))
    fixes.push(`Took ${count(homeIds.length - 4, ['identity', 'identities'])} off Home (max 4)`)
  }

  // 6. The result must pass the structural schema.
  const parsed = AppStateSchema.safeParse(state)
  return parsed.success ? { state: parsed.data, fixes } : null
}

function mergeByKey<T extends Raw>(
  raw: Raw,
  key: string,
  fields: Record<string, z.ZodType>,
  defaults: T,
  noun: Noun,
  fixes: string[],
): T {
  const value = raw[key]
  if (!isObject(value)) {
    fixes.push(value === undefined ? `Restored missing ${noun[1]}` : `Replaced broken ${noun[1]}`)
    return structuredClone(defaults)
  }
  const out: Raw = {}
  let reset = 0
  for (const [k, schema] of Object.entries(fields)) {
    const parsed = schema.safeParse(value[k])
    if (parsed.success) out[k] = parsed.data
    else {
      out[k] = structuredClone(defaults[k])
      reset++
    }
  }
  if (reset > 0) fixes.push(`Reset ${count(reset, noun)} to ${reset === 1 ? 'its default' : 'their defaults'}`)
  return out as T
}
