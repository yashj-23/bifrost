// Slice C Task 4: photo blobs in IndexedDB and the object URLs that show them.
import { act, renderHook, waitFor } from '@testing-library/react'
import { IDBFactory } from 'fake-indexeddb'
import { setPhoto } from '../domain/identities'
import { createSeed } from '../domain/seed'
import { openDb } from './db'
import { loadPhoto, savePhoto, setPhotoDb, usePhotoUrl } from './photos'
import { gcPhotos, takeSnapshot } from './snapshots'

const NOW = new Date(2026, 11, 8, 10)

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
  setPhotoDb(null)
})

test('savePhoto stores the blob under a new id', async () => {
  const db = await openDb()
  setPhotoDb(db)
  const id = await savePhoto(new Blob(['a'], { type: 'image/jpeg' }))
  // fake-indexeddb's structured clone doesn't keep Blob methods in jsdom: check it is stored, not its bytes.
  expect(await db.getAllKeys('photos')).toEqual([id])
  expect(await loadPhoto(id)).not.toBeNull()
  expect(await loadPhoto('nope')).toBeNull()
})

test('without a db (tests, recovery) photos live in memory', async () => {
  const id = await savePhoto(new Blob(['m']))
  expect(await (await loadPhoto(id))!.text()).toBe('m')
})

test('setting a new photo keeps the old blob until gcPhotos; a snapshot keeps it longer', async () => {
  const db = await openDb()
  setPhotoDb(db)
  const p1 = await savePhoto(new Blob(['1']))
  const seed = createSeed(NOW)
  let s = setPhoto(seed, seed.identities[0]!.id, p1)
  await takeSnapshot(db, 'daily', s, [p1])
  const p2 = await savePhoto(new Blob(['2']))
  s = setPhoto(s, seed.identities[0]!.id, p2)
  expect((await db.getAllKeys('photos')).sort()).toEqual([p1, p2].sort())
  expect(await gcPhotos(db, s)).toBe(0)
  expect(await db.get('photos', p1)).toBeDefined()
})

test('object URL is revoked when the photo changes and on unmount', async () => {
  let n = 0
  const create = vi.fn(() => `blob:${++n}`)
  const revoke = vi.fn()
  vi.stubGlobal('URL', Object.assign(URL, { createObjectURL: create, revokeObjectURL: revoke }))
  const a = await savePhoto(new Blob(['a']))
  const b = await savePhoto(new Blob(['b']))
  const { result, rerender, unmount } = renderHook(({ id }: { id: string | null }) => usePhotoUrl(id), { initialProps: { id: a as string | null } })
  await waitFor(() => expect(result.current).toBe('blob:1'))
  rerender({ id: b })
  await waitFor(() => expect(result.current).toBe('blob:2'))
  expect(revoke).toHaveBeenCalledWith('blob:1')
  rerender({ id: null })
  expect(result.current).toBeNull()
  expect(revoke).toHaveBeenCalledWith('blob:2')
  act(() => rerender({ id: a }))
  await waitFor(() => expect(result.current).toBe('blob:3'))
  unmount()
  expect(revoke).toHaveBeenCalledWith('blob:3')
  vi.unstubAllGlobals()
})
