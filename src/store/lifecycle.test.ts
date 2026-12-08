import { IDBFactory } from 'fake-indexeddb'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createSeed } from '../domain/seed'
import { createFakePlatform } from '../platform/fake'
import { runDailyBackup } from './autoBackup'
import { boot, shutdown } from './boot'
import { openDb } from './db'
import { startLifecycle } from './lifecycle'
import type { Saver } from './saver'
import { dailySnapshotIfNeeded } from './snapshots'
import { useApp } from './store'

vi.mock('./snapshots', async (importOriginal) => {
  const real = await importOriginal<typeof import('./snapshots')>()
  return { ...real, dailySnapshotIfNeeded: vi.fn(real.dailySnapshotIfNeeded) }
})
vi.mock('./autoBackup', async (importOriginal) => {
  const real = await importOriginal<typeof import('./autoBackup')>()
  return { ...real, runDailyBackup: vi.fn(real.runDailyBackup) }
})

const INITIAL = useApp.getState()
const settle = () => new Promise((r) => setTimeout(r, 30))

function spySaver() {
  return { schedule: vi.fn(), flush: vi.fn(async () => {}), pending: false } satisfies Saver
}

let stops: (() => void)[] = []

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
  useApp.setState({ ...INITIAL, data: createSeed(new Date('2026-12-07T09:00:00')), today: '2026-12-07' }, true)
  vi.mocked(dailySnapshotIfNeeded).mockClear()
  vi.mocked(runDailyBackup).mockClear()
})

afterEach(() => {
  stops.forEach((s) => s())
  stops = []
  shutdown()
  vi.useRealTimers()
})

describe('startLifecycle', () => {
  it('pause flushes', () => {
    const fake = createFakePlatform()
    const saver = spySaver()
    stops.push(startLifecycle(fake, saver, () => new Date('2026-12-07T09:00:00')))

    fake.fire('pause')
    expect(saver.flush).toHaveBeenCalledTimes(1)
  })

  it('hidden page flushes', () => {
    const fake = createFakePlatform()
    const saver = spySaver()
    stops.push(startLifecycle(fake, saver, () => new Date('2026-12-07T09:00:00')))
    const visibility = vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('hidden')

    document.dispatchEvent(new Event('visibilitychange'))
    expect(saver.flush).toHaveBeenCalledTimes(1)
    visibility.mockRestore()
  })

  it('resume checks the day', () => {
    const fake = createFakePlatform()
    let now = new Date('2026-12-07T23:00:00')
    const onNewDay = vi.fn()
    stops.push(startLifecycle(fake, spySaver(), () => now, onNewDay))

    fake.fire('resume')
    expect(useApp.getState().today).toBe('2026-12-07')
    expect(onNewDay).not.toHaveBeenCalled()

    now = new Date('2026-12-08T05:00:00')
    fake.fire('resume')
    expect(useApp.getState().today).toBe('2026-12-08')
    expect(onNewDay).toHaveBeenCalledTimes(1)
    expect(onNewDay).toHaveBeenCalledWith('2026-12-08', now)
  })

  it('stops listening after the stop function runs', () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
    const fake = createFakePlatform()
    const saver = spySaver()
    let now = new Date('2026-12-07T09:00:00')
    const onNewDay = vi.fn()
    startLifecycle(fake, saver, () => now, onNewDay)()

    now = new Date('2026-12-09T09:00:00')
    fake.fire('pause')
    fake.fire('resume')
    vi.advanceTimersByTime(120_000)
    expect(saver.flush).not.toHaveBeenCalled()
    expect(onNewDay).not.toHaveBeenCalled()
    expect(useApp.getState().today).toBe('2026-12-07')
  })
})

