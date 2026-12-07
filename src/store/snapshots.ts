// Recovery copies (TECH-DESIGN §4.1). Retention: daily newest 7; pre-migration + pre-import newest 5
// together; raw-failure is pinned and never evicted. Photos live until no state and no snapshot uses them.
import { migrate } from "../domain/migrations";
import { repairDoc } from "../domain/repair";
import { AppStateSchema } from "../domain/schema";
import { newId } from "../domain/ids";
import type { AppState, DayKey } from "../domain/types";
import type { Db, SnapshotReason, SnapshotRecord } from "./db";

export type SnapshotMeta = Pick<
  SnapshotRecord,
  "id" | "at" | "reason" | "pinned" | "day"
>;

const DAILY_KEEP = 7;
const BEFORE_CHANGE_KEEP = 5;

// Strictly increasing times within a session, so the shown times never tie. Ranking uses `seq` instead,
// because the phone clock can move back and make a new snapshot look older than stored ones.
let lastAt = 0;
const nextAt = () => (lastAt = Math.max(Date.now(), lastAt + 1));

const toMeta = ({
  id,
  at,
  reason,
  pinned,
  day,
}: SnapshotRecord): SnapshotMeta =>
  day === undefined
    ? { id, at, reason, pinned }
    : { id, at, reason, pinned, day };

const newestFirst = (a: SnapshotRecord, b: SnapshotRecord) =>
  (b.seq ?? 0) - (a.seq ?? 0) || b.at.localeCompare(a.at);

export const photoIdsOf = (state: AppState): string[] =>
  state.identities.flatMap((i) => (i.photoId === null ? [] : [i.photoId]));

/** Writes and evicts in one transaction. With `onlyIf`, writes nothing and returns false when it fails. */
async function writeSnapshot(
  db: Db,
  record: Omit<SnapshotRecord, "id" | "at" | "pinned" | "seq">,
  onlyIf?: (existing: SnapshotRecord[]) => boolean,
  id: string = newId(),
): Promise<boolean> {
  // Readwrite transactions on 'snapshots' run one at a time, so the check below sees earlier writes.
  const tx = db.transaction("snapshots", "readwrite", { durability: "strict" });
  const existing = await tx.store.getAll();
  if (onlyIf && !onlyIf(existing)) {
    await tx.done;
    return false;
  }
  const seq = Math.max(0, ...existing.map((s) => s.seq ?? 0)) + 1;
  const fresh: SnapshotRecord = {
    ...record,
    id,
    at: new Date(nextAt()).toISOString(),
    pinned: record.reason === "raw-failure",
    seq,
  };
  const all = [...existing, fresh];
  const evict = [
    ...all
      .filter((s) => s.reason === "daily")
      .sort(newestFirst)
      .slice(DAILY_KEEP),
    ...all
      .filter((s) => s.reason === "pre-migration" || s.reason === "pre-import")
      .sort(newestFirst)
      .slice(BEFORE_CHANGE_KEEP),
  ].filter((s) => !s.pinned && s.id !== fresh.id);
  await Promise.all([
    tx.store.put(fresh),
    ...evict.map((s) => tx.store.delete(s.id)),
    tx.done,
  ]);
  return true;
}

export async function takeSnapshot(
  db: Db,
  reason: SnapshotReason,
  state: unknown,
  photoIds: string[],
): Promise<void> {
  await writeSnapshot(db, { reason, state, photoIds });
}

export async function listSnapshots(db: Db): Promise<SnapshotMeta[]> {
  return (await db.getAll("snapshots")).sort(newestFirst).map(toMeta);
}

/** Reads a snapshot's state as an AppState (migrated and repaired if needed). Writes nothing. */
export async function restoreSnapshot(db: Db, id: string): Promise<AppState> {
  const record = await db.get("snapshots", id);
  if (!record) throw new Error(`No snapshot ${id}`);
  const { doc } = migrate(record.state);
  const parsed = AppStateSchema.safeParse(doc);
  if (parsed.success) return parsed.data;
  const repaired = repairDoc(doc);
  if (!repaired) throw new Error("This snapshot could not be read");
  return repaired.state;
}

/** The first call for a day takes a daily snapshot and returns true; later calls that day return false. */
export async function dailySnapshotIfNeeded(
  db: Db,
  state: AppState,
  today: DayKey,
): Promise<boolean> {
  // Fast path for every launch after the first of the day: one key lookup, no full copies read.
  const id = `daily-${today}`;
  if ((await db.getKey("snapshots", id)) !== undefined) return false;
  return writeSnapshot(
    db,
    { reason: "daily", day: today, state, photoIds: photoIdsOf(state) },
    // Race guard (two calls at once), and older daily copies stored under random ids.
    (existing) =>
      !existing.some((s) => s.reason === "daily" && s.day === today),
    id,
  );
}

/** Deletes photo blobs that neither the live state nor any snapshot refers to. Returns how many. */
export async function gcPhotos(db: Db, liveState: AppState): Promise<number> {
  const tx = db.transaction(["photos", "snapshots"], "readwrite", {
    durability: "strict",
  });
  const used = new Set(photoIdsOf(liveState));
  for (const s of await tx.objectStore("snapshots").getAll())
    for (const id of s.photoIds) used.add(id);
  const unused = (await tx.objectStore("photos").getAllKeys()).filter(
    (id) => !used.has(id),
  );
  await Promise.all([
    ...unused.map((id) => tx.objectStore("photos").delete(id)),
    tx.done,
  ]);
  return unused.length;
}
