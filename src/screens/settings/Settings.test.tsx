import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { IDBFactory } from 'fake-indexeddb'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import type { AppState } from '../../domain/types'
import { createFakePlatform, setPlatformForTests, type Platform } from '../../platform'
import type { FakePlatform } from '../../platform/fake'
import { openDb, type Db } from '../../store/db'
import { listSnapshots } from '../../store/snapshots'
import { handleSaveError, setSaver, useApp } from '../../store/store'
import { Settings } from './Settings'

const NOW = new Date(2026, 11, 7, 10, 0)
const fixture = (name: string) => readFileSync(resolve(__dirname, '../../../tests/fixtures', name), 'utf8')
const file = (text: string, name = 'backup.json') => new File([text], name, { type: 'application/json' })

let p: FakePlatform

/** The current document: the seed with no areas and sound off, so a restore is easy to see. */
function current(): AppState {
  const seed = createSeed(NOW)
  return { ...seed, areas: [], settings: { ...seed.settings, sound: false } }
}

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
  p = createFakePlatform()
  setPlatformForTests(p)
  setSaver(null)
  useApp.setState((s) => ({
    data: current(),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], banner: null, ritualOpen: false },
  }))
})

function renderSettings(db: Db | null = null, platform: Platform = p) {
  return render(<Settings db={db} platform={platform} now={() => NOW} />)
}

test('only the backup controls: no sound, volume or vibration', async () => {
  const user = userEvent.setup()
  const schedule = vi.fn()
  setSaver({ schedule, flush: async () => {}, pending: false })
  renderSettings()

  expect(screen.queryByRole('checkbox', { name: 'Sound' })).toBeNull()
  expect(screen.queryByRole('checkbox', { name: 'Vibration' })).toBeNull()
  expect(screen.queryByRole('slider')).toBeNull()
  expect(screen.getAllByRole('checkbox')).toHaveLength(1)

  await user.click(screen.getByRole('checkbox', { name: 'Daily backup' }))
  expect(useApp.getState().data.settings.autoBackup).toBe(false)
  expect(schedule).toHaveBeenCalledTimes(1)
  expect(screen.getByRole('checkbox', { name: 'Daily backup' })).not.toBeChecked()
})

test('shows the last backup and the version', () => {
  useApp.setState((s) => ({
    data: { ...s.data, settings: { ...s.data.settings, lastBackupAt: new Date(2026, 11, 6, 9, 0).toISOString() } },
  }))
  renderSettings()
  expect(screen.getByText('Last backup: yesterday')).toBeInTheDocument()
  expect(screen.getByText(`Version ${import.meta.env.APP_VERSION}`)).toBeInTheDocument()
})

test('back up now shares the backup file', async () => {
  const user = userEvent.setup()
  renderSettings(await openDb())
  await user.click(screen.getByRole('button', { name: 'Back up now' }))
  await waitFor(() => expect(p.calls.some((c) => c.name === 'files.shareText')).toBe(true))
  const [name, text] = p.calls.find((c) => c.name === 'files.shareText')!.args as [string, string]
  expect(name).toBe('bifrost-2026-12-07.json')
  expect(JSON.parse(text)).toMatchObject({ app: 'bifrost', state: { areas: [] } })
})

test('restore shows preview and only replaces after confirm', async () => {
  const user = userEvent.setup()
  renderSettings(await openDb())
  const input = screen.getByLabelText('Restore from backup')
  expect(input).not.toHaveAttribute('accept')

  await user.upload(input, file(fixture('backup-valid.json')))
  expect(await screen.findByText('4 areas · 5 identities · 0 check-ins')).toBeInTheDocument()
  expect(screen.getByText('Replace everything?')).toBeInTheDocument()
  expect(useApp.getState().data.areas).toEqual([])

  await user.click(screen.getByRole('button', { name: 'Replace' }))
  await waitFor(() => expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain('Restored'))
  expect(useApp.getState().data.areas).toHaveLength(4)
  expect(useApp.getState().data.settings.sound).toBe(true)
})

test('restore cancel keeps everything', async () => {
  const user = userEvent.setup()
  const db = await openDb()
  renderSettings(db)
  await user.upload(screen.getByLabelText('Restore from backup'), file(fixture('backup-valid.json')))
  await user.click(await screen.findByRole('button', { name: 'Cancel' }))
  expect(screen.getByRole('button', { name: 'Back up now' })).toBeInTheDocument()
  expect(useApp.getState().data.areas).toEqual([])
  expect(await listSnapshots(db)).toEqual([])
})

