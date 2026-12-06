import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createSeed } from '../domain/seed'
import type { Db } from './db'
import { createSaver, type Saver } from './saver'
import { handleSaveError, setSaver, useApp } from './store'

const NOW = new Date('2026-12-07T09:00:00')
const INITIAL = useApp.getState()

/** A db stand-in: every write succeeds (or fails, with failing = true) and is recorded. */
function fakeDb(failing = false) {
  const writes: unknown[] = []
  const db = {
    transaction() {
      if (failing) throw new Error('disk full')
      let state: unknown
      return {
        objectStore: () => ({
          put: (value: unknown, key: string) => {
            if (key === 'state') state = value
            return Promise.resolve(key)
          },
        }),
        get done() {
          return Promise.resolve().then(() => void writes.push(state))
        },
      }
    },
  }
  return { db: db as unknown as Db, writes }
}

function spySaver() {
  return { schedule: vi.fn<Saver['schedule']>(), flush: vi.fn(async () => {}), pending: false } satisfies Saver
}

beforeEach(() => {
  useApp.setState({ ...INITIAL, data: createSeed(NOW), today: '2026-12-07' }, true)
})

afterEach(() => {
  setSaver(null)
  vi.useRealTimers()
})

describe('useApp', () => {
  it('act updates data and schedules a save', () => {
    const saver = spySaver()
    setSaver(saver)
    const seen: string[] = []

    useApp.getState().act((s, today) => {
      seen.push(today)
      return { ...s, dump: [{ id: 'd1', text: 'buy milk', type: 'Note', createdAt: NOW.toISOString() }] }
    })

    expect(seen).toEqual(['2026-12-07'])
    expect(useApp.getState().data.dump).toEqual([expect.objectContaining({ id: 'd1', text: 'buy milk' })])
    expect(saver.schedule).toHaveBeenCalledTimes(1)
    expect(saver.schedule).toHaveBeenCalledWith('normal')
  })

  it('act with important uses the idle path', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const f = fakeDb()
    const idleQueue: (() => void)[] = []
    setSaver(createSaver({ db: f.db, getState: () => useApp.getState().data, onError: handleSaveError, idle: (fn) => idleQueue.push(fn) }))

    useApp.getState().act((s) => ({ ...s, dump: [] }), 'important')

    expect(idleQueue).toHaveLength(1)
    await vi.advanceTimersByTimeAsync(5000) // no 250 ms debounce write
    expect(f.writes).toHaveLength(0)
    idleQueue[0]?.()
    await vi.advanceTimersByTimeAsync(0)
    expect(f.writes).toEqual([useApp.getState().data])
  })

  it('save failure shows the banner after 3', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const f = fakeDb(true)
    setSaver(createSaver({ db: f.db, getState: () => useApp.getState().data, onError: handleSaveError }))
    const texts = () => useApp.getState().ui.toasts.map((t) => t.text)

    useApp.getState().act((s) => ({ ...s, dump: [] }))
    await vi.advanceTimersByTimeAsync(250) // failure 1
    expect(texts()).toEqual(["Couldn't save. Trying again…"])
    expect(useApp.getState().ui.banner).toBeNull()
    await vi.advanceTimersByTimeAsync(1000) // failure 2
    expect(useApp.getState().ui.banner).toBeNull()
    await vi.advanceTimersByTimeAsync(2000) // failure 3
    expect(useApp.getState().ui.banner).toBe('save-failed')
    expect(texts()).toHaveLength(3)

    handleSaveError(0) // the next good write
    expect(useApp.getState().ui.banner).toBeNull()
  })

  it('toast, setUi and setToday', () => {
    const { toast, setUi, setToday } = useApp.getState()
    toast('Saved')
    toast('Saved')
    const toasts = useApp.getState().ui.toasts
    expect(toasts.map((t) => t.text)).toEqual(['Saved', 'Saved'])
    expect(toasts[0]?.id).not.toBe(toasts[1]?.id)

    setUi({ moving: true, ritualOpen: true })
    expect(useApp.getState().ui).toMatchObject({ moving: true, ritualOpen: true, stack: [], sheet: null, banner: null })

    setToday('2026-12-08')
    expect(useApp.getState().today).toBe('2026-12-08')
  })
})
