# Slice A: Shell and Data Safety Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** the data foundation that never loses anything, plus the app shell:
- the data side: schema, dates, seed, migrations, repair, persistence, snapshots, daily auto-backup, export/import, undo, sound and haptics
- the shell side: the UI primitives, the zoom stack, and Home with 5 page-cards, which open placeholder sections

**Architecture:** pure `domain/` functions over one `AppState` document. `store/` holds it in Zustand and persists it through a single-flight writer into IndexedDB. The nav stack animates layers with transform and opacity only.

**Tech Stack:** as in plan 00. No new dependencies.

**Spec:** [docs/TECH-DESIGN.md](../TECH-DESIGN.md) §0, §3, §4, §5, §6, §7, §9. The look is `design/prototype2/index.html`.

## Global Constraints

- `CURRENT_SCHEMA = 1`. DB name `becoming`, DB version 1, stores `doc`, `photos`, `snapshots`.
- **Snapshot retention:**
  - `daily`: the newest 7
  - `pre-migration` and `pre-import`: the newest 5 together
  - `raw-failure`: `pinned: true`, never auto-deleted
- **Save timing:**
  - Debounce: 250 ms.
  - Important flush: `requestIdleCallback(fn, { timeout: 700 })`; fall back to `setTimeout(fn, 700)`.
  - Write retry backoff: 1 s, 2 s, 4 s; after 3 failures a sticky banner appears.
- **Text limits:** 100 for steps, routines, list lines, dump items and priority lines; 120 for "I am"; 280 for cards and notes; 32 for names. The counter shows in the last 20 characters.
- **Backup files:**
  - Auto-backup path: `Becoming/becoming-YYYY-MM-DD.json` under Documents. Keep the newest 7 matching `becoming-\d{4}-\d{2}-\d{2}\.json`.
  - Import rejects files over 30 MB and photos over 2 MB. Photos must be `data:image/jpeg` or `data:image/png`.
- **Motion:**
  - Easing `cubic-bezier(.22,1,.36,1)`; push 560 ms, pop 460 ms.
  - The layer underneath goes to `scale(.92)` and `opacity .3`.
  - Pinch closes below scale 0.88 (trackpad: 0.9).
  - Hold to confirm: 650 ms.
  - Animate only `transform` and `opacity`. `.moving` disables `backdrop-filter`.
- **Day key:** `dayStartHour` defaults to 4. A day key is `YYYY-MM-DD` in local time.
- **Copy:**
  - Toasts: "Saved", "Couldn't save. Trying again…", "Daily backup couldn't be saved".
  - Import confirm: "Replace everything?". Recovery title: "Your data couldn't be read."
  - Repair notice: "We fixed {n} small problem(s) in your data".

## Review Focus

1. **The app stays open across 4 am, or across midnight with a sheet open:** derived views, the daily snapshot and the daily backup run once for the new day. Test in Task 11, `day change while open`.
2. **Double tap on a card while a push animation runs:** exactly one layer is pushed. Test in Task 15, `ignores taps while moving`.
3. **Empty states:** a document with 0 areas, 0 identities and 0 cards still renders Home with no crash, and each card shows its empty line. Test in Task 16, `renders an empty document`.
4. **Emoji and long pasted text:** limits count characters as the user sees them, and a paste over the limit is cut with a toast. Test in Task 14, `Field cuts paste at limit by grapheme count`.
5. **A backup file from a phone that has been used for a long time:** a 3-year file of about 1 MB with 10 photos imports in under 2 s, and the preview counts are right. Test in Task 9, `imports the 3-year fixture`.

---

### Task 1: Schema, types and limits

**Files:**
- Create: `src/domain/schema.ts`, `src/domain/types.ts`, `src/domain/limits.ts`
- Test: `src/domain/schema.test.ts`

**Interfaces:**
- Produces:
  - `AppStateSchema` (structural: types and shapes only, **no** text limits)
  - the entity schemas `AreaSchema`, `StepSchema`, `RoutineSchema`, `IdentitySchema`, `TicksSchema`, `FolderSchema`, `CardSchema`, `DumpItemSchema`, `SettingsSchema`
  - `DEFAULT_SETTINGS: Settings`
  - `types.ts` holds `export type AppState = z.infer<typeof AppStateSchema>`, and the same for every entity; also `DayKey = string`, `Id = string`
  - `LIMITS = { line: 100, iam: 120, card: 280, name: 32 } as const`
  - `clampText(s: string, max: number): { text: string; cut: boolean }`, counting graphemes with `[...s]`
