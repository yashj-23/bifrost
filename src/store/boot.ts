// Boot (TECH-DESIGN §4): open db → load → put in store → daily snapshot → start lifecycle → resolve;
// the daily backup then runs in the background, after Home has drawn (§4.6).
import { dayKey } from '../domain/dates'
import type { AppState, DayKey } from '../domain/types'
import type { Platform } from '../platform/types'
import { readPhotoDataUrls, runDailyBackup } from './autoBackup'
import { openDb, writeDoc, type Db } from './db'
import { setPhotoDb } from './photos'
import { startLifecycle } from './lifecycle'
import { planDays } from '../domain/playbook'
import { load, type LoadResult } from './load'
import { createSaver } from './saver'
import { dailySnapshotIfNeeded, gcPhotos, listSnapshots } from './snapshots'
import { handleSaveError, setSaver, useApp } from './store'

export const BACKUP_FAILED_TOAST = "Daily backup couldn't be saved"

let stop: (() => void) | null = null

/** The once-a-day work: a daily snapshot, then the daily backup file. Each guards itself against repeats. */
export async function runDayTasks(p: Platform, db: Db, day: DayKey, at: Date): Promise<void> {
  await snapshotDay(db, day)
  await backupDay(p, db, day, at)
}

async function snapshotDay(db: Db, day: DayKey): Promise<void> {
  try {
    await dailySnapshotIfNeeded(db, useApp.getState().data, day)
  } catch {
    // A missed snapshot is retried on the next open; the document itself is safe.
  }
  // Replaced photos stay until no state or snapshot uses them: collect them before the daily backup reads every blob.
  await gcPhotos(db, useApp.getState().data).catch(() => {})
}

/** The daily backup file; never throws ('failed' toasts). */
async function backupDay(p: Platform, db: Db, day: DayKey, at: Date): Promise<void> {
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

export async function boot(p: Platform, now: () => Date, db?: Db): Promise<LoadResult> {
  shutdown()
  db ??= await openDb()
  setPhotoDb(db)
  const at = now()
  const result = await load(db, at)
  // A newer or unreadable document is never saved over: no saver, no lifecycle.
  if (result.kind !== 'ok') return result
  await start(p, db, result.state, now, at)
  return result
}

/**
 * main.tsx's start: opens the db and boots. A throw counts as 'unreadable' so placeholder data is never shown
 * as the user's, and as not pinned: the stored document may be fine (a transient error) or its raw copy was
 * never saved, so Recovery must not overwrite it. The saved copies are still listed when they can be read.
 */
export async function bootOrRecover(
  p: Platform,
  now: () => Date,
  open: () => Promise<Db> = openDb,
): Promise<{ load: LoadResult; db: Db | null }> {
  let db: Db | null = null
  try {
    db = await open()
    return { load: await boot(p, now, db), db }
  } catch {
    const snapshots = db ? await listSnapshots(db).catch(() => []) : []
    return { load: { kind: 'unreadable', snapshots, pinned: false }, db }
  }
}

/**
 * Recovery adopts a document (a snapshot or a fresh seed): it is saved, then the app runs as after a good load.
 * The broken document is already pinned as a raw-failure snapshot, so nothing is lost.
 */
export async function adopt(p: Platform, db: Db, state: AppState, now: () => Date): Promise<void> {
  shutdown()
  const at = now()
  await writeDoc(db, state, at)
  await start(p, db, state, now, at)
}

/** Puts a loaded document in the store and starts saving, the day tasks and the lifecycle. */
async function start(p: Platform, db: Db, state: AppState, now: () => Date, at: Date): Promise<void> {
  const today = dayKey(at, state.settings.dayStartHour)
  useApp.setState({ data: state, today })
  const saver = createSaver({ db, getState: () => useApp.getState().data, onError: handleSaveError })
  setSaver(saver)

  // The snapshot is cheap and must exist before any edit; the backup (photo blobs, ~1 MB JSON, a native
  // write that can stall) must not hold up first paint or the repair notice, so it is not awaited.
  await snapshotDay(db, today)
  // Plan the Playbook's next 7 days now and on each new day (planDays keeps days already planned).
  useApp.getState().act((s, t) => planDays(s, t))
  const stopLifecycle = startLifecycle(p, saver, now, (day, when) => {
    useApp.getState().act((s, t) => planDays(s, t))
    void runDayTasks(p, db, day, when)
  })
  stop = () => {
    stopLifecycle()
    setSaver(null)
  }
  void backupDay(p, db, today, at)
}

/** Stops the lifecycle and detaches the saver (tests, hot reload). */
export function shutdown(): void {
  stop?.()
  stop = null
}