describe('boot', () => {
  it('day change while open', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
    const fake = createFakePlatform()
    let now = new Date('2026-12-08T03:59:00')

    const result = await boot(fake, () => now)
    expect(result.kind).toBe('ok')
    expect(useApp.getState().today).toBe('2026-12-07')
    expect(dailySnapshotIfNeeded).toHaveBeenCalledTimes(1)
    expect(vi.mocked(dailySnapshotIfNeeded).mock.calls[0]?.[2]).toBe('2026-12-07')
    // The daily backup runs after boot resolves (§4.6: after Home has drawn).
    await vi.waitFor(() => expect(useApp.getState().data.settings.lastBackupAt).toBe(now.toISOString()))
    expect(runDailyBackup).toHaveBeenCalledTimes(1)
    expect(vi.mocked(runDailyBackup).mock.calls[0]?.[3]).toBe('2026-12-07')

    const days: string[] = []
    const unsub = useApp.subscribe((s, prev) => s.today !== prev.today && days.push(s.today))
    vi.mocked(dailySnapshotIfNeeded).mockClear()
    vi.mocked(runDailyBackup).mockClear()

    now = new Date('2026-12-08T04:01:00')
    vi.advanceTimersByTime(60_000)
    await vi.waitFor(() => expect(runDailyBackup).toHaveBeenCalledTimes(1))
    expect(days).toEqual(['2026-12-08'])
    expect(dailySnapshotIfNeeded).toHaveBeenCalledTimes(1)
    expect(vi.mocked(dailySnapshotIfNeeded).mock.calls[0]?.[2]).toBe('2026-12-08')
    expect(vi.mocked(runDailyBackup).mock.calls[0]?.[3]).toBe('2026-12-08')
    expect([...fake.files.keys()].sort()).toEqual(['Bifrost/bifrost-2026-12-07.json', 'Bifrost/bifrost-2026-12-08.json'])

    now = new Date('2026-12-08T04:02:00')
    vi.advanceTimersByTime(60_000)
    fake.fire('resume')
    await settle()
    expect(days).toEqual(['2026-12-08'])
    expect(dailySnapshotIfNeeded).toHaveBeenCalledTimes(1)
    expect(runDailyBackup).toHaveBeenCalledTimes(1)
    unsub()
  })

  it('plans the Playbook on boot and again on a new day', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
    const fake = createFakePlatform()
    let now = new Date('2026-12-08T09:00:00')
    await boot(fake, () => now)
    // Let the daily backup land, so it can't write into the next test's state.
    await vi.waitFor(() => expect(useApp.getState().data.settings.lastBackupAt).not.toBeNull())
    const days = () => useApp.getState().data.dailyPlan.map((p) => p.day)
    expect(days()[0]).toBe('2026-12-08')
    expect(days()).toHaveLength(7)

    now = new Date('2026-12-09T09:00:00')
    fake.fire('resume')
    expect(days()[0]).toBe('2026-12-09')
    expect(days()).toHaveLength(7)
    await vi.waitFor(() => expect(fake.files.has('Bifrost/bifrost-2026-12-09.json')).toBe(true))
  })

  it('resolves after the daily snapshot without waiting for the daily backup', async () => {
    const fake = createFakePlatform()
    let release: () => void = () => {}
    const gate = new Promise<void>((r) => (release = r))
    fake.files.writeDocument = () => gate

    const result = await Promise.race([
      boot(fake, () => new Date('2026-12-08T09:00:00')),
      new Promise((r) => setTimeout(r, 1000)).then(() => 'timed out' as const),
    ])
    expect(result).not.toBe('timed out')
    expect(dailySnapshotIfNeeded).toHaveBeenCalledTimes(1)
    expect(useApp.getState().data.settings.lastBackupAt).toBeNull()
    release()
    await vi.waitFor(() => expect(useApp.getState().data.settings.lastBackupAt).not.toBeNull())
  })

  it('a failed daily backup shows the toast', async () => {
    const fake = createFakePlatform()
    fake.files.writeDocument = async () => {
      throw new Error('no permission')
    }
    await boot(fake, () => new Date('2026-12-08T09:00:00'))
    await vi.waitFor(() =>
      expect(useApp.getState().ui.toasts.map((t) => t.text)).toEqual(["Daily backup couldn't be saved"]),
    )
    expect(useApp.getState().data.settings.lastBackupAt).toBeNull()
  })

  it('deletes photos that nothing uses before the daily backup reads them', async () => {
    const db = await openDb()
    await db.put('photos', new Blob(['old']), 'replaced')
    await boot(createFakePlatform(), () => new Date('2026-12-08T09:00:00'), db)
    expect(await db.getAllKeys('photos')).toEqual([])
  })
})
