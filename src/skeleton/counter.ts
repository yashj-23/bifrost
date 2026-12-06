// Throwaway walking-skeleton store. Its own DB name, so it never collides with the real
// `becoming` DB that Slice A creates. The strict-durability write is the pattern Slice A reuses.
import { openDB, type IDBPDatabase } from 'idb'

const STORE = 'kv'

export function openCounterDb(): Promise<IDBPDatabase> {
  return openDB('becoming-skeleton', 1, {
    upgrade(db) { db.createObjectStore(STORE) },
  })
}

export async function readCount(db: IDBPDatabase): Promise<number> {
  return ((await db.get(STORE, 'count')) as number | undefined) ?? 0
}

export async function increment(db: IDBPDatabase): Promise<number> {
  const tx = db.transaction(STORE, 'readwrite', { durability: 'strict' })
  const next = (((await tx.store.get('count')) as number | undefined) ?? 0) + 1
  await tx.store.put(next, 'count')
  await tx.done
  return next
}
