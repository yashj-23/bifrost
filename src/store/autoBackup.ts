import { buildBackup } from "../domain/backup";
import { dayKey } from "../domain/dates";
import type { AppState, DayKey } from "../domain/types";
import type { Platform } from "../platform/types";
import type { Db } from "./db";

// Daily automatic backup file (TECH-DESIGN §4.6): Documents/Bifrost/bifrost-YYYY-MM-DD.json,
// newest 7 kept. Pure with respect to state: on 'written' the store sets
// settings.lastBackupAt = now.toISOString(); nothing here changes the state.

export const BACKUP_DIR = "Bifrost";
export const BACKUP_KEEP = 7;
const BACKUP_NAME = /^bifrost-\d{4}-\d{2}-\d{2}\.json$/;

const fileName = (day: DayKey) => `bifrost-${day}.json`;

export async function runDailyBackup(
  p: Platform,
  state: AppState,
  photos: Record<string, string>,
  today: DayKey,
  now: Date,
  appVersion: string,
): Promise<"written" | "skipped" | "failed"> {
  if (!state.settings.autoBackup) return "skipped";
  // Skip only after a good write today (lastBackupAt is set only then). A file that merely exists may
  // be cut short by the app being killed mid-write, so it is written again.
  const last = state.settings.lastBackupAt;
  if (last && dayKey(new Date(last), state.settings.dayStartHour) === today) return "skipped";
  const own = fileName(today);
  try {
    await p.files.writeDocument(`${BACKUP_DIR}/${own}`, buildBackup(state, photos, now, appVersion));
  } catch {
    return "failed";
  }
  await prune(p, own);
  return "written";
}

/** Deletes dated backups beyond the newest 7; never today's file, never other names. Best effort. */
async function prune(p: Platform, keep: string): Promise<void> {
  try {
    const dated = (await p.files.listDocuments(BACKUP_DIR)).filter((n) => BACKUP_NAME.test(n)).sort().reverse();
    const extra = dated.length - BACKUP_KEEP;
    if (extra <= 0) return;
    const doomed = dated.filter((n) => n !== keep).slice(-extra);
    for (const name of doomed) await p.files.deleteDocument(`${BACKUP_DIR}/${name}`);
  } catch {
    // The backup is written; an old file left behind is harmless and goes on the next run.
  }
}

/** All photo blobs in the db as data URLs, for buildBackup. */
export async function readPhotoDataUrls(db: Db): Promise<Record<string, string>> {
  const tx = db.transaction("photos");
  const out: Record<string, string> = {};
  let cursor = await tx.store.openCursor();
  const blobs: [string, Blob][] = [];
  while (cursor) {
    blobs.push([String(cursor.key), cursor.value]);
    cursor = await cursor.continue();
  }
  await tx.done;
  for (const [id, blob] of blobs) out[id] = await toDataUrl(blob);
  return out;
}

async function toDataUrl(blob: Blob): Promise<string> {
  const bytes = new Uint8Array(await blob.arrayBuffer());
  let bin = "";
  for (let i = 0; i < bytes.length; i += 0x8000) bin += String.fromCharCode(...bytes.subarray(i, i + 0x8000));
  return `data:${blob.type || "application/octet-stream"};base64,${btoa(bin)}`;
}