- The fields are exactly TECH-DESIGN §3.1. Every object uses Zod's default (strip).

**Tests:**
- `parses a minimal valid state`: a hand-built state with 1 area and 0 of everything else → `success`.
- `structural schema ignores text length`: a step text of 500 characters still parses.
- `strips unknown keys`: `{ ...state, hacker: 1 }` → the parsed result has no `hacker`.
- `rejects wrong types`: `steps: 'x'` → fails.
- `clampText counts emoji as one`: `clampText('😀'.repeat(101), 100)` → 100 emoji, `cut: true`; `clampText('abc', 100)` → `cut: false`.
- `DEFAULT_SETTINGS`: `dayStartHour 4`, `streakMinTicks 1`, `dailyCount 3`, `ritualUntilHour 12`, `reminders { morning: '08:00', night: '21:30' }`, `autoBackup true`, `sound true`, `vibration true`, `volume 0.9`.

**Commit:** `feat(domain): app state schema as the single source of types`

---

### Task 2: Day keys and dates

**Files:**
- Create: `src/domain/dates.ts`
- Test: `src/domain/dates.test.ts`, `src/domain/dates.london.test.ts` (sets `process.env.TZ = 'Europe/London'` at the top; vitest config gives this file its own environment through `// @vitest-environment-options`, or a separate project with `env: { TZ }`)

**Interfaces:**
- Produces:

```ts
dayKey(now: Date, dayStartHour: number): DayKey
addDays(day: DayKey, n: number): DayKey          // calendar maths on Y-M-D, never on ms
daysBetween(a: DayKey, b: DayKey): number        // b - a
weekday(day: DayKey): number                     // 0 = Sunday
lastNDays(today: DayKey, n: number): DayKey[]    // oldest first, ends with today
monthCells(today: DayKey, n = 31): { day: DayKey; weekday: number }[]
```

**Tests:**
- `before day start counts as yesterday`: `dayKey(new Date(2026,11,7,1,0), 4)` → `'2026-12-06'`. At 4:00 → `'2026-12-07'`.
- `addDays across month and year`: `addDays('2026-12-31', 1)` → `'2027-01-01'`; `addDays('2027-03-01', -1)` → `'2027-02-28'`.
- `daysBetween`: `('2026-12-01','2026-12-31')` → 30.
- `lastNDays(…, 31)` has length 31 and ends with today.
- London file: `addDays('2027-03-27', 1)` → `'2027-03-28'` and `addDays('2027-03-28', 1)` → `'2027-03-29'` (across the DST change); `dayKey` at 01:30 on the 23-hour day with start 4 → the day before.

**Commit:** `feat(domain): DST-safe day keys with a configurable day start`

---

### Task 3: Ids and palette

**Files:**
- Create: `src/domain/ids.ts`, `src/domain/palette.ts`
- Test: `src/domain/palette.test.ts`

**Interfaces:**
- Produces: `newId(): string` (10 characters, `crypto.getRandomValues`, base36), `PALETTE: readonly string[]` (the 20 hex values copied in order from the prototype `PALETTE`), and `nextColor(state: AppState): string`.

**Tests:**
- `PALETTE has 20 unique colours`.
- `nextColor skips colours in use`: areas use the first 4 → `PALETTE[4]`.
- `archived items free their colour`: the 1st area is archived → `PALETTE[0]`.
- `case-insensitive`: an area colour of `'#3b82f6'` blocks `'#3B82F6'`.
- `all 20 used → least-used first`: when every colour is used once and `PALETTE[3]` is used twice, a colour used once is returned, never `PALETTE[3]`.
- `newId` gives 1000 unique ids of length 10.

**Commit:** `feat(domain): ids and non-repeating colour palette`

---

### Task 4: Seed

**Files:**
- Create: `src/domain/seed.ts`
- Test: `src/domain/seed.test.ts`

**Interfaces:**
- Consumes: the schema, `newId` and `DEFAULT_SETTINGS`.
- Produces: `createSeed(now: Date): AppState`.

