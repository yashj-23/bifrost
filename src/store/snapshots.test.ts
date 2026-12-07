import { IDBFactory } from "fake-indexeddb";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { addDays } from "../domain/dates";
import { createSeed } from "../domain/seed";
import { openDb } from "./db";
import {
  dailySnapshotIfNeeded,
  gcPhotos,
  listSnapshots,
  restoreSnapshot,
  takeSnapshot,
} from "./snapshots";

const NOW = new Date("2026-12-07T09:00:00");

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory();
});

describe("snapshots", () => {
  it("daily snapshot once per day keeps 7", async () => {
    const db = await openDb();
    const state = createSeed(NOW);
    const days = Array.from({ length: 9 }, (_, i) => addDays("2026-12-01", i));
    for (const day of days)
      expect(await dailySnapshotIfNeeded(db, state, day)).toBe(true);

    let daily = (await listSnapshots(db)).filter((s) => s.reason === "daily");
    expect(daily).toHaveLength(7);
    expect(daily.map((s) => s.day)).toEqual(days.slice(2).reverse());

    const next = addDays(days[8]!, 1);
    expect(await dailySnapshotIfNeeded(db, state, next)).toBe(true);
    expect(await dailySnapshotIfNeeded(db, state, next)).toBe(false);
    daily = (await listSnapshots(db)).filter((s) => s.reason === "daily");
    expect(daily).toHaveLength(7);
    expect(daily.filter((s) => s.day === next)).toHaveLength(1);
  });

  it("a repeat daily check reads no stored copies (fast launch with years of data)", async () => {
    const db = await openDb();
    const state = createSeed(NOW);
    expect(await dailySnapshotIfNeeded(db, state, "2026-12-07")).toBe(true);
    const tx = vi.spyOn(db, "transaction");
    const getAll = vi.spyOn(db, "getAll");
    expect(await dailySnapshotIfNeeded(db, state, "2026-12-07")).toBe(false);
    // One key lookup only: no read-write transaction, no stored copy loaded.
    expect(tx.mock.calls.filter((c) => c[1] === "readwrite")).toEqual([]);
    expect(getAll).not.toHaveBeenCalled();
  });

  it("pre-migration and pre-import keep the newest 5 together", async () => {
    const db = await openDb();
    for (let i = 0; i < 4; i++)
      await takeSnapshot(db, "pre-migration", { n: i }, []);
    for (let i = 4; i < 8; i++)
      await takeSnapshot(db, "pre-import", { n: i }, []);
    const kept = await listSnapshots(db);
    expect(kept).toHaveLength(5);
    const states = await Promise.all(
      kept.map(async (s) => (await db.get("snapshots", s.id))?.state),
    );
    expect(states).toEqual([7, 6, 5, 4, 3].map((n) => ({ n })));
  });

  it("a new pre-* snapshot survives when stored ones carry a later clock time", async () => {
    const db = await openDb();
    for (let i = 0; i < 5; i++)
      await db.put("snapshots", {
        id: `old${i}`,
        at: `2030-01-0${i + 1}T00:00:00.000Z`,
        reason: "pre-import",
        pinned: false,
        state: { n: `old${i}` },
        photoIds: [],
      });
    await takeSnapshot(db, "pre-import", { n: "fresh1" }, []);
    await takeSnapshot(db, "pre-migration", { n: "fresh2" }, []);
    const states = (await db.getAll("snapshots")).map((s) => s.state);
    expect(states).toHaveLength(5);
    expect(states).toContainEqual({ n: "fresh1" });
    expect(states).toContainEqual({ n: "fresh2" });
  });

  it("a new daily snapshot survives after the clock moves back", async () => {
    const db = await openDb();
    const state = createSeed(NOW);
    for (let i = 0; i < 7; i++)
      await db.put("snapshots", {
        id: `old${i}`,
        at: `2030-01-0${i + 1}T00:00:00.000Z`,
        reason: "daily",
        pinned: false,
        day: addDays("2030-01-01", i),
        state,
        photoIds: [],
      });
    expect(await dailySnapshotIfNeeded(db, state, "2026-12-07")).toBe(true);
    const daily = (await db.getAll("snapshots")).filter(
      (s) => s.reason === "daily",
    );
    expect(daily).toHaveLength(7);
    expect(daily.filter((s) => s.day === "2026-12-07")).toHaveLength(1);
  });

  it("two daily calls at once for the same day write one snapshot", async () => {
    const db = await openDb();
    const state = createSeed(NOW);
    const results = await Promise.all([
      dailySnapshotIfNeeded(db, state, "2026-12-07"),
      dailySnapshotIfNeeded(db, state, "2026-12-07"),
    ]);
    expect(results.filter(Boolean)).toHaveLength(1);
    const daily = (await db.getAll("snapshots")).filter(
      (s) => s.reason === "daily" && s.day === "2026-12-07",
    );
    expect(daily).toHaveLength(1);
  });

  it("pinned snapshots are never evicted", async () => {
    const db = await openDb();
    for (let i = 0; i < 10; i++)
      await takeSnapshot(db, "raw-failure", `raw ${i}`, []);
    for (let i = 0; i < 12; i++) await takeSnapshot(db, "pre-import", {}, []);
    for (let i = 0; i < 12; i++)
      await takeSnapshot(db, "pre-migration", {}, []);
    for (let i = 0; i < 12; i++)
      await dailySnapshotIfNeeded(
        db,
        createSeed(NOW),
        addDays("2026-12-01", i),
      );
    const raw = (await listSnapshots(db)).filter(
      (s) => s.reason === "raw-failure",
    );
    expect(raw).toHaveLength(10);
    expect(raw.every((s) => s.pinned)).toBe(true);
  });

  it("lists newest first without the state", async () => {
    const db = await openDb();
    await takeSnapshot(db, "pre-import", { a: 1 }, []);
    await takeSnapshot(db, "raw-failure", "x", []);
    const list = await listSnapshots(db);
    expect(list.map((s) => s.reason)).toEqual(["raw-failure", "pre-import"]);
    expect(list[1]).toEqual({
      id: expect.any(String),
      at: expect.any(String),
      reason: "pre-import",
      pinned: false,
    });
    expect(Date.parse(list[0]!.at)).toBeGreaterThanOrEqual(
      Date.parse(list[1]!.at),
    );
  });

  it("restoreSnapshot returns the state without writing the doc", async () => {
    const db = await openDb();
    const state = createSeed(NOW);
    await takeSnapshot(db, "pre-import", state, []);
    const [meta] = await listSnapshots(db);
    expect(await restoreSnapshot(db, meta!.id)).toEqual(state);
    expect(await db.get("doc", "state")).toBeUndefined();
    await expect(restoreSnapshot(db, "missing")).rejects.toThrow();
  });

  it("gcPhotos keeps blobs referenced by a snapshot", async () => {
    const db = await openDb();
    const live = createSeed(NOW);
    live.identities[0]!.photoId = "p0";
    await db.put("photos", new Blob(["0"]), "p0");
    await db.put("photos", new Blob(["1"]), "p1");
    await db.put("photos", new Blob(["2"]), "p2");
    await takeSnapshot(db, "pre-import", {}, ["p1"]);

    expect(await gcPhotos(db, live)).toBe(1);

    expect((await db.getAllKeys("photos")).sort()).toEqual(["p0", "p1"]);
  });
});
