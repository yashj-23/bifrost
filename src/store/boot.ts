// Boot (TECH-DESIGN §4): open db → load → put in store → daily snapshot + daily backup → start lifecycle.
import { dayKey } from '../domain/dates'
import type { DayKey } from '../domain/types'
import type { Platform } from '../platform/types'
import { readPhotoDataUrls, runDailyBackup } from './autoBackup'
import { openDb, type Db } from './db'
import { startLifecycle } from './lifecycle'
import { load, type LoadResult } from './load'
import { createSaver } from './saver'
import { dailySnapshotIfNeeded } from './snapshots'
import { handleSaveError, setSaver, useApp } from './store'

export const BACKUP_FAILED_TOAST = "Daily backup couldn't be saved"

let stop: (() => void) | null = null

/** The once-a-day work: a daily snapshot, then the daily backup file. Each guards itself against repeats. */
export async function runDayTasks(p: Platform, db: Db, day: DayKey, at: Date): Promise<void> {
  try {
    await dailySnapshotIfNeeded(db, useApp.getState().data, day)
  } catch {
    // A missed snapshot is retried on the next open; the document itself is safe.
  }
  const { data } = useApp.getState()
  let result: 'written' | 'skipped' | 'failed'
  try {
    const photos = data.settings.autoBackup ? await readPhotoDataUrls(db) : {}
    result = await runDailyBackup(p, data, photos, day, at, import.meta.env.APP_VERSION)
  } catch {
    result = 'failed'
  }
  if (result === 'written') {
    useApp.getState().act((s) => ({ ...s, settings: { ...s.settings, lastBackupAt: at.toISOString() } }))
  } else if (result === 'failed') {
    useApp.getState().toast(BACKUP_FAILED_TOAST)
  }
}

export async function boot(p: Platform, now: () => Date): Promise<LoadResult> {
  shutdown()
  const db = await openDb()
  const at = now()
  const result = await load(db, at)
  // A newer or unreadable document is never saved over: no saver, no lifecycle.
  if (result.kind !== 'ok') return result

  const today = dayKey(at, result.state.settings.dayStartHour)
  useApp.setState({ data: result.state, today })
  const saver = createSaver({ db, getState: () => useApp.getState().data, onError: handleSaveError })
  setSaver(saver)

  await runDayTasks(p, db, today, at)
  const stopLifecycle = startLifecycle(p, saver, now, (day, when) => void runDayTasks(p, db, day, when))
  stop = () => {
    stopLifecycle()
    setSaver(null)
  }
  return result
}

/** Stops the lifecycle and detaches the saver (tests, hot reload). */
export function shutdown(): void {
  stop?.()
  stop = null
}
