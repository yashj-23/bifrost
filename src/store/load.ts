// Load (TECH-DESIGN §4.2). Nothing is ever wiped automatically: a newer document is left untouched,
// and a broken one is saved as a pinned raw-failure snapshot before anything else happens.
import { migrate as migrateDoc, NewerSchemaError, CURRENT_SCHEMA } from '../domain/migrations'
import { repairDoc } from '../domain/repair'
import { AppStateSchema } from '../domain/schema'
import { createSeed } from '../domain/seed'
import type { AppState } from '../domain/types'
import { writeDoc, type Db } from './db'
import { listSnapshots, takeSnapshot, type SnapshotMeta } from './snapshots'

export type LoadResult =
  | { kind: 'ok'; state: AppState; fixes: string[] }
  | { kind: 'newer'; version: number }
  | {
      kind: 'unreadable'
      snapshots: SnapshotMeta[]
      /** false when boot failed before the stored document was pinned: adopting a copy would overwrite it. */
      pinned?: false
    }

export interface LoadOptions {
  /** Tests inject a fake migration chain here. */
  migrate?: (doc: unknown) => { doc: unknown; from: number }
}

/** Photo ids in a document that may be broken: any string `photoId` on any identity-like entry. */
function rawPhotoIds(raw: unknown): string[] {
  const identities = (raw as { identities?: unknown } | null)?.identities
  if (!Array.isArray(identities)) return []
  return identities.flatMap((i) => {
    const id = (i as { photoId?: unknown } | null)?.photoId
    return typeof id === 'string' ? [id] : []
  })
}

/** Pins the raw document, unless the newest pinned copy is already the same document. */
async function pinRaw(db: Db, raw: unknown): Promise<void> {
  const json = JSON.stringify(raw)
  const pinned = (await listSnapshots(db)).find((s) => s.reason === 'raw-failure')
  if (pinned && JSON.stringify((await db.get('snapshots', pinned.id))?.state) === json) return
  await takeSnapshot(db, 'raw-failure', raw, rawPhotoIds(raw))
}

export async function load(db: Db, now: Date, opts: LoadOptions = {}): Promise<LoadResult> {
  const raw = await db.get('doc', 'state')

  if (raw === undefined) {
    const state = createSeed(now)
    await writeDoc(db, state, now)
    return { kind: 'ok', state, fixes: [] }
  }

  let doc: unknown
  let from: number
  try {
    // Migrations get a copy, so `raw` stays the exact stored document for the snapshot and the pin,
    // even if a step changes its input in place.
    ;({ doc, from } = (opts.migrate ?? migrateDoc)(structuredClone(raw)))
  } catch (e) {
    if (e instanceof NewerSchemaError) return { kind: 'newer', version: e.version }
    await pinRaw(db, raw)
    return { kind: 'unreadable', snapshots: await listSnapshots(db) }
  }
  // Only a real document is migrated; anything else (garbage) goes to repair and is pinned once, not snapshotted.
  const migrated = from < CURRENT_SCHEMA && typeof raw === 'object' && raw !== null
  // `raw` was never handed to the migration, so this is the document as it was before migrating.
  if (migrated) await takeSnapshot(db, 'pre-migration', raw, rawPhotoIds(raw))

  const parsed = AppStateSchema.safeParse(doc)
  if (parsed.success) {
    if (migrated) await writeDoc(db, parsed.data, now)
    return { kind: 'ok', state: parsed.data, fixes: [] }
  }

  await pinRaw(db, raw)
  const repaired = repairDoc(doc)
  if (!repaired) return { kind: 'unreadable', snapshots: await listSnapshots(db) }
  await writeDoc(db, repaired.state, now)
  return { kind: 'ok', state: repaired.state, fixes: repaired.fixes }
}
