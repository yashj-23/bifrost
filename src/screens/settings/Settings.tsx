// Settings, Slice A part (TECH-DESIGN §8.6): sound, volume, vibration, the daily backup switch and its last
// date, Back up now, Restore from backup, and the version. Later slices add reminders, day start and the rest.
import { useState, type ChangeEvent } from 'react'
import { readBackup, type ReadResult } from '../../domain/backup'
import { dayKey, daysBetween } from '../../domain/dates'
import type { Settings as SettingsT } from '../../domain/types'
import type { Platform } from '../../platform/types'
import type { Db } from '../../store/db'
import { shareBackup } from '../../store/exports'
import { useApp } from '../../store/store'
import { Restore, type ReadOk } from './Restore'
import './Settings.css'

export interface SettingsProps {
  db: Db | null
  platform: Platform
  now: () => Date
}

/** Checked by the file's size before it is read into memory (spec §4.6 step 1). */
const MAX_FILE_BYTES = 30 * 1024 * 1024

const ERRORS: Record<Extract<ReadResult, { ok: false }>['error'], string> = {
  'too-big': 'That file is too big to be a backup.',
  'not-json': "That file isn't a Bifrost backup.",
  'not-bifrost': "That file isn't a Bifrost backup.",
  newer: 'This backup is from a newer version of the app.',
  invalid: "That backup is damaged and couldn't be read.",
}

/** "today", "yesterday", "3 days ago" or "never", by the app's day (dayStartHour). */
function lastBackup(iso: string | null, today: string, dayStartHour: number): string {
  if (iso === null) return 'never'
  const n = daysBetween(dayKey(new Date(iso), dayStartHour), today)
  if (n <= 0) return 'today'
  return n === 1 ? 'yesterday' : `${n} days ago`
}

export function Settings({ db, platform, now }: SettingsProps) {
  const settings = useApp((s) => s.data.settings)
  const today = useApp((s) => s.today)
  const act = useApp((s) => s.act)
  const toast = useApp((s) => s.toast)
  const [restore, setRestore] = useState<ReadOk | null>(null)
  const [error, setError] = useState<string | null>(null)

  const set = <K extends keyof SettingsT>(key: K, value: SettingsT[K]) =>
    act((s) => ({ ...s, settings: { ...s.settings, [key]: value } }))

  async function backUpNow() {
    try {
      await shareBackup(platform, db, useApp.getState().data, now())
    } catch {
      toast("Couldn't make the backup")
    }
  }

  async function pick(e: ChangeEvent<HTMLInputElement>) {
    const input = e.currentTarget
    const f = input.files?.[0]
    input.value = ''
    if (!f) return
    setError(null)
    let result: ReadResult
    if (f.size > MAX_FILE_BYTES) {
      result = { ok: false, error: 'too-big' }
    } else {
      try {
        result = await readBackup(await f.text())
      } catch {
        result = { ok: false, error: 'invalid' }
      }
    }
    if (result.ok) setRestore(result)
    else setError(ERRORS[result.error])
  }

  if (restore && db) return <Restore result={restore} db={db} now={now} onDone={() => setRestore(null)} />

  return (
    <div className="settings">
      <label className="snd">
        <input type="checkbox" checked={settings.sound} onChange={(e) => set('sound', e.currentTarget.checked)} /> Sound
      </label>
      <label className="vol">
        Volume
        <input
          type="range"
          min={0}
          max={1}
          step={0.05}
          value={settings.volume}
          onChange={(e) => set('volume', Number(e.currentTarget.value))}
        />
      </label>
      <label className="snd">
        <input type="checkbox" checked={settings.vibration} onChange={(e) => set('vibration', e.currentTarget.checked)} />{' '}
        Vibration
      </label>

      <h4>Backup</h4>
      <label className="snd">
        <input type="checkbox" checked={settings.autoBackup} onChange={(e) => set('autoBackup', e.currentTarget.checked)} />{' '}
        Daily backup
      </label>
      <p className="last">Last backup: {lastBackup(settings.lastBackupAt, today, settings.dayStartHour)}</p>
      <div className="acts">
        <button type="button" className="ghost" onClick={() => void backUpNow()}>
          Back up now
        </button>
        {db && (
          <label className="ghost pick">
            Restore from backup
            {/* No accept filter: some Android pickers grey out .json (spec §4.6). The content is checked. */}
            <input type="file" className="sr-only" onChange={(e) => void pick(e)} />
          </label>
        )}
      </div>
      {error && (
        <p className="err" role="alert">
          {error}
        </p>
      )}
      <p className="ver">Version {import.meta.env.APP_VERSION}</p>
    </div>
  )
}
