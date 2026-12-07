import { IDBFactory } from 'fake-indexeddb'
import { beforeEach, expect, it } from 'vitest'
import { createSeed } from '../domain/seed'
import { createFakePlatform } from '../platform/fake'
import { openDb } from './db'
import { shareBackup } from './exports'

const NOW = new Date('2026-12-07T09:00:00')

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory()
})

it('shareBackup still exports the state when the photos cannot be read', async () => {
  const p = createFakePlatform()
  const db = await openDb()
  const failing = new Proxy(db, {
    get(target, key, receiver) {
      if (key === 'transaction') {
        return (...args: unknown[]) => {
          if (args[0] === 'photos') throw new Error('backing store')
          return (target.transaction as (...a: unknown[]) => unknown)(...args)
        }
      }
      return Reflect.get(target, key, receiver)
    },
  })
  const state = createSeed(NOW)

  await shareBackup(p, failing, state, NOW)

  const call = p.calls.find((c) => c.name === 'files.shareText')
  expect(call).toBeDefined()
  const [name, text] = call!.args as [string, string]
  expect(name).toBe('bifrost-2026-12-07.json')
  const file = JSON.parse(text)
  expect(file.state).toEqual(state)
  expect(file.photos).toEqual({})
})
