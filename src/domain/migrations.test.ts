import { readdirSync, readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { CURRENT_SCHEMA, NewerSchemaError, migrate } from './migrations'
import { AppStateSchema } from './schema'

const FIXTURES = resolve(__dirname, '../../tests/fixtures')
const readFixture = (name: string): unknown => JSON.parse(readFileSync(resolve(FIXTURES, name), 'utf8'))

describe('migrate', () => {
  it('v1 → v2: every folder gets parentId null (top level); nothing else changes', () => {
    const fixture = readFixture('state-v1.json') as { folders: object[] }
    const result = migrate(structuredClone(fixture)) as { doc: { schemaVersion: number; folders: { parentId: unknown }[] }; from: number }
    expect(result.from).toBe(1)
    expect(result.doc.schemaVersion).toBe(2)
    expect(result.doc.folders).toEqual(fixture.folders.map((f) => ({ ...f, parentId: null })))
    expect({ ...result.doc, schemaVersion: 1, folders: fixture.folders }).toEqual(fixture)
  })

  it('v2 passes through unchanged', () => {
    const fixture = readFixture('state-v2.json')
    const result = migrate(fixture)
    expect(result.from).toBe(2)
    expect(result.doc).toBe(fixture)
  })

  it('newer schema throws', () => {
    let caught: unknown
    try {
      migrate({ schemaVersion: 3 })
    } catch (e) {
      caught = e
    }
    expect(caught).toBeInstanceOf(NewerSchemaError)
    expect((caught as NewerSchemaError).version).toBe(3)
  })

  it('missing schemaVersion is treated as 1', () => {
    const result = migrate({ areas: [] })
    expect(result.from).toBe(1)
    expect(result.doc).toEqual({ areas: [], schemaVersion: 2 })
  })

  it('every fixture migrates and parses', () => {
    const files = readdirSync(FIXTURES).filter((f) => /^state-v\d+\.json$/.test(f))
    expect(files.length).toBeGreaterThanOrEqual(CURRENT_SCHEMA)
    for (const f of files) {
      expect(() => AppStateSchema.parse(migrate(readFixture(f)).doc), f).not.toThrow()
    }
  })

  it('runs steps in order', () => {
    const fake: Record<number, (doc: unknown) => unknown> = {
      1: (d) => ({ ...(d as object), schemaVersion: 2, order: [...((d as { order?: string[] }).order ?? []), 'a'] }),
      2: (d) => ({ ...(d as object), schemaVersion: 3, order: [...((d as { order?: string[] }).order ?? []), 'b'] }),
    }
    const result = migrate({ schemaVersion: 1 }, fake, 3)
    expect(result.from).toBe(1)
    expect(result.doc).toEqual({ schemaVersion: 3, order: ['a', 'b'] })
  })

  it('a gap in the chain throws instead of skipping a step', () => {
    expect(() => migrate({ schemaVersion: 1 }, { 2: (d) => d }, 3)).toThrow(/No migration from schema 1/)
  })

  it('is at schema 2', () => {
    expect(CURRENT_SCHEMA).toBe(2)
  })
})
