import { IDBFactory } from 'fake-indexeddb'
import { createSeed } from '../domain/seed'
import type { AppState } from '../domain/types'
import { openDb, writeDoc } from './db'
import { replaceAll } from './importBackup'
import { useApp } from './store'

const NOW = new Date('2026-12-07T09:00:00')

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
})

async function setup() {
  const db = await openDb()
  const current = createSeed(NOW)
  await writeDoc(db, current, NOW)
  useApp.setState({ data: current, today: '2026-12-07' })
  const incoming: AppState = { ...createSeed(NOW), areas: [] }
  return { db, current, incoming }
}

/** Makes db.transaction throw for one exact set of stores; other calls pass through. */
function failTransaction(db: Awaited<ReturnType<typeof openDb>>, stores: string[]) {
  const real = db.transaction.bind(db)
  vi.spyOn(db, 'transaction').mockImplementation(((names: string | string[], ...rest: unknown[]) => {
    const list = ([] as string[]).concat(names)
    if (list.length === stores.length && stores.every((s) => list.includes(s))) throw new Error('disk full')
    return (real as (...a: unknown[]) => unknown)(names, ...rest)
  }) as typeof db.transaction)
}

test('a failed restore write puts the old data back in memory and leaves the disk alone', async () => {
  const { db, current, incoming } = await setup()
  failTransaction(db, ['photos', 'doc'])

  await expect(replaceAll(db, { state: incoming, photos: {} }, NOW)).rejects.toThrow('disk full')

  expect(useApp.getState().data).toEqual(current)
  expect(await db.get('doc', 'state')).toEqual(current)
})

test('a failed photo clean-up after the restore still counts as restored', async () => {
  const { db, incoming } = await setup()
  failTransaction(db, ['photos', 'snapshots'])

  await expect(replaceAll(db, { state: incoming, photos: {} }, NOW)).resolves.toBeUndefined()

  expect(useApp.getState().data).toEqual(incoming)
  expect(await db.get('doc', 'state')).toEqual(incoming)
})
