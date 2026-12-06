import { IDBFactory } from 'fake-indexeddb'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { CURRENT_SCHEMA } from '../domain/migrations'
import { createSeed } from '../domain/seed'
import type { AppState } from '../domain/types'
import { openDb, type Db } from './db'
import { createSaver } from './saver'

const NOW = new Date('2026-12-07T09:00:00')

/** An in-memory stand-in for the idb database: records every write and can fail or hold one. */
function fakeDb() {
  const stored = new Map<string, unknown>()
  const writes: unknown[] = []
  const txArgs: unknown[][] = []
  const attemptsAt: number[] = []
  let failNext = 0
  let held: { promise: Promise<void>; release: () => void } | null = null
  const db = {
    transaction(...args: unknown[]) {
      attemptsAt.push(Date.now())
      txArgs.push(args)
      if (failNext > 0) {
        failNext--
        throw new Error('disk full')
      }
      const puts = new Map<string, unknown>()
      const gate = held?.promise ?? Promise.resolve()
      held = null
      const store = {
        put: (value: unknown, key: string) => {
          puts.set(key, structuredClone(value))
          return Promise.resolve(key)
        },
      }
      return {
        objectStore: () => store,
        done: gate.then(() => {
          for (const [k, v] of puts) stored.set(k, v)
          writes.push(puts.get('state'))
        }),
      }
    },
  }
  return {
    db: db as unknown as Db,
    stored,
    writes,
    txArgs,
    attemptsAt,
    failTimes(n: number) {
      failNext = n
    },
    hold() {
      let release!: () => void
      const promise = new Promise<void>((r) => (release = r))
      held = { promise, release }
      return release
    },
  }
}

const SEED = createSeed(NOW)

function stateWith(n: number): AppState {
  const s = SEED
  return { ...s, dump: [{ id: `d${n}`, text: `item ${n}`, type: 'Note', createdAt: NOW.toISOString() }] } as AppState
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout', 'Date'] })
  vi.setSystemTime(0)
})

afterEach(() => {
  vi.useRealTimers()
})