**Build:**
- [ ] Port the prototype's content exactly:
  - **Areas and steps:** the `AREAS` names, colours, icons and steps. `steps` + `later` become `Step[]` in order, and `done: 1` makes the first Study step `doneOn` yesterday.
  - **Identities:** `IDS` + `CUE`, with list keys mapped as `'Thought cues'→thought`, `Choices→choice`, `Behaviors→behavior`, `'Feel instead'→feel`, `'Old emotions to drop'→drop`.
  - **Routines:** `ROUT`.
  - **Playbook:** `RULES`, as 4 playbook folders with their cards; each area's `rule` becomes a card pinned to that area in the Rules folder.
  - **Overview:** `NOTES` (Overview "Notes" folder cards, with `identityId` linked by name), `PRIO`, and `DUMP`.
  - **Keywords:** Study `['chapter','exam','pyq','revise','study']`, Coding `['code','bug','commit','app','deploy']`, Gym `['gym','workout','squat','run','stretch']`, Friends `['call','message','meet','birthday']`.
  - **Home:** `onHome` is true for the first 4 identities.

**Tests:**
- `seed parses with the schema`.
- `seed counts`: 4 areas, 5 identities, 5 routines, 2 overview folders (`notes`, `priorities`) + 4 playbook folders, 3 priorities, 4 dump items.
- `no history`: `checkins` is `{}` and `routineLog` is `{}`.
- `colours are unique` across areas, identities, routines and folders that aren't archived.
- `exactly 4 onHome identities`.
- `every pinAreaIds id exists`, and `every card identityId exists or is null`.
- `fixture`: write the seed (with `createdAt` fixed) to `tests/fixtures/state-v1.json`. The test asserts the fixture still parses. This is the frozen v1 fixture, and it must never be edited after release.

**Commit:** `feat(domain): first-run seed from the prototype content + v1 fixture`

---

### Task 5: Migrations

**Files:**
- Create: `src/domain/migrations.ts`
- Test: `src/domain/migrations.test.ts`

**Interfaces:**
- Produces: `CURRENT_SCHEMA = 1`, `MIGRATIONS: Record<number, (doc: any) => any>` (empty for now), `migrate(doc: unknown): { doc: unknown; from: number }`, and `class NewerSchemaError extends Error { version: number }`.

**Tests:**
- `v1 passes through unchanged`: the fixture → the same object, `from: 1`.
- `newer schema throws`: `{ schemaVersion: 2 }` → throws `NewerSchemaError` with `version: 2`.
- `missing schemaVersion is treated as 1`.
- `every fixture migrates and parses`: a glob of `tests/fixtures/state-v*.json` → `AppStateSchema.parse(migrate(f).doc)` succeeds. This protects future migrations.
- `runs steps in order` (MIGRATIONS injected through a parameter in the test): for a v1 doc with fake `{1: add a, 2: add b}` and current = 3 → the result has a then b.

**Build:**
- [ ] `migrate(doc, migrations = MIGRATIONS, current = CURRENT_SCHEMA)`.

**Commit:** `feat(domain): migration chain with frozen fixtures`

---

### Task 6: Repair

**Files:**
- Create: `src/domain/repair.ts`
- Test: `src/domain/repair.test.ts`

**Interfaces:**
- Produces: `repairDoc(raw: unknown): { state: AppState; fixes: string[] } | null`.

**Build:**
- [ ] Repair one field at a time. These rules come in order:
  1. Not an object → `null`.
  2. For each top-level array, drop the entries that fail their entity schema, adding a fix line such as `"Removed 1 broken step"`.
  3. A missing or invalid top-level field → its default (an empty collection, or `DEFAULT_SETTINGS` merged key by key), with a fix line.
  4. Text over the limit → `clampText`, with a fix line `"Shortened 2 long lines"`.
  5. References to missing ids:
     - priorities: drop the entry
     - `pinAreaIds`: drop the id
     - card `identityId`: set to `null`
     - identity `areaId`: keep it (the "Other" group shows it)
     - `onHome` > 4: keep the first 4
  6. The result must pass `AppStateSchema`; otherwise → `null`.

**Tests:**
- `valid doc → no fixes`.
- `one broken step dropped, the rest kept`: 3 steps, 1 with `text: 5` → 2 steps, and the fixes contain `'Removed 1 broken step'`.
- `missing settings → defaults`.
- `partial settings merged`: `settings: { sound: false }` → `sound false`, every other key at its default.
- `long text shortened`.
- `dangling priority removed`.
- `more than 4 onHome trimmed to 4`.
- `garbage returns null`: `'hello'`, `null`, `[]`.

**Commit:** `feat(domain): field-by-field document repair`

---

### Task 7: Persistence: open, load, snapshots, photo GC

