import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { IDBFactory } from 'fake-indexeddb'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { createFakePlatform, setPlatformForTests } from '../../platform'
import type { FakePlatform } from '../../platform/fake'
import { bootOrRecover, shutdown } from '../../store/boot'
import { openDb, type Db } from '../../store/db'
import { listSnapshots, takeSnapshot } from '../../store/snapshots'
import { setSaver, useApp } from '../../store/store'
import { Newer } from './Newer'
import { Recovery } from './Recovery'

const NOW = new Date(2026, 11, 7, 10, 0)
let p: FakePlatform

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
  p = createFakePlatform()
  setPlatformForTests(p)
  setSaver(null)
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], banner: null, ritualOpen: false },
  }))
})

afterEach(() => {
  shutdown()
  vi.useRealTimers()
})

/** A db holding an unreadable document (pinned), a daily copy and a pre-import copy, at known times. */
async function brokenDb(): Promise<Db> {
  const db = await openDb()
  const raw = { schemaVersion: 1, areas: 'broken' }
  await db.put('doc', raw, 'state')
  vi.useFakeTimers({ toFake: ['Date'] })
  vi.setSystemTime(new Date(2026, 11, 5, 9, 30))
  const daily = createSeed(NOW)
  await takeSnapshot(db, 'daily', { ...daily, areas: daily.areas.slice(0, 2) }, [])
  vi.setSystemTime(new Date(2026, 11, 6, 21, 15))
  await takeSnapshot(db, 'pre-import', createSeed(NOW), [])
  vi.setSystemTime(new Date(2026, 11, 7, 8, 5))
  await takeSnapshot(db, 'raw-failure', raw, [])
  vi.useRealTimers()
  return db
}

/** Counts every write the db is asked for. */
function countWrites(db: Db): () => number {
  let n = 0
  const tx = db.transaction.bind(db) as (...a: unknown[]) => unknown
  vi.spyOn(db, 'transaction').mockImplementation(((names: string | string[], mode?: string, ...rest: unknown[]) => {
    if (mode === 'readwrite' || mode === 'versionchange') n++
    return tx(names, mode, ...rest)
  }) as typeof db.transaction)
  for (const m of ['put', 'add', 'delete', 'clear'] as const) {
    const real = db[m].bind(db) as (...a: unknown[]) => unknown
    vi.spyOn(db, m).mockImplementation(((...a: unknown[]) => {
      n++
      return real(...a)
    }) as never)
  }
  return () => n
}

test('recovery lists snapshots with dates and needs a tap', async () => {
  const user = userEvent.setup()
  const db = await brokenDb()
  const onUse = vi.fn()
  render(<Recovery snapshots={await listSnapshots(db)} db={db} platform={p} now={() => NOW} onUse={onUse} />)

  expect(screen.getByRole('heading', { name: "Your data couldn't be read." })).toBeInTheDocument()
  const rows = screen.getAllByRole('listitem')
  expect(rows.map((r) => r.querySelector('.what')?.textContent)).toEqual([
    "The copy that couldn't be read",
    'Before a restore',
    'Daily copy',
  ])
  expect(rows.map((r) => r.querySelector('time')?.textContent)).toEqual([
    '7 Dec 2026, 08:05',
    '6 Dec 2026, 21:15',
    '5 Dec 2026, 09:30',
  ])

  const daily = rows[2]!
  await user.click(within(daily).getByRole('button', { name: 'Use this copy' }))
  expect(onUse).not.toHaveBeenCalled()
  expect(within(daily).getByText('Replace with this copy?')).toBeInTheDocument()

  await user.click(within(daily).getByRole('button', { name: 'Yes, use it' }))
  await waitFor(() => expect(onUse).toHaveBeenCalledTimes(1))
  expect(onUse.mock.calls[0]![0].areas).toHaveLength(2)
})

test('recovery cancel does nothing', async () => {
  const user = userEvent.setup()
  const db = await brokenDb()
  const onUse = vi.fn()
  render(<Recovery snapshots={await listSnapshots(db)} db={db} platform={p} now={() => NOW} onUse={onUse} />)
  const row = screen.getAllByRole('listitem')[1]!
  await user.click(within(row).getByRole('button', { name: 'Use this copy' }))
  await user.click(within(row).getByRole('button', { name: 'Cancel' }))
  expect(within(row).getByRole('button', { name: 'Use this copy' })).toBeInTheDocument()
  expect(onUse).not.toHaveBeenCalled()
})

test('recovery exports the raw data and starts fresh only after a confirm', async () => {
  const user = userEvent.setup()
  const db = await brokenDb()
  const onUse = vi.fn()
  render(<Recovery snapshots={await listSnapshots(db)} db={db} platform={p} now={() => NOW} onUse={onUse} />)

  await user.click(screen.getByRole('button', { name: 'Export raw data' }))
  await waitFor(() => expect(p.calls.some((c) => c.name === 'files.shareText')).toBe(true))
  const [name, text] = p.calls.find((c) => c.name === 'files.shareText')!.args as [string, string]
  expect(name).toBe('bifrost-raw-2026-12-07.json')
  expect(JSON.parse(text)).toEqual({ schemaVersion: 1, areas: 'broken' })

  await user.click(screen.getByRole('button', { name: 'Start fresh' }))
  expect(onUse).not.toHaveBeenCalled()
  await user.click(screen.getByRole('button', { name: 'Yes, start fresh' }))
  expect(onUse).toHaveBeenCalledTimes(1)
  expect(onUse.mock.calls[0]![0].areas).toHaveLength(4)
})