describe('createSaver', () => {
  it('debounces normal saves', async () => {
    const f = fakeDb()
    let state = stateWith(0)
    const saver = createSaver({ db: f.db, getState: () => state, onError: vi.fn() })

    for (let i = 1; i <= 5; i++) {
      state = stateWith(i)
      saver.schedule()
      await vi.advanceTimersByTimeAsync(20)
    }
    expect(f.writes).toHaveLength(0)
    expect(saver.pending).toBe(true)

    // the last schedule was at 80 ms, so the write is due at 330 ms, not 250 ms
    await vi.advanceTimersByTimeAsync(200)
    expect(f.writes).toHaveLength(0)
    await vi.advanceTimersByTimeAsync(49)
    expect(f.writes).toHaveLength(1)
    expect(f.writes[0]).toEqual(stateWith(5))
    expect(f.txArgs[0]).toEqual([['doc'], 'readwrite', { durability: 'strict' }])
    expect(f.stored.get('meta')).toEqual({ schemaVersion: CURRENT_SCHEMA, savedAt: expect.any(String) })
    expect(saver.pending).toBe(false)

    await vi.advanceTimersByTimeAsync(5000)
    expect(f.writes).toHaveLength(1)
  })

  it('important waits for idle', async () => {
    const f = fakeDb()
    const state = stateWith(1)
    const idleQueue: Array<() => void> = []
    const saver = createSaver({
      db: f.db,
      getState: () => state,
      onError: vi.fn(),
      idle: (fn) => idleQueue.push(fn),
    })

    saver.schedule('important')
    await vi.advanceTimersByTimeAsync(5000)
    expect(f.writes).toHaveLength(0)
    expect(idleQueue).toHaveLength(1)

    idleQueue[0]?.()
    await vi.advanceTimersByTimeAsync(0)
    expect(f.writes).toEqual([state])
  })

  it('important falls back to a 700 ms timeout without requestIdleCallback', async () => {
    const f = fakeDb()
    const state = stateWith(1)
    const saver = createSaver({ db: f.db, getState: () => state, onError: vi.fn() })

    expect(typeof globalThis.requestIdleCallback).toBe('undefined')
    saver.schedule('important')
    await vi.advanceTimersByTimeAsync(699)
    expect(f.writes).toHaveLength(0)
    await vi.advanceTimersByTimeAsync(1)
    expect(f.writes).toEqual([state])
  })

  it('single flight', async () => {
    const f = fakeDb()
    let state = stateWith(1)
    const saver = createSaver({ db: f.db, getState: () => state, onError: vi.fn() })

    const release = f.hold()
    saver.schedule()
    await vi.advanceTimersByTimeAsync(250)
    expect(f.txArgs).toHaveLength(1) // first write started and is held open

    state = stateWith(2)
    saver.schedule()
    await vi.advanceTimersByTimeAsync(250)
    state = stateWith(3)
    saver.schedule()
    await vi.advanceTimersByTimeAsync(1000)
    expect(f.txArgs).toHaveLength(1) // nothing starts while the first write runs

    release()
    await vi.advanceTimersByTimeAsync(0)
    expect(f.writes).toEqual([stateWith(1), stateWith(3)])

    await vi.advanceTimersByTimeAsync(5000)
    expect(f.txArgs).toHaveLength(2)
    expect(saver.pending).toBe(false)
  })

  it('retry never writes stale state', async () => {
    const f = fakeDb()
    let state = stateWith(1)
    const onError = vi.fn()
    const saver = createSaver({ db: f.db, getState: () => state, onError })

    f.failTimes(1)
    saver.schedule()
    await vi.advanceTimersByTimeAsync(250)
    expect(onError).toHaveBeenCalledWith(1)
    expect(f.stored.has('state')).toBe(false)

    state = stateWith(2)
    await vi.advanceTimersByTimeAsync(1000)
    expect(f.writes).toEqual([stateWith(2)])
    expect(f.stored.get('state')).toEqual(stateWith(2))
  })

  it('onError after 3 failures', async () => {
    const f = fakeDb()
    const onError = vi.fn()
    const saver = createSaver({ db: f.db, getState: () => stateWith(1), onError })

    f.failTimes(Infinity)
    saver.schedule()
    await vi.advanceTimersByTimeAsync(250 + 1000 + 2000 + 4000)

    const t0 = f.attemptsAt[0] ?? NaN
    expect(f.attemptsAt.slice(0, 4).map((t) => t - t0)).toEqual([0, 1000, 3000, 7000])
    expect(onError.mock.calls.filter(([n]) => n === 3)).toHaveLength(1)
    expect(onError.mock.calls.map(([n]) => n)).toEqual([1, 2, 3, 4])
    expect(f.writes).toHaveLength(0)
    expect(saver.pending).toBe(true)
  })

  it('reports 0 after a good write that follows failures', async () => {
    const f = fakeDb()
    const onError = vi.fn()
    const saver = createSaver({ db: f.db, getState: () => stateWith(1), onError })

    f.failTimes(3)
    saver.schedule()
    await vi.advanceTimersByTimeAsync(250 + 1000 + 2000 + 4000)
    expect(onError.mock.calls.map(([n]) => n)).toEqual([1, 2, 3, 0])
    expect(f.writes).toEqual([stateWith(1)])
  })

  it('flush writes immediately when dirty, no-op when clean', async () => {
    vi.useRealTimers()
    globalThis.indexedDB = new IDBFactory()
    const db = await openDb()
    const state = stateWith(7)
    const saver = createSaver({ db, getState: () => state, onError: vi.fn(), now: () => NOW.getTime() })
    const spy = vi.spyOn(db, 'transaction')

    await saver.flush()
    expect(spy).not.toHaveBeenCalled()

    saver.schedule()
    expect(saver.pending).toBe(true)
    await saver.flush()
    expect(spy).toHaveBeenCalledTimes(1)
    expect(spy).toHaveBeenCalledWith(['doc'], 'readwrite', { durability: 'strict' })
    expect(saver.pending).toBe(false)

    await saver.flush()
    expect(spy).toHaveBeenCalledTimes(1)

    spy.mockRestore()
    expect(await db.get('doc', 'state')).toEqual(state)
    expect(await db.get('doc', 'meta')).toEqual({ schemaVersion: CURRENT_SCHEMA, savedAt: NOW.toISOString() })
  })
})
