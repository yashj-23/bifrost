import { IDBFactory } from 'fake-indexeddb'
import { beforeEach, describe, expect, it } from 'vitest'
import { CURRENT_SCHEMA } from '../domain/migrations'
import { createSeed } from '../domain/seed'
import { openDb } from './db'
import { load } from './load'
import { listSnapshots } from './snapshots'

const NOW = new Date('2026-12-07T09:00:00')

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
})

describe('load', () => {
  it('empty db seeds and saves', async () => {
    const db = await openDb()
    const result = await load(db, NOW)
    expect(result.kind).toBe('ok')
    if (result.kind !== 'ok') return
    expect(result.state.areas).toHaveLength(4)
    expect(result.fixes).toEqual([])
    expect(await db.get('doc', 'state')).toEqual(result.state)
    expect(await db.get('doc', 'meta')).toEqual({ schemaVersion: CURRENT_SCHEMA, savedAt: NOW.toISOString() })
  })

  it('older doc migrates with a pre-migration snapshot', async () => {
    const db = await openDb()
    const { dump: _dump, ...rest } = createSeed(NOW)
    void _dump
    const v0 = { ...rest, schemaVersion: 0 }
    await db.put('doc', v0, 'state')
    // A fake v0 -> v1 step: v0 had no brain dump.
    const migrate = (doc: unknown) => ({ doc: { ...(doc as object), schemaVersion: 2, dump: [] }, from: 0 })

    const result = await load(db, NOW, { migrate })

    expect(result.kind).toBe('ok')
    if (result.kind !== 'ok') return
    expect(result.fixes).toEqual([])
    expect(result.state.dump).toEqual([])
    expect(await db.get('doc', 'state')).toEqual(result.state)
    const snaps = await listSnapshots(db)
    expect(snaps.map((s) => s.reason)).toEqual(['pre-migration'])
    expect((await db.get('snapshots', snaps[0]!.id))?.state).toEqual(v0)
  })

  it('pre-migration snapshot keeps the original even when a migration changes its input in place', async () => {
    const db = await openDb()
    const { dump: _dump, ...rest } = createSeed(NOW)
    void _dump
    const v0 = { ...rest, schemaVersion: 0 }
    await db.put('doc', v0, 'state')
    const original = structuredClone(v0)
    // An impure v0 -> v1 step that edits the document it is given.
    const migrate = (d: unknown) => {
      const m = d as { schemaVersion: number; dump: unknown[] }
      m.schemaVersion = 2
      m.dump = []
      return { doc: d, from: 0 }
    }

    const result = await load(db, NOW, { migrate })

    expect(result.kind).toBe('ok')
    const snaps = await listSnapshots(db)
    expect(snaps.map((s) => s.reason)).toEqual(['pre-migration'])
    expect((await db.get('snapshots', snaps[0]!.id))?.state).toEqual(original)
  })

  it('migrated-then-broken doc pins the original document, not the migrated one', async () => {
    const db = await openDb()
    const v0 = { schemaVersion: 0, areas: 'broken' }
    await db.put('doc', v0, 'state')
    const original = structuredClone(v0)
    const migrate = (d: unknown) => {
      ;(d as { schemaVersion: number }).schemaVersion = 1
      return { doc: d, from: 0 }
    }

    await load(db, NOW, { migrate })

    const snaps = await listSnapshots(db)
    const pinned = snaps.find((s) => s.reason === 'raw-failure')
    expect(pinned).toBeDefined()
    expect((await db.get('snapshots', pinned!.id))?.state).toEqual(original)
  })

  it('newer doc is untouched', async () => {
    const db = await openDb()
    await db.put('doc', { schemaVersion: 99 }, 'state')
    const before = JSON.stringify(await db.get('doc', 'state'))

    expect(await load(db, NOW)).toEqual({ kind: 'newer', version: 99 })

    expect(JSON.stringify(await db.get('doc', 'state'))).toBe(before)
    expect(await db.get('doc', 'meta')).toBeUndefined()
    expect(await listSnapshots(db)).toEqual([])
  })

  it('broken doc repaired and raw copy pinned', async () => {
    const db = await openDb()
    const raw = createSeed(NOW) as unknown as { steps: unknown[] }
    raw.steps.push({ id: 'bad', text: 42 })
    await db.put('doc', raw, 'state')

    const result = await load(db, NOW)

    expect(result.kind).toBe('ok')
    if (result.kind !== 'ok') return
    expect(result.fixes).toEqual(['Removed 1 broken step'])
    expect(result.state.steps).toHaveLength(raw.steps.length - 1)
    const snaps = await listSnapshots(db)
    expect(snaps).toHaveLength(1)
    expect(snaps[0]).toMatchObject({ reason: 'raw-failure', pinned: true })
    expect((await db.get('snapshots', snaps[0]!.id))?.state).toEqual(raw)
    // The repaired document is saved, so the next open loads cleanly.
    expect(await db.get('doc', 'state')).toEqual(result.state)
    const again = await load(db, NOW)
    expect(again).toMatchObject({ kind: 'ok', fixes: [] })
    expect(await listSnapshots(db)).toHaveLength(1)
  })

  it('unreadable doc', async () => {
    const db = await openDb()
    await db.put('doc', 'garbage', 'state')

    const result = await load(db, NOW)

    expect(result.kind).toBe('unreadable')
    if (result.kind !== 'unreadable') return
    expect(result.snapshots).toHaveLength(1)
    expect(result.snapshots[0]).toMatchObject({ reason: 'raw-failure', pinned: true })
    expect(result.snapshots[0]).not.toHaveProperty('state')
    expect((await db.get('snapshots', result.snapshots[0]!.id))?.state).toBe('garbage')
    expect(await db.get('doc', 'state')).toBe('garbage')
    expect(await db.get('doc', 'meta')).toBeUndefined()
    // Opening again does not pile up identical pinned copies.
    const again = await load(db, NOW)
    expect(again.kind).toBe('unreadable')
    expect(await listSnapshots(db)).toHaveLength(1)
  })
})

describe('load keeps photos of pinned copies', () => {
  it('raw-failure snapshot records the photo ids of the broken document', async () => {
    const db = await openDb()
    const raw = createSeed(NOW) as unknown as { identities: { photoId: unknown }[]; steps: unknown[] }
    raw.identities[0]!.photoId = 'p1'
    raw.steps.push({ broken: true })
    await db.put('doc', raw, 'state')
    await load(db, NOW)
    const [snap] = await listSnapshots(db)
    expect((await db.get('snapshots', snap!.id))?.photoIds).toEqual(['p1'])
  })
})