test('using a copy from the app opens Home and saves it', async () => {
  const user = userEvent.setup()
  const db = await brokenDb()
  render(<App db={db} load={{ kind: 'unreadable', snapshots: await listSnapshots(db) }} now={() => NOW} />)
  const daily = screen.getAllByRole('listitem')[2]!
  await user.click(within(daily).getByRole('button', { name: 'Use this copy' }))
  await user.click(within(daily).getByRole('button', { name: 'Yes, use it' }))

  expect(await screen.findByRole('heading', { name: 'Bifrost' })).toBeInTheDocument()
  expect(useApp.getState().data.areas).toHaveLength(2)
  await waitFor(async () => expect((await db.get('doc', 'state')) as { areas: unknown[] }).toMatchObject({ areas: { length: 2 } }))
})

test('a boot that fails after the db opened never offers to overwrite the unpinned document', async () => {
  const user = userEvent.setup()
  const db = await openDb()
  const stored = createSeed(NOW)
  await db.put('doc', stored, 'state')
  await takeSnapshot(db, 'daily', createSeed(NOW), [])
  // A transient read error: the stored document is fine but was never read, so it was never pinned.
  const realGet = db.get.bind(db)
  const get = vi.spyOn(db, 'get').mockImplementationOnce(() => Promise.reject(new Error('io')))
  const { load, db: opened } = await bootOrRecover(p, () => NOW, async () => db)
  get.mockImplementation(realGet as never)
  expect(opened).toBe(db)
  expect(load).toMatchObject({ kind: 'unreadable', pinned: false })
  expect(load.kind === 'unreadable' && load.snapshots).toHaveLength(1)

  render(<App db={opened} load={load} now={() => NOW} />)
  expect(screen.getByRole('button', { name: 'Start fresh' })).toBeDisabled()
  expect(screen.getByRole('button', { name: 'Use this copy' })).toBeDisabled()
  expect(screen.getByRole('button', { name: 'Export raw data' })).toBeEnabled()
  await user.click(screen.getByRole('button', { name: 'Start fresh' }))
  expect(screen.queryByRole('button', { name: 'Yes, start fresh' })).not.toBeInTheDocument()
  expect(await db.get('doc', 'state')).toEqual(stored)
})

test('a db that cannot be opened boots to recovery with no db', async () => {
  const { load, db } = await bootOrRecover(p, () => NOW, () => Promise.reject(new Error('no idb')))
  expect(db).toBeNull()
  expect(load).toMatchObject({ kind: 'unreadable', snapshots: [], pinned: false })
})

test('newer screen never writes', async () => {
  const user = userEvent.setup()
  const db = await openDb()
  const raw = { ...createSeed(NOW), schemaVersion: 2, future: true }
  await db.put('doc', raw, 'state')
  const writes = countWrites(db)

  render(<App db={db} load={{ kind: 'newer', version: 2 }} now={() => NOW} />)
  expect(screen.getByText('This data is from a newer version. Install the latest app.')).toBeInTheDocument()
  await user.click(screen.getByRole('button', { name: 'Export backup' }))
  await waitFor(() => expect(p.calls.some((c) => c.name === 'files.shareText')).toBe(true))

  const [, text] = p.calls.find((c) => c.name === 'files.shareText')!.args as [string, string]
  expect(JSON.parse(text)).toMatchObject({ app: 'bifrost', schemaVersion: 2, state: { future: true } })
  expect(writes()).toBe(0)
  expect(await db.get('doc', 'state')).toEqual(raw)
})

test('the repair notice is a toast that opens the list of fixes', async () => {
  const user = userEvent.setup()
  const fixes = ['Removed 1 broken step', 'Shortened 2 long lines']
  render(<App db={null} load={{ kind: 'ok', state: useApp.getState().data, fixes }} now={() => NOW} />)
  expect(screen.getByRole('status')).toHaveTextContent('We fixed 2 small problems in your data')
  await user.click(screen.getByRole('button', { name: 'Show' }))
  const dialog = screen.getByRole('dialog', { name: 'We fixed 2 small problems in your data' })
  expect(within(dialog).getAllByRole('listitem').map((li) => li.textContent)).toEqual(fixes)
})

test('recovery and newer screens have no axe violations', async () => {
  const db = await brokenDb()
  const { container, unmount } = render(
    <Recovery snapshots={await listSnapshots(db)} db={db} platform={p} now={() => NOW} onUse={() => {}} />,
  )
  expect(await axe(container)).toHaveNoViolations()
  unmount()
  const newer = render(<Newer version={2} db={db} platform={p} now={() => NOW} />)
  expect(await axe(newer.container)).toHaveNoViolations()
})
