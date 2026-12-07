// Restore from a backup file (TECH-DESIGN §4.6 import, steps 6–7), after the user said "Replace everything":
// a pre-import snapshot of the current data with its photo ids first, then the new photos and document in
// one transaction, then unused photos are collected.
import { dayKey } from '../domain/dates'
import type { AppState } from '../domain/types'
import { CURRENT_SCHEMA } from '../domain/migrations'
import type { Db, DocMeta } from './db'
import { gcPhotos, photoIdsOf, takeSnapshot } from './snapshots'
import { useApp } from './store'

export async function replaceAll(db: Db, incoming: { state: AppState; photos: Record<string, Blob> }, now: Date): Promise<void> {
  const current = useApp.getState().data
  // The snapshot holds the current data with its photo ids, so its photos survive the collection below.
  await takeSnapshot(db, 'pre-import', current, photoIdsOf(current))

  const { state, photos } = incoming
  // The store takes the new document before the write, so a save that starts meanwhile writes it too,
  // never the old one over it.
  const before = useApp.getState()
  useApp.setState({ data: state, today: dayKey(now, state.settings.dayStartHour) })
  try {
    const tx = db.transaction(['photos', 'doc'], 'readwrite', { durability: 'strict' })
    const meta: DocMeta = { schemaVersion: CURRENT_SCHEMA, savedAt: now.toISOString() }
    await Promise.all([
      ...Object.entries(photos).map(([id, blob]) => tx.objectStore('photos').put(blob, id)),
      tx.objectStore('doc').put(state, 'state'),
      tx.objectStore('doc').put(meta, 'meta'),
      tx.done,
    ])
  } catch (e) {
    useApp.setState({ data: before.data, today: before.today })
    throw e
  }
  // The restore is committed. A failed clean-up only leaves unused photos, collected next time,
  // so it must not be reported as a failed restore.
  await gcPhotos(db, state).catch(() => {})
}
