// Recovery copies (TECH-DESIGN §4.1). Retention: daily newest 7; pre-migration + pre-import newest 5
// together; raw-failure is pinned and never evicted. Photos live until no state and no snapshot uses them.
import { migrate } from '../domain/migrations'
import { repairDoc } from '../domain/repair'
import { AppStateSchema } from '../domain/schema'
import { newId } from '../domain/ids'
import type { AppState, DayKey } from '../domain/types'
import type { Db, SnapshotReason, SnapshotRecord } from './db'

export type SnapshotMeta = Pick<SnapshotRecord, 'id' | 'at' | 'reason' | 'pinned' | 'day'>

const DAILY_KEEP = 7
const BEFORE_CHANGE_KEEP = 5

// Strictly increasing times, so "newest" is never a tie, even for snapshots in the same millisecond.
let lastAt = 0
const nextAt = () => (lastAt = Math.max(Date.now(), lastAt + 1))

const toMeta = ({ id, at, reason, pinned, day }: SnapshotRecord): SnapshotMeta =>
  day === undefined ? { id, at, reason, pinned } : { id, at, reason, pinned, day }

const newestFirst = (a: SnapshotRecord, b: SnapshotRecord) => b.at.localeCompare(a.at)

export const photoIdsOf = (state: AppState): string[] =>
  state.identities.flatMap((i) => (i.photoId === null ? [] : [i.photoId]))

async function writeSnapshot(db: Db, record: Omit<SnapshotRecord, 'id' | 'at' | 'pinned'>): Promise<void> {
  const tx = db.transaction('snapshots', 'readwrite', { durability: 'strict' })
  const at = new Date(nextAt()).toISOString()
  await tx.store.put({ ...record, id: newId(), at, pinned: record.reason === 'raw-failure' })
  const all = await tx.store.getAll()
  const evict = [
    ...all
      .filter((s) => s.reason === 'daily')
      .sort((a, b) => (b.day ?? '').localeCompare(a.day ?? '') || newestFirst(a, b))
      .slice(DAILY_KEEP),
    ...all
      .filter((s) => s.reason === 'pre-migration' || s.reason === 'pre-import')
      .sort(newestFirst)
      .slice(BEFORE_CHANGE_KEEP),
  ]
  await Promise.all([...evict.filter((s) => !s.pinned).map((s) => tx.store.delete(s.id)), tx.done])
}

export function takeSnapshot(db: Db, reason: SnapshotReason, state: unknown, photoIds: string[]): Promise<void> {
  return writeSnapshot(db, { reason, state, photoIds })
}

export async function listSnapshots(db: Db): Promise<SnapshotMeta[]> {
  return (await db.getAll('snapshots')).sort(newestFirst).map(toMeta)
}

/** Reads a snapshot's state as an AppState (migrated and repaired if needed). Writes nothing. */
export async function restoreSnapshot(db: Db, id: string): Promise<AppState> {
  const record = await db.get('snapshots', id)
  if (!record) throw new Error(`No snapshot ${id}`)
  const { doc } = migrate(record.state)
  const parsed = AppStateSchema.safeParse(doc)
  if (parsed.success) return parsed.data
  const repaired = repairDoc(doc)
  if (!repaired) throw new Error('This snapshot could not be read')
  return repaired.state
}

/** The first call for a day takes a daily snapshot and returns true; later calls that day return false. */
export async function dailySnapshotIfNeeded(db: Db, state: AppState, today: DayKey): Promise<boolean> {
  const all = await db.getAll('snapshots')
  if (all.some((s) => s.reason === 'daily' && s.day === today)) return false
  await writeSnapshot(db, { reason: 'daily', day: today, state, photoIds: photoIdsOf(state) })
  return true
}

/** Deletes photo blobs that neither the live state nor any snapshot refers to. Returns how many. */
export async function gcPhotos(db: Db, liveState: AppState): Promise<number> {
  const tx = db.transaction(['photos', 'snapshots'], 'readwrite', { durability: 'strict' })
  const used = new Set(photoIdsOf(liveState))
  for (const s of await tx.objectStore('snapshots').getAll()) for (const id of s.photoIds) used.add(id)
  const unused = (await tx.objectStore('photos').getAllKeys()).filter((id) => !used.has(id))
  await Promise.all([...unused.map((id) => tx.objectStore('photos').delete(id)), tx.done])
  return unused.length
}
