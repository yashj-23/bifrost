// The recovery screen (TECH-DESIGN §4.2): the document can't be read or repaired. Every snapshot is listed
// with its date; adopting one, or starting fresh, needs a second tap. Export raw data is always offered.
// Nothing is wiped automatically: the broken document is already pinned as a raw-failure snapshot.
import { useState } from 'react'
import { createSeed } from '../../domain/seed'
import type { AppState } from '../../domain/types'
import type { Platform } from '../../platform/types'
import type { Db, SnapshotReason } from '../../store/db'
import { shareRawDoc } from '../../store/exports'
import { restoreSnapshot, type SnapshotMeta } from '../../store/snapshots'
import './Recovery.css'

export interface RecoveryProps {
  snapshots: SnapshotMeta[]
  /**
   * false when boot failed before the stored document was pinned: Use this copy and Start fresh would overwrite
   * the only copy, so they stay off (Export raw data still works). Default true.
   */
  pinned?: boolean
  /** null when the database itself could not be opened. */
  db: Db | null
  platform: Platform
  now: () => Date
  /** Adopts the document; a rejection shows an error and keeps this screen. */
  onUse: (state: AppState) => void | Promise<void>
}

const REASONS: Record<SnapshotReason, string> = {
  daily: 'Daily copy',
  'pre-migration': 'Before an update',
  'pre-import': 'Before a restore',
  'raw-failure': "The copy that couldn't be read",
}

const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const two = (n: number) => String(n).padStart(2, '0')

/** "7 Dec 2026, 08:05" in local time. */
export function when(iso: string): string {
  const d = new Date(iso)
  return `${d.getDate()} ${MONTHS[d.getMonth()]} ${d.getFullYear()}, ${two(d.getHours())}:${two(d.getMinutes())}`
}

export function Recovery({ snapshots, pinned = true, db, platform, now, onUse }: RecoveryProps) {
  const canAdopt = db !== null && pinned
  const [asking, setAsking] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function adopt(get: () => Promise<AppState> | AppState, failed: string) {
    setBusy(true)
    setError(null)
    try {
      await onUse(await get())
    } catch {
      setError(failed)
      setAsking(null)
    }
    setBusy(false)
  }

  const use = (id: string) => (db && canAdopt ? adopt(() => restoreSnapshot(db, id), "This copy couldn't be read either. Try another one.") : undefined)
  const fresh = () => canAdopt && adopt(() => createSeed(now()), "The app couldn't start fresh. Try again.")

  async function exportRaw() {
    if (!db) return
    setError(null)
    try {
      await shareRawDoc(platform, db, now())
    } catch {
      setError("The raw data couldn't be exported.")
    }
  }

  return (
    <main className="view recovery">
      <div className="top">
        <div className="t">
          <small>Bifrost</small>
          <h1>Your data couldn&apos;t be read.</h1>
        </div>
      </div>
      <p className="intro">Nothing has been deleted. Pick a copy to go back to, export the raw data, or start fresh.</p>
      {snapshots.length > 0 ? (
        <ul className="snaps">
          {snapshots.map((s) => (
            <li key={s.id} className="glass">
              <span className="what">{REASONS[s.reason]}</span>
              <time dateTime={s.at}>{when(s.at)}</time>
              {asking === s.id ? (
                <span className="ask">
                  <span>Replace with this copy?</span>
                  <span className="row">
                    <button type="button" className="ghost" onClick={() => setAsking(null)} disabled={busy}>
                      Cancel
                    </button>
                    <button type="button" className="solid" onClick={() => void use(s.id)} disabled={busy}>
                      Yes, use it
                    </button>
                  </span>
                </span>
              ) : (
                <button type="button" className="ghost" onClick={() => setAsking(s.id)} disabled={!canAdopt}>
                  Use this copy
                </button>
              )}
            </li>
          ))}
        </ul>
      ) : (
        <p className="intro">There are no saved copies.</p>
      )}
      {!canAdopt && <p className="intro">Close and reopen the app to try again.</p>}
      {error && (
        <p className="err" role="alert">
          {error}
        </p>
      )}
      <div className="acts">
        {db && (
          <button type="button" className="ghost" onClick={() => void exportRaw()}>
            Export raw data
          </button>
        )}
        {asking === 'fresh' ? (
          <span className="ask">
            <span>Start with the example data? The unreadable copy stays saved.</span>
            <span className="row">
              <button type="button" className="ghost" onClick={() => setAsking(null)} disabled={busy}>
                Cancel
              </button>
              <button type="button" className="solid" onClick={() => void fresh()} disabled={busy}>
                Yes, start fresh
              </button>
            </span>
          </span>
        ) : (
          <button type="button" className="ghost" onClick={() => setAsking('fresh')} disabled={!canAdopt}>
            Start fresh
          </button>
        )}
      </div>
    </main>
  )
}
