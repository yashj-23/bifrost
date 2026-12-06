// The single-flight saver (TECH-DESIGN §4.3). Only one write runs at a time, every write
// reads the newest state when it starts, and a failed write retries with 1 s, 2 s, 4 s backoff.
import type { AppState } from '../domain/types'
import { writeDoc, type Db } from './db'

export const DEBOUNCE_MS = 250
export const IDLE_TIMEOUT_MS = 700
const BACKOFF_MS = [1000, 2000, 4000]

export interface SaverOptions {
  db: Db
  getState: () => AppState
  /** Called with the failure count after every failed write (1, 2, 3...), and with 0 after the next good write. */
  onError: (failures: number) => void
  idle?: (fn: () => void) => void
  now?: () => number
}

export interface Saver {
  schedule(kind?: 'normal' | 'important'): void
  flush(): Promise<void>
  readonly pending: boolean
}

function defaultIdle(fn: () => void): void {
  if (typeof requestIdleCallback === 'function') requestIdleCallback(() => fn(), { timeout: IDLE_TIMEOUT_MS })
  else setTimeout(fn, IDLE_TIMEOUT_MS)
}

export function createSaver(opts: SaverOptions): Saver {
  const { db, getState, onError, idle = defaultIdle, now = Date.now } = opts
  let dirty = false
  let failures = 0
  let inFlight: Promise<void> | null = null
  let debounce: ReturnType<typeof setTimeout> | undefined
  let retry: ReturnType<typeof setTimeout> | undefined

  function run(): Promise<void> {
    if (inFlight) return inFlight
    if (!dirty) return Promise.resolve()
    inFlight = (async () => {
      try {
        while (dirty) {
          dirty = false
          try {
            await writeDoc(db, getState(), new Date(now()))
          } catch {
            dirty = true
            failures++
            onError(failures)
            const delay = BACKOFF_MS[Math.min(failures, BACKOFF_MS.length) - 1]
            retry = setTimeout(() => {
              retry = undefined
              void run()
            }, delay)
            return
          }
          if (failures > 0) {
            failures = 0
            onError(0)
          }
        }
      } finally {
        inFlight = null
      }
    })()
    return inFlight
  }

  /** A timer- or idle-driven write: waits for a pending retry instead of jumping its backoff. */
  function runUnlessBackingOff(): void {
    if (retry === undefined) void run()
  }

  return {
    schedule(kind = 'normal') {
      dirty = true
      if (kind === 'important') {
        idle(runUnlessBackingOff)
        return
      }
      clearTimeout(debounce)
      debounce = setTimeout(() => {
        debounce = undefined
        runUnlessBackingOff()
      }, DEBOUNCE_MS)
    },
    async flush() {
      clearTimeout(debounce)
      debounce = undefined
      clearTimeout(retry)
      retry = undefined
      if (inFlight) await inFlight
      await run()
    },
    get pending() {
      return dirty || inFlight !== null
    },
  }
}