**Files:**
- Create: `src/store/db.ts`, `src/store/load.ts`, `src/store/snapshots.ts`
- Test: `src/store/load.test.ts`, `src/store/snapshots.test.ts`

**Interfaces:**
- Produces:

```ts
openDb(): Promise<IDBPDatabase<BecomingDB>>               // name 'becoming', v1, stores doc/photos/snapshots
type LoadResult =
  | { kind: 'ok'; state: AppState; fixes: string[] }       // fixes empty unless repaired
  | { kind: 'newer'; version: number }
  | { kind: 'unreadable'; snapshots: SnapshotMeta[] }
load(db, now: Date): Promise<LoadResult>
takeSnapshot(db, reason: 'daily' | 'pre-migration' | 'pre-import' | 'raw-failure', state: unknown, photoIds: string[]): Promise<void>
listSnapshots(db): Promise<SnapshotMeta[]>                 // { id, at, reason, pinned } newest first
restoreSnapshot(db, id): Promise<AppState>                 // only through an explicit user tap
dailySnapshotIfNeeded(db, state, today: DayKey): Promise<boolean>
gcPhotos(db, liveState: AppState): Promise<number>         // deletes blobs referenced by neither state nor any snapshot
```

**Tests** (fake-indexeddb; a fresh DB per test using `indexedDB = new IDBFactory()`):
- `empty db seeds and saves`: `load` → `ok`, there are 4 areas, and `doc/state` now exists.
- `older doc migrates with a pre-migration snapshot` (inject a fake v0→v1 migration through a parameter).
- `newer doc is untouched`: store `{schemaVersion: 99}` → `{kind:'newer', version: 99}`, and the stored doc is byte-identical afterwards.
- `broken doc repaired and raw copy pinned`: 1 bad step → `ok` with fixes; a `raw-failure` snapshot exists with `pinned: true`.
- `unreadable doc`: `doc/state = 'garbage'` → `unreadable`, the snapshot list is returned, the raw copy is pinned, and nothing is overwritten.
- `daily snapshot once per day keeps 7`: run on 9 different days → 7 `daily` snapshots; on the same day twice → still 1 new.
- `pinned snapshots are never evicted`: 10 raw-failure snapshots plus a lot of eviction → all 10 remain.
- `gcPhotos keeps blobs referenced by a snapshot`: photo `p1` is only in a snapshot → it is kept; `p2` is referenced nowhere → it is deleted, and the function returns 1.

**Commit:** `feat(store): load with repair, snapshots and safe photo GC`

---

### Task 8: Persistence: single-flight saver

**Files:**
- Create: `src/store/saver.ts`
- Test: `src/store/saver.test.ts`

**Interfaces:**
- Produces:

```ts
createSaver(opts: { db; getState: () => AppState; onError: (failures: number) => void; idle?: (fn: () => void) => void; now?: () => number }): {
  schedule(kind?: 'normal' | 'important'): void   // normal = 250 ms debounce; important = idle with 700 ms timeout
  flush(): Promise<void>                          // writes now if dirty
  readonly pending: boolean
}
```

- Every write runs `db.transaction(['doc'], 'readwrite', { durability: 'strict' })` and puts `state` + `meta {schemaVersion, savedAt}` with the state from `getState()` **at write start**.

**Tests** (fake timers):
- `debounces normal saves`: 5 schedules within 100 ms → 1 write after 250 ms.
- `important waits for idle`: with an injected `idle` capture, nothing is written until the idle callback runs.
- `single flight`: while a write is in progress (the transaction is held with a deferred promise), a new schedule → exactly one more write after it ends, and that write contains the **newest** state.
- `retry never writes stale state`: the first write fails, the state changes, the retry runs → the stored doc equals the newer state.
- `onError after 3 failures`: always failing → `onError(3)` called once; the backoff delays are 1 s, 2 s, 4 s.
- `flush writes immediately when dirty, no-op when clean`.

**Commit:** `feat(store): single-flight durable saver`

---

### Task 9: Backup build and read

**Files:**
- Create: `src/domain/backup.ts`
- Create fixtures: `tests/fixtures/backup-valid.json`, `backup-newer.json`, `backup-not-becoming.json`, `backup-bad-photo.json`, `backup-3year.json` (generated by `scripts/make-3year-fixture.mjs`: 20 identities × 1,095 days of random ticks + 10 small JPEG data URLs)
- Test: `src/domain/backup.test.ts`

**Interfaces:**
- Produces:

```ts
type BackupFile = { app: 'becoming'; schemaVersion: number; exportedAt: string; appVersion: string; state: AppState; photos: Record<string, string> };
buildBackup(state: AppState, photos: Record<string, string>, now: Date, appVersion: string): string    // JSON text
type ReadResult =
  | { ok: true; state: AppState; photos: Record<string, Blob>; preview: { areas: number; identities: number; checkins: number; since: DayKey | null }; notes: string[] }
  | { ok: false; error: 'too-big' | 'not-json' | 'not-becoming' | 'newer' | 'invalid' };
readBackup(text: string): Promise<ReadResult>
```

**Build:**
- [ ] `readBackup` runs these checks in order:
  1. length > 30 MB → `too-big`
  2. `JSON.parse` fails → `not-json`
  3. `app !== 'becoming'` → `not-becoming`
  4. `migrate` throws `NewerSchemaError` → `newer`
  5. then `repairDoc`; `null` → `invalid`; text limits are applied as cuts, with notes
- [ ] Photos must be `data:image/(jpeg|png);base64,` and decode to ≤ 2 MB. Any others are dropped, with a note "Dropped 1 broken photo", and that identity gets `photoId = null`.
- [ ] `preview.checkins` = the total number of day entries across identities; `since` = the earliest day key.

**Tests:**
- `round trip`: `readBackup(buildBackup(seed))` → `ok` and the state deep-equals the seed.
- `rejects too big` (a 31 MB string), `not-json`, `not-becoming`, `newer` (each fixture).
- `drops a bad photo with a note` (fixture) and clears the photoId.
- `strips unknown keys and cuts long text with notes`.
- `imports the 3-year fixture`: `ok`, `preview.identities === 20`, `preview.checkins === 21900`, completes in < 2000 ms (measured with `performance.now()`).

**Commit:** `feat(domain): validated backup export and import`

---

### Task 10: Daily auto-backup

**Files:**
- Create: `src/store/autoBackup.ts`
- Test: `src/store/autoBackup.test.ts`

**Interfaces:**
- Consumes: `Platform.files`, `buildBackup`, and the photo blobs from the db, converted to data URLs.
- Produces: `runDailyBackup(p: Platform, state: AppState, photos: Record<string, string>, today: DayKey, now: Date, appVersion: string): Promise<'written' | 'skipped' | 'failed'>`.

**Build:**
- [ ] Skip if `!state.settings.autoBackup` or the file for today already exists. Otherwise write `Becoming/becoming-${today}.json`, then list the files and delete the oldest beyond 7 (only names matching the pattern; other files in the folder are never touched). On success, set `settings.lastBackupAt` (through a returned value the store applies).

**Tests** (fake platform):
- `writes today's file`.
- `same day twice → skipped`.
- `keeps 7 newest`: with 9 existing dated files → 7 remain, including today's.
- `never deletes unrelated files`: `Becoming/notes.txt` survives.
- `off when autoBackup false → skipped`.
- `write throws → 'failed'` and the state is untouched.

**Commit:** `feat(store): daily automatic backup file, keep 7`

---

### Task 11: Store, lifecycle and day change

**Files:**
- Create: `src/store/store.ts`, `src/store/lifecycle.ts`, `src/store/boot.ts`, `src/store/uiTypes.ts` (`SheetSpec = { kind: string; props?: unknown }`, `Toast = { id: string; text: string; action?: { label: string; run: () => void } }`), `src/nav/routes.ts` (the `L2`, `L3`, `Stack` and `Route = L2 | L3` types from TECH-DESIGN §6; Task 15 adds its behaviour)
- Test: `src/store/store.test.ts`, `src/store/lifecycle.test.ts`

**Interfaces:**
- Produces:

```ts
type UiState = { stack: Route[]; sheet: SheetSpec | null; toasts: Toast[]; moving: boolean; banner: 'save-failed' | null; ritualOpen: boolean };
useApp: UseBoundStore<StoreApi<{ data: AppState; ui: UiState; today: DayKey;
  act(fn: (s: AppState, today: DayKey) => AppState, kind?: 'normal' | 'important'): void;   // every domain action goes through here
  toast(text: string): void; setUi(p: Partial<UiState>): void; setToday(d: DayKey): void }>>
boot(p: Platform, now: () => Date): Promise<LoadResult>   // open db → load → put in store → daily snapshot + daily backup → start lifecycle
startLifecycle(p: Platform, saver, now: () => Date): () => void  // pause → flush; resume → check day; 60 s interval while visible
```