test.each([
  ['not-json', () => file('{"app": "bifrost", '), "That file isn't a Bifrost backup."],
  ['newer', () => file(fixture('backup-newer.json')), 'This backup is from a newer version of the app.'],
  [
    'too-big',
    () => Object.defineProperty(file('{}'), 'size', { value: 31 * 1024 * 1024 }),
    'That file is too big to be a backup.',
  ],
])('restore error messages: %s', async (_kind, make, message) => {
  const user = userEvent.setup()
  renderSettings(await openDb())
  await user.upload(screen.getByLabelText('Restore from backup'), make())
  expect(await screen.findByRole('alert')).toHaveTextContent(message)
  expect(screen.queryByText('Replace everything?')).not.toBeInTheDocument()
  expect(useApp.getState().data.areas).toEqual([])
})

test('restore takes a pre-import snapshot first', async () => {
  const user = userEvent.setup()
  const db = await openDb()
  const before = useApp.getState().data
  const writes: string[] = []
  const tx = db.transaction.bind(db) as (...a: unknown[]) => unknown
  vi.spyOn(db, 'transaction').mockImplementation(((names: string | string[], mode?: string, ...rest: unknown[]) => {
    if (mode === 'readwrite') writes.push([names].flat().join('+'))
    return tx(names, mode, ...rest)
  }) as typeof db.transaction)
  renderSettings(db)

  await user.upload(screen.getByLabelText('Restore from backup'), file(fixture('backup-valid.json')))
  await user.click(await screen.findByRole('button', { name: 'Replace' }))
  await waitFor(() => expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain('Restored'))

  expect(writes[0]).toBe('snapshots')
  expect(writes.findIndex((w) => w.includes('doc'))).toBeGreaterThan(0)
  const [snap] = await listSnapshots(db)
  expect(snap?.reason).toBe('pre-import')
  expect((await db.get('snapshots', snap!.id))?.state).toEqual(before)
  expect(await db.get('doc', 'state')).toEqual(useApp.getState().data)
})

test('save banner shows on failure and hides after a good write', async () => {
  const user = userEvent.setup()
  render(<App db={null} />)
  expect(screen.queryByText("Your changes couldn't be saved.")).not.toBeInTheDocument()

  act(() => {
    handleSaveError(1)
    handleSaveError(2)
    handleSaveError(3)
  })
  expect(screen.getByText("Your changes couldn't be saved.")).toBeInTheDocument()
  await user.click(screen.getByRole('button', { name: 'Export backup' }))
  await waitFor(() => expect(p.calls.some((c) => c.name === 'files.shareText')).toBe(true))

  act(() => handleSaveError(0))
  expect(screen.queryByText("Your changes couldn't be saved.")).not.toBeInTheDocument()
})

test('holding + opens the settings sheet; a tap opens Dump it instead; there is no menu button', async () => {
  render(<App db={null} />)
  expect(screen.queryByRole('button', { name: 'Menu' })).toBeNull()
  const plus = screen.getByRole('button', { name: /Quick capture/ })

  fireEvent.pointerDown(plus)
  fireEvent.pointerUp(plus)
  fireEvent.click(plus)
  expect(screen.queryByRole('dialog', { name: 'Settings' })).toBeNull()
  expect(useApp.getState().ui.sheet).toEqual({ kind: 'dump' })
  act(() => useApp.getState().setUi({ sheet: null }))

  fireEvent.pointerDown(plus)
  await act(() => new Promise((r) => setTimeout(r, 700)))
  fireEvent.pointerUp(plus)
  fireEvent.click(plus)
  expect(screen.getByRole('dialog', { name: 'Settings' })).toBeInTheDocument()
  expect(screen.getByRole('checkbox', { name: 'Daily backup' })).toBeInTheDocument()
  // the click that ends a hold is not also a tap
  expect(useApp.getState().ui.sheet).toEqual({ kind: 'settings' })
})

test('settings and the restore preview have no axe violations', async () => {
  const user = userEvent.setup()
  const { container } = renderSettings(await openDb())
  expect(await axe(container)).toHaveNoViolations()
  await user.upload(screen.getByLabelText('Restore from backup'), file(fixture('backup-valid.json')))
  await screen.findByText('Replace everything?')
  expect(await axe(container)).toHaveNoViolations()
})
