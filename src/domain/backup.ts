import { CURRENT_SCHEMA, NewerSchemaError, migrate } from './migrations'
import { repairDoc } from './repair'
import type { AppState, DayKey } from './types'

// Backup file build and read (TECH-DESIGN §4.6). The same checks guard every import:
// size, JSON, app tag, schema version, migrate, structural repair with text cuts, photos.

export type BackupFile = {
  app: 'bifrost'
  schemaVersion: number
  exportedAt: string
  appVersion: string
  state: AppState
  photos: Record<string, string>
}

export type ReadResult =
  | {
      ok: true
      state: AppState
      photos: Record<string, Blob>
      preview: { areas: number; identities: number; checkins: number; since: DayKey | null }
      notes: string[]
    }
  | { ok: false; error: 'too-big' | 'not-json' | 'not-bifrost' | 'newer' | 'invalid' }

const MB = 1024 * 1024
const MAX_FILE = 30 * MB
const MAX_PHOTO = 2 * MB

const PHOTO_URL = /^data:image\/(jpeg|png);base64,([A-Za-z0-9+/]*={0,2})$/
const MAGIC: Record<string, number[]> = { jpeg: [0xff, 0xd8, 0xff], png: [0x89, 0x50, 0x4e, 0x47] }

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

export function buildBackup(state: AppState, photos: Record<string, string>, now: Date, appVersion: string): string {
  const file: BackupFile = { app: 'bifrost', schemaVersion: CURRENT_SCHEMA, exportedAt: now.toISOString(), appVersion, state, photos }
  return JSON.stringify(file)
}

/** A JPEG or PNG data URL that decodes to at most 2 MB of real image bytes, or null. */
function decodePhoto(url: unknown): Blob | null {
  if (typeof url !== 'string') return null
  const m = PHOTO_URL.exec(url)
  if (!m) return null
  const [, kind = '', b64 = ''] = m
  if (b64.length % 4 !== 0) return null
  const size = (b64.length / 4) * 3 - (b64.endsWith('==') ? 2 : b64.endsWith('=') ? 1 : 0)
  if (size === 0 || size > MAX_PHOTO) return null
  let bin: string
  try {
    bin = atob(b64)
  } catch {
    return null
  }
  const bytes = Uint8Array.from(bin, (c) => c.charCodeAt(0))
  if (!(MAGIC[kind] ?? []).every((b, i) => bytes[i] === b)) return null
  return new Blob([bytes], { type: `image/${kind}` })
}

export async function readBackup(text: string): Promise<ReadResult> {
  // 1. Size before parsing (UTF-16 code units, the length the picker gives us).
  if (text.length > MAX_FILE) return { ok: false, error: 'too-big' }

  // 2. JSON.
  let file: unknown
  try {
    file = JSON.parse(text)
  } catch {
    return { ok: false, error: 'not-json' }
  }

  // 3. Ours.
  if (typeof file !== 'object' || file === null || (file as { app?: unknown }).app !== 'bifrost') {
    return { ok: false, error: 'not-bifrost' }
  }
  const { schemaVersion, state: rawState, photos: rawPhotos } = file as Record<string, unknown>

  // 4. Schema version: the file header or the document itself may say "newer".
  if (typeof schemaVersion === 'number' && schemaVersion > CURRENT_SCHEMA) return { ok: false, error: 'newer' }
  let migrated: unknown
  try {
    migrated = migrate(rawState).doc
  } catch (e) {
    return { ok: false, error: e instanceof NewerSchemaError ? 'newer' : 'invalid' }
  }

  // 5. Structural repair: unknown keys stripped, broken entries dropped, long text cut.
  const repaired = repairDoc(migrated)
  if (repaired === null) return { ok: false, error: 'invalid' }
  const { state } = repaired
  const notes = [...repaired.fixes]

  // Photos: only real JPEG/PNG data URLs up to 2 MB.
  const photos: Record<string, Blob> = {}
  let broken = 0
  if (typeof rawPhotos === 'object' && rawPhotos !== null && !Array.isArray(rawPhotos)) {
    for (const [id, url] of Object.entries(rawPhotos)) {
      const blob = decodePhoto(url)
      if (blob) photos[id] = blob
      else broken++
    }
  }
  if (broken > 0) notes.push(`Dropped ${plural(broken, 'broken photo', 'broken photos')}`)

  // An identity whose photo was dropped (or never in the file) gets no photo.
  let missing = 0
  state.identities = state.identities.map((i) => {
    if (i.photoId === null || i.photoId in photos) return i
    if (!(rawPhotos && typeof rawPhotos === 'object' && i.photoId in rawPhotos)) missing++
    return { ...i, photoId: null }
  })
  if (missing > 0) notes.push(`Removed ${plural(missing, 'missing photo', 'missing photos')}`)

  // Preview counts.
  let checkins = 0
  let since: DayKey | null = null
  for (const days of Object.values(state.checkins)) {
    for (const day of Object.keys(days)) {
      checkins++
      if (since === null || day < since) since = day
    }
  }

  return {
    ok: true,
    state,
    photos,
    preview: { areas: state.areas.length, identities: state.identities.length, checkins, since },
    notes,
  }
}