**Tests:**
- `act updates data and schedules a save` (the saver is spied).
- `act with important uses the idle path`.
- `pause flushes`: `fake.fire('pause')` → `saver.flush` was called.
- `day change while open`: the clock moves from 03:59 to 04:01 → `today` changes once, `dailySnapshotIfNeeded` and `runDailyBackup` are called once for the new day; another tick on the same day → not called again.
- `resume checks the day`.
- `save failure shows the banner after 3`.

**Commit:** `feat(store): zustand store, boot sequence and lifecycle`

---

### Task 12: Undo as an inverse operation

**Files:**
- Create: `src/domain/undo.ts`
- Test: `src/domain/undo.test.ts`

**Interfaces:**
- Produces: `removeWithUndo<K extends 'steps' | 'cards' | 'dump'>(s: AppState, key: K, id: Id): { state: AppState; undo: (later: AppState) => AppState }`. The undo puts the item back at its original index, clamped to the current length. If an item with that id already exists, undo does nothing. Slices reuse this; deleting a folder adds its own variant in plan 04.

**Tests:**
- `undo restores at the same index`.
- `undo keeps changes made after the delete`: delete step B, tick an identity in `later`, undo → B is back **and** the tick is still there.
- `undo twice is harmless`.
- `undo after the list shrank clamps the index`.

**Commit:** `feat(domain): undo that never discards later changes`

---

### Task 13: Sound kit and feedback

**Files:**
- Create: `src/feedback/sound.ts`, `src/feedback/feedback.ts`
- Test: `src/feedback/sound.test.ts`, `src/feedback/feedback.test.ts`

**Interfaces:**
- Produces:

```ts
snap(f: number): number                               // nearest C-pentatonic note (prototype PENTA over octaves -2..+3)
createSound(ctxFactory: () => AudioContext): { note(f, o?); S: Record<'tap'|'open'|'close'|'on'|'off'|'done', () => void>; swell(): () => void; fx(f: number): void; setVolume(v: number): void; warm(): void; resume(): void }
type Moment = 'tap' | 'open' | 'close' | 'on' | 'off' | 'done' | 'holdStart';
createFeedback(sound, haptics: Platform['haptics'], getSettings: () => Settings): { play(m: Moment): void; hold(): () => void }
```

- The parameters are copied from the prototype `audio()`, `note()`, `S` and `swell()`: delay .19, feedback .28, lowpass 1700, wet .22, compressor threshold -20 and ratio 3, and the partials `[1,1,sine] [4,.16,sine] [2,.1,triangle]`.
- Haptic patterns: tap `[5]`, open `[7]`, close `[5]`, on `[10,40,14]`, off `[7]`, done `[12,60,12,60,30]`, hold `[4,140,4,140,4,140,4]`.

