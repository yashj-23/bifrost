// The IndexedDB database (TECH-DESIGN §4.1). The name `bifrost` is pinned forever:
// changing it makes old data invisible.
import { openDB, type DBSchema, type IDBPDatabase } from "idb";
import { CURRENT_SCHEMA } from "../domain/migrations";
import type { DayKey } from "../domain/types";

export type SnapshotReason =
  "daily" | "pre-migration" | "pre-import" | "raw-failure";

export interface SnapshotRecord {
  id: string;
  at: string;
  reason: SnapshotReason;
  pinned: boolean;
  /** Write order (1, 2, 3...), so "newest" never depends on the phone clock. A missing seq reads as 0. */
  seq?: number;
  /** Only on daily snapshots: the day they were taken for. */
  day?: DayKey;
  state: unknown;
  photoIds: string[];
}

export interface DocMeta {
  schemaVersion: number;
  savedAt: string;
}

export interface BifrostDB extends DBSchema {
  /** key 'state' holds the AppState JSON; key 'meta' holds DocMeta. */
  doc: { key: "state" | "meta"; value: unknown };
  photos: { key: string; value: Blob };
  snapshots: { key: string; value: SnapshotRecord };
}

export type Db = IDBPDatabase<BifrostDB>;

export const DB_NAME = "bifrost";
export const DB_VERSION = 1;

export function openDb(): Promise<Db> {
  return openDB<BifrostDB>(DB_NAME, DB_VERSION, {
    upgrade(db) {
      db.createObjectStore("doc");
      db.createObjectStore("photos");
      db.createObjectStore("snapshots", { keyPath: "id" });
    },
  });
}

/** One durable transaction: doc/state + doc/meta. */
export async function writeDoc(
  db: Db,
  state: unknown,
  now: Date,
): Promise<void> {
  const tx = db.transaction(["doc"], "readwrite", { durability: "strict" });
  const meta: DocMeta = {
    schemaVersion: CURRENT_SCHEMA,
    savedAt: now.toISOString(),
  };
  const store = tx.objectStore("doc");
  await Promise.all([
    store.put(state, "state"),
    store.put(meta, "meta"),
    tx.done,
  ]);
}
