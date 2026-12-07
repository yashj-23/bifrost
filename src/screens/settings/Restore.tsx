// Restore, step 2 (TECH-DESIGN §4.6 import, steps 6–7): the preview and the notes, then "Replace everything?".
// Nothing changes until Replace; then a pre-import snapshot is taken first (replaceAll).
import { useState } from 'react'
import type { ReadResult } from '../../domain/backup'
import type { DayKey } from '../../domain/types'
import type { Db } from '../../store/db'
import { replaceAll } from '../../store/importBackup'
import { useApp } from '../../store/store'

export type ReadOk = Extract<ReadResult, { ok: true }>

const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const count = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

/** "3 Dec" from a day key, as in the spec's preview example. */
function shortDay(day: DayKey): string {
  const [, m, d] = day.split('-').map(Number)
  return `${d} ${MONTHS[(m ?? 1) - 1]}`
}

export function previewLine({ areas, identities, checkins, since }: ReadOk['preview']): string {
  const parts = [
    count(areas, 'area', 'areas'),
    count(identities, 'identity', 'identities'),
    count(checkins, 'check-in', 'check-ins'),
  ]
  if (since !== null) parts.push(`from ${shortDay(since)}`)
  return parts.join(' · ')
}

export interface RestoreProps {
  result: ReadOk
  db: Db
  now: () => Date
  /** Called after a restore or a cancel. */
  onDone: () => void
}

export function Restore({ result, db, now, onDone }: RestoreProps) {
  const toast = useApp((s) => s.toast)
  const [busy, setBusy] = useState(false)

  async function replace() {
    setBusy(true)
    try {
      await replaceAll(db, result, now())
      toast('Restored')
    } catch {
      toast("Couldn't restore. Nothing was changed.")
    }
    onDone()
  }

  return (
    <div className="restore">
      <p className="pv">{previewLine(result.preview)}</p>
      {result.notes.length > 0 && (
        <>
          <h4>Fixed while reading</h4>
          <ul>
            {result.notes.map((n) => (
              <li key={n}>{n}</li>
            ))}
          </ul>
        </>
      )}
      <p className="ask">Replace everything?</p>
      <div className="row2">
        <button type="button" className="ghost" onClick={onDone} disabled={busy}>
          Cancel
        </button>
        <button type="button" className="solid" onClick={() => void replace()} disabled={busy}>
          Replace
        </button>
      </div>
    </div>
  )
}