**Tests:**
- `snap(260)` → `261.63`; `snap(500)` → `523.26` (the 440×… octave rounding is the same as the prototype's `snap`, within 0.01).
- `sound off → no notes, no haptics` (a fake AudioContext counts `createOscillator`).
- `vibration off → sound plays, no haptics`.
- `done plays 5 notes and the done pattern`.
- `hold() returns a cancel that stops the swell and calls the haptics cancel`.
- `resume() calls ctx.resume when suspended`.
- `warm() creates the context once` (it's called on the first pointerdown).

**Commit:** `feat(feedback): marimba sound kit and haptic patterns from the prototype`

---

### Task 14: Design tokens and UI primitives

**Files:**
- Create: `src/styles/tokens.css`, `src/styles/base.css`, `src/ui/{Field,HoldButton,useHold,Toast,Burst,Sheet,TopBar,PageCard,GlassFolder,Fab,Segmented,Chip,Swatches,Icon}.tsx`, plus a `.css` file for each
- Test: `src/ui/useHold.test.tsx`, `src/ui/Field.test.tsx`, `src/ui/Sheet.test.tsx`, `src/ui/primitives.test.tsx`

**Build:**
- [ ] Port the CSS from the prototype `<style>` one to one, split by component. Colours, radii, glows, fonts and spacing are copied, not reinvented. `IC` icons become `Icon name=…` SVG paths.
- [ ] The `.moving` ancestor class sets `backdrop-filter: none` and a pre-mixed background on `.fd` (glass folder).

**Interfaces:**
- Produces:

```ts
useHold(onDone: () => void, ms = 650): { onPointerDown; onPointerUp; onPointerLeave; onPointerCancel; holding: boolean }  // also starts feedback.hold()
<Field value onChange max placeholder ariaLabel onSubmit />   // counter in the last 20 characters; paste cut + toast "Cut to {max} characters"
<Sheet open onClose title accent>…</Sheet>                     // portal; focus trap; Escape + back close; focus returns to the opener
<HoldButton label onDone accent />  <Toast/>  burst(el: Element, color: string): void
<PageCard go glow title>…</PageCard>  <GlassFolder color icon count name line onOpen pics? />
<TopBar title small right? onBack />  <Segmented options value onChange />  <Chip …/>  <Swatches value onPick />
```

**Tests:**
- `hold fires after 650 ms`, `release at 400 ms → no fire`, `pointerleave cancels`, and `fires once even if held 2 s`.
- `Field shows a counter only near the limit`: with 79 of 100 → no counter; with 81 → `81/100`.
- `Field cuts paste at limit by grapheme count`: pasting 150 emoji with max 100 → the value has 100 graphemes and the toast "Cut to 100 characters" shows.
- `Sheet traps focus and returns it`: open from a button, Tab cycles inside, Escape closes, and focus is back on the button.
- `GlassFolder is a button with an accessible name` (`getByRole('button', { name: /Study/ })`).
- An axe check on each primitive story render.

**Commit:** `feat(ui): design tokens and primitives ported from the prototype`

---

### Task 15: Zoom navigation stack

**Files:**
- Create: `src/nav/routes.ts`, `src/nav/Stack.tsx`, `src/nav/zoom.ts`, `src/nav/usePinch.ts`, `src/nav/back.ts`
- Test: `src/nav/routes.test-d.ts` (type tests through `vitest --typecheck`), `src/nav/Stack.test.tsx`, `src/nav/usePinch.test.tsx`, `src/nav/back.test.ts`

**Interfaces:**
- Produces:

```ts
type L2 = …; type L3 = …; type Stack = [] | [L2] | [L2, L3];   // exactly TECH-DESIGN §6
push(route: L2 | L3, from: Element): void   // L2 only on empty stack, L3 only on [L2]; throws in dev otherwise
pop(): void
prepare(route): void                        // pointerdown pre-render into the hidden layer
zoomIn(ghostFrom: DOMRect, layer: HTMLElement, under: HTMLElement): Animation[]  // transform+opacity only
zoomOut(…): Animation[]
handleBack(ui: UiState): 'close-sheet' | 'skip-ritual' | 'pop' | 'minimize'
```

**Tests:**
- Type tests: `const s: Stack = [{s:'todo'},{p:'area',id:'x'},{p:'notes'}]` fails with `@ts-expect-error`.
- `push then pop returns to home`.
- `ignores taps while moving`: 2 quick taps on a card → the stack length is 1.
- `zoom animates only transform and opacity`: spy on `Element.prototype.animate` and collect keyframe keys → a subset of `{transform, opacity, offset, easing}`.
- `moving class is set during animation and removed after` (fake `finished` promises).
- `back order`: sheet open → `close-sheet`; ritual open → `skip-ritual`; stack non-empty → `pop`; else → `minimize`.
- `pinch closes below 0.88, springs back at 0.9` (synthetic 2-touch events).
- `pop re-finds the source by data-nav after re-render` and gives it the bounce.
- `prepare renders the hidden layer with visibility:hidden`.

**Commit:** `feat(nav): typed 3-level zoom stack with ghost transform animation`

---

### Task 16: Home and placeholder sections

**Files:**
- Create: `src/screens/home/Home.tsx`, `src/screens/sections/Placeholder.tsx`, `src/App.tsx` (replaces the skeleton; the skeleton stays reachable at `?skeleton` for phone tests)
- Test: `src/screens/home/Home.test.tsx`

**Build:**
- [ ] Home, from top to bottom (APP-GUIDE §4):
  1. date + "Becoming" + menu button (opens Settings)
  2. Overview card with the big word
  3. Identity card: 4 rings for the `onHome` identities + "Day N" (a placeholder `Day 0` until plan 03 wires the streaks)
  4. To-do card: the NEXT of priority #1 + 4 small area boxes (placeholder data from the state)
  5. Streaks card: 4 mini grids (empty)
  6. Playbook card: the first Playbook card's main line
  7. FAB `+` (wired in plan 02)
- [ ] The entrance: settle from `scale(1.04)` + cards rise with a 60 ms stagger, using transform and opacity only.
- [ ] Each card pushes its L2 section; until its slice lands, a section is a `Placeholder` with a TopBar and "Coming in the next build".

**Tests:**
- `shows 5 page-cards in order` (by role and name).
- `tapping To-do opens the To-do section and back returns`.
- `renders an empty document`: a state with no areas, identities or cards → no throw; the To-do card says "Write your first step"; Playbook says "Add your first card"; the Identity card shows no rings and "Day 0".
- axe check.

**Commit:** `feat(screens): home with five page-cards and section placeholders`

---

### Task 17: Settings sheet, restore flow and recovery screens

**Files:**
- Create: `src/screens/settings/Settings.tsx`, `src/screens/settings/Restore.tsx`, `src/screens/recovery/Recovery.tsx`, `src/screens/recovery/Newer.tsx`
- Test: `src/screens/settings/Settings.test.tsx`, `src/screens/recovery/Recovery.test.tsx`

**Build:**
- [ ] **Settings** (this slice): Sound, Volume, Vibration, "Daily backup" switch + "Last backup: {relative}", **Back up now** (→ `files.shareText`), **Restore from backup** (file input with **no accept attribute**), and the version.
- [ ] **Restore:** read the file → `readBackup` → show the preview ("{areas} areas · {identities} identities · {checkins} check-ins · from {since}") + the notes → **Replace everything?** → `takeSnapshot('pre-import', current, photoIds)` → put the state and photos → `gcPhotos` → toast "Restored".
- [ ] **Recovery:** "Your data couldn't be read." It lists the snapshots with their date and reason, and each one has **Use this copy** (with a confirm). Plus **Export raw data** (shares the raw doc text) and **Start fresh** (seeds; the raw copy is already pinned).
- [ ] **Newer:** "This data is from a newer version. Install the latest app." + **Export backup**.
- [ ] **Save-failed banner** (`src/ui/SaveBanner.tsx`, rendered by App when `ui.banner === 'save-failed'`): "Your changes couldn't be saved." + **Export backup**. It hides after the next successful write.
- [ ] The repair notice after boot is a toast with the fix count; tapping it shows the list.

**Tests:**
- `toggles persist to settings`.
- `restore shows preview and only replaces after confirm` (a valid fixture file).
- `restore error messages`: `not-json` → "That file isn't a Becoming backup."; `newer` → "This backup is from a newer version of the app."; `too-big` → "That file is too big to be a backup."
- `restore takes a pre-import snapshot first` (db spy order).
- `recovery lists snapshots with dates and needs a tap`.
- `newer screen never writes` (db spy: 0 writes).
- `save banner shows on failure and hides after a good write`.
- axe check.

**Commit:** `feat(screens): settings, restore with preview, recovery and newer-version screens`

---

### Task 18: Slice A end-to-end, frame budget, visual check

**Files:**
- Create: `tests/e2e/slice-a.spec.ts`, `tests/perf/zoom.perf.ts`, `scripts/contact-sheet.mjs`
- Modify: `package.json` (`test:perf`)

**Tests:**
- e2e `reload keeps data`: toggle Sound off in Settings → reload → it is still off.
- e2e `export then import round trip`: Back up now (the web download is captured) → change a setting → Restore that file → the setting is back.
- e2e `zoom in and out`: tap To-do → the placeholder heading is visible → back → Home is visible; tap again works.
- e2e `daily backup on second day`: set the page clock (`page.clock`) to day 1, then to day 2 → the web backup store holds 2 files.
- perf `zoom.perf.ts`: 4× CPU throttle (CDP), one warm-up tap, then rAF frame deltas over push and pop of To-do → median ≤ 16.7 ms, worst ≤ 33 ms, 0 long tasks. Print the numbers. This is **not** run in CI.
- visual: `contact-sheet.mjs` screenshots Home + one section at 390×844 next to the matching prototype screenshots (ffmpeg hstack) → `deliverables/slice-a-vs-prototype.png`. Review it by eye; fix any difference before calling the slice done.

**Done when:**
- `npm test`, `npm run test:e2e` and `lint` are green, and `test:perf` is within budget.
- The contact sheet matches the prototype.
- CI is green after the push (ask first), and the new APK installs over the skeleton on Yash's phone.
- Then run senior-dev-review on Slice A (map step 10).

**Commit:** `test: slice A e2e, frame budget script and visual check`
