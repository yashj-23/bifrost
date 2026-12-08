// The migration chain for the saved document (TECH-DESIGN §4.5).
// MIGRATIONS[n] turns a vN document into vN+1. Each step is a pure function on the whole document.

export const CURRENT_SCHEMA = 2

type Doc = Record<string, unknown>
const isObj = (v: unknown): v is Doc => typeof v === 'object' && v !== null && !Array.isArray(v)

export const MIGRATIONS: Record<number, (doc: unknown) => unknown> = {
  /** v2 (0.7.0): folders can sit inside folders. Every existing folder is top level. */
  1: (doc) => {
    if (!isObj(doc)) return doc
    const folders = Array.isArray(doc.folders) ? doc.folders.map((f) => (isObj(f) && !('parentId' in f) ? { ...f, parentId: null } : f)) : doc.folders
    return { ...doc, ...(doc.folders === undefined ? {} : { folders }), schemaVersion: 2 }
  },
}

/** The document was written by a newer version of the app; it must never be loaded or overwritten. */
export class NewerSchemaError extends Error {
  readonly version: number

  constructor(version: number) {
    super(`Made by a newer version (schema ${version})`)
    this.name = 'NewerSchemaError'
    this.version = version
  }
}

/** A missing or unusable schemaVersion is treated as 1; repair deals with the rest. */
function versionOf(doc: unknown): number {
  if (typeof doc !== 'object' || doc === null) return 1
  const v = (doc as { schemaVersion?: unknown }).schemaVersion
  return typeof v === 'number' && Number.isInteger(v) && v >= 1 ? v : 1
}

export function migrate(
  doc: unknown,
  migrations: Record<number, (doc: unknown) => unknown> = MIGRATIONS,
  current: number = CURRENT_SCHEMA,
): { doc: unknown; from: number } {
  const from = versionOf(doc)
  if (from > current) throw new NewerSchemaError(from)
  let out = doc
  for (let v = from; v < current; v++) {
    const step = migrations[v]
    if (!step) throw new Error(`No migration from schema ${v} to ${v + 1}`)
    out = step(out)
  }
  return { doc: out, from }
}
