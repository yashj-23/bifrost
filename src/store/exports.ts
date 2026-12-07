// Files the user takes out of the app by hand (TECH-DESIGN §4.6 manual export): Back up now, the save-failed
// banner, the newer-version screen and the recovery screen. Each only reads the db and hands the text to
// the share sheet (native) or a download (web).
import { buildBackup } from '../domain/backup'
import { dayKey } from '../domain/dates'
import type { AppState } from '../domain/types'
import type { Platform } from '../platform/types'
import { readPhotoDataUrls } from './autoBackup'
import type { Db } from './db'

const appVersion = () => import.meta.env.APP_VERSION

/** Back up now: the same file as the daily backup, named for today. Without a db, or when the photos
 *  can't be read (the save banner shows exactly when the db is failing), it goes without photos so the
 *  in-memory state always gets out. */
export async function shareBackup(p: Platform, db: Db | null, state: AppState, now: Date): Promise<void> {
  const photos = db ? await readPhotoDataUrls(db).catch(() => ({})) : {}
  const day = dayKey(now, state.settings.dayStartHour)
  await p.files.shareText(`bifrost-${day}.json`, buildBackup(state, photos, now, appVersion()))
}

/** A document from a newer app, wrapped as a backup file with its own schema version, untouched. */
export async function shareNewerBackup(p: Platform, db: Db, version: number, now: Date): Promise<void> {
  const state = await db.get('doc', 'state')
  const photos = await readPhotoDataUrls(db)
  const file = { app: 'bifrost', schemaVersion: version, exportedAt: now.toISOString(), appVersion: appVersion(), state, photos }
  await p.files.shareText(`bifrost-${dayKey(now, 0)}.json`, JSON.stringify(file))
}

/** The stored document exactly as it is, for a document that could not be read. */
export async function shareRawDoc(p: Platform, db: Db, now: Date): Promise<void> {
  const raw = await db.get('doc', 'state')
  await p.files.shareText(`bifrost-raw-${dayKey(now, 0)}.json`, JSON.stringify(raw ?? null))
}
