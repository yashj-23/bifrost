import { Blob as NodeBlob } from "node:buffer";
import { IDBFactory } from "fake-indexeddb";
import { beforeEach, describe, expect, it } from "vitest";
import { addDays } from "../domain/dates";
import { createSeed } from "../domain/seed";
import { createFakePlatform } from "../platform/fake";
import { openDb } from "./db";
import { readPhotoDataUrls, runDailyBackup } from "./autoBackup";

const NOW = new Date("2026-12-07T09:00:00");
const TODAY = "2026-12-07";
const VERSION = "0.1.1";

beforeEach(() => {
  globalThis.indexedDB = new IDBFactory();
});

describe("runDailyBackup", () => {
  it("writes today's file", async () => {
    const p = createFakePlatform();
    const state = createSeed(NOW);
    const photos = { p1: "data:image/png;base64,iVBORw0KGgo=" };

    expect(await runDailyBackup(p, state, photos, TODAY, NOW, VERSION)).toBe("written");

    const text = p.files.get(`Bifrost/bifrost-${TODAY}.json`);
    expect(text).toBeDefined();
    const file = JSON.parse(text!);
    expect(file.app).toBe("bifrost");
    expect(file.appVersion).toBe(VERSION);
    expect(file.exportedAt).toBe(NOW.toISOString());
    expect(file.state).toEqual(state);
    expect(file.photos).toEqual(photos);
  });

  it("same day twice → skipped", async () => {
    const p = createFakePlatform();
    const state = createSeed(NOW);
    expect(await runDailyBackup(p, state, {}, TODAY, NOW, VERSION)).toBe("written");
    const writes = () => p.calls.filter((c) => c.name === "files.writeDocument").length;
    expect(writes()).toBe(1);

    // The store records lastBackupAt after a good write; the second run sees it.
    const after = { ...state, settings: { ...state.settings, lastBackupAt: NOW.toISOString() } };
    expect(await runDailyBackup(p, after, {}, TODAY, NOW, VERSION)).toBe("skipped");
    expect(writes()).toBe(1);
  });

  it("a file cut short earlier today (app killed mid-write) is written again", async () => {
    const p = createFakePlatform();
    const state = createSeed(NOW); // lastBackupAt is null: no good write recorded today
    await p.files.writeDocument(`Bifrost/bifrost-${TODAY}.json`, '{"app":"bifr');

    expect(await runDailyBackup(p, state, {}, TODAY, NOW, VERSION)).toBe("written");
    expect(JSON.parse(p.files.get(`Bifrost/bifrost-${TODAY}.json`)!).app).toBe("bifrost");
  });

  it("a backup recorded yesterday does not skip today", async () => {
    const p = createFakePlatform();
    const yesterday = new Date("2026-12-06T09:00:00");
    const state = { ...createSeed(NOW), settings: { ...createSeed(NOW).settings, lastBackupAt: yesterday.toISOString() } };
    expect(await runDailyBackup(p, state, {}, TODAY, NOW, VERSION)).toBe("written");
  });

  it("keeps 7 newest", async () => {
    const p = createFakePlatform();
    const old = Array.from({ length: 9 }, (_, i) => addDays(TODAY, i - 9));
    for (const day of old) p.files.set(`Bifrost/bifrost-${day}.json`, "{}");

    expect(await runDailyBackup(p, createSeed(NOW), {}, TODAY, NOW, VERSION)).toBe("written");

    const left = (await p.files.listDocuments("Bifrost")).sort();
    expect(left).toHaveLength(7);
    expect(left).toContain(`bifrost-${TODAY}.json`);
    expect(left).toEqual([...old.slice(3), TODAY].map((d) => `bifrost-${d}.json`));
  });

  it("never deletes unrelated files", async () => {
    const p = createFakePlatform();
    for (let i = 1; i <= 9; i++) p.files.set(`Bifrost/bifrost-${addDays(TODAY, -i)}.json`, "{}");
    p.files.set("Bifrost/notes.txt", "mine");
    p.files.set("Bifrost/bifrost-2020-01-01.json.bak", "copy");
    p.files.set("Bifrost/bifrost-2020-01-01 (1).json", "copy");

    expect(await runDailyBackup(p, createSeed(NOW), {}, TODAY, NOW, VERSION)).toBe("written");

    expect(p.files.get("Bifrost/notes.txt")).toBe("mine");
    expect(p.files.has("Bifrost/bifrost-2020-01-01.json.bak")).toBe(true);
    expect(p.files.has("Bifrost/bifrost-2020-01-01 (1).json")).toBe(true);
    const deleted = p.calls.filter((c) => c.name === "files.deleteDocument").map((c) => c.args[0]);
    expect(deleted).toHaveLength(3);
    for (const path of deleted) expect(path).toMatch(/^Bifrost\/bifrost-\d{4}-\d{2}-\d{2}\.json$/);
  });

  it("never deletes today's file even when newer-dated files exist", async () => {
    const p = createFakePlatform();
    for (let i = 1; i <= 8; i++) p.files.set(`Bifrost/bifrost-${addDays(TODAY, i)}.json`, "{}");

    expect(await runDailyBackup(p, createSeed(NOW), {}, TODAY, NOW, VERSION)).toBe("written");

    expect(p.files.has(`Bifrost/bifrost-${TODAY}.json`)).toBe(true);
    expect(await p.files.listDocuments("Bifrost")).toHaveLength(7);
  });

  it("off when autoBackup false → skipped", async () => {
    const p = createFakePlatform();
    const state = createSeed(NOW);
    state.settings.autoBackup = false;

    expect(await runDailyBackup(p, state, {}, TODAY, NOW, VERSION)).toBe("skipped");
    expect(p.calls.filter((c) => c.name.startsWith("files."))).toEqual([]);

    // positive control: the same state with the switch on is written
    state.settings.autoBackup = true;
    expect(await runDailyBackup(p, state, {}, TODAY, NOW, VERSION)).toBe("written");
  });

  it("write throws → 'failed'", async () => {
    const p = createFakePlatform();
    p.files.writeDocument = async () => {
      throw new Error("disk full");
    };
    const state = createSeed(NOW);
    const before = structuredClone(state);

    expect(await runDailyBackup(p, state, {}, TODAY, NOW, VERSION)).toBe("failed");
    expect(state).toEqual(before);
    expect(state.settings.lastBackupAt).toBeNull();
    expect(p.calls.filter((c) => c.name === "files.deleteDocument")).toEqual([]);
  });

  it("list throws → today's file is still written (listing is only for the clean-up)", async () => {
    const p = createFakePlatform();
    p.files.listDocuments = async () => {
      throw new Error("no permission");
    };
    expect(await runDailyBackup(p, createSeed(NOW), {}, TODAY, NOW, VERSION)).toBe("written");
    expect(p.files.has(`Bifrost/bifrost-${TODAY}.json`)).toBe(true);
  });

  it("a failed clean-up still counts as written", async () => {
    const p = createFakePlatform();
    for (let i = 1; i <= 9; i++) p.files.set(`Bifrost/bifrost-${addDays(TODAY, -i)}.json`, "{}");
    p.files.deleteDocument = async () => {
      throw new Error("locked");
    };
    expect(await runDailyBackup(p, createSeed(NOW), {}, TODAY, NOW, VERSION)).toBe("written");
    expect(p.files.has(`Bifrost/bifrost-${TODAY}.json`)).toBe(true);
  });
});

describe("readPhotoDataUrls", () => {
  it("turns photo blobs into data URLs", async () => {
    const db = await openDb();
    expect(await readPhotoDataUrls(db)).toEqual({});
    const bytes = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10]);
    // fake-indexeddb clones with Node's structuredClone, which turns a jsdom Blob into {};
    // a Node Blob survives the clone, like a real Blob does in the WebView.
    await db.put("photos", new NodeBlob([bytes], { type: "image/jpeg" }) as unknown as Blob, "p1");

    expect(await readPhotoDataUrls(db)).toEqual({ p1: "data:image/jpeg;base64,/9j/4AAQ" });
  });
});
