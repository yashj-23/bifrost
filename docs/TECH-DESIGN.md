# Becoming: tech design

Version 2 · 2026-12-06 · status: reviewed (plan-eng-review + an independent reviewer); fixes applied

This is how the signed-off prototype (`design/prototype2/index.html`) becomes a real Android app. The **what** lives in [APP-BRIEF.md](APP-BRIEF.md) and [APP-GUIDE.md](APP-GUIDE.md). This file covers the **how**. If this file disagrees with the brief, the brief wins.

---

## 0. The 8 rules this design must never break

1. **Data never gets lost.**
   - Updates keep data: the same app id, the same signing key (from the very first APK), the same WebView origin (`https://localhost`) and the same database name.
   - A daily automatic backup file lives outside the app (section 4.6).
   - Every risky change (a migration, an import, a broken load) keeps a copy you can go back to (section 4.5).
2. **No network.** The app makes zero network calls: no analytics, no fonts from a CDN, no AI. A Content-Security-Policy enforces it.
3. **3 levels, never more.** Navigation types make a 4th level impossible to write (section 6).
4. **Domain logic is pure and tested.** Every rule (NEXT, today max 3, streaks, rotation, sorting) is a pure function in `src/domain/`, tested before it is written.
5. **Native features sit behind ports.** Every Capacitor plugin call goes through `src/platform/`, which has a web version and a fake for tests. Screens never import Capacitor directly.
6. **The prototype is the visual spec.** Colours, sizes, easing, sounds and copy come from prototype 2. "Matches side by side" is a done check.
7. **Smooth on a mid-range Android phone.** Only `transform` and `opacity` are animated. The frame budget in section 9 is measured, not guessed. These are Yash's own rules, from `app-design-studio/references/motion-and-sound.md`.
8. **Small and boring.** No dependency without a clear job. No backend, no router library, no UI kit.

---

## 1. Stack

| Layer | Choice | Why |
|---|---|---|
| UI | React + TypeScript (strict) | the agreed stack; the prototype's screens map onto components |
| Build | Vite | fast; the standard for Capacitor web apps |
| Native shell | Capacitor (Android only) | APK from web code; real haptics, notifications and files |
| State | Zustand (one store) + Immer inside domain functions | tiny; works outside React (for persistence and notifications); Immer keeps nested updates readable |
| Validation | Zod (the schema is the single source of the types) | checks the loaded state and every backup file |
| Storage | IndexedDB through `idb` (a small promise wrapper) | the browser's built-in database; ships with the WebView |
| Styling | plain CSS with CSS variables (tokens), one `.css` file per component | the prototype is already CSS-variable based, so porting is 1:1 |
| Unit and component tests | Vitest + Testing Library + `fake-indexeddb` + `vitest-axe` | fast, jsdom, accessibility checks in component tests |
| End-to-end tests | Playwright, Chromium, 390×844, touch on | same phone viewport used throughout design |
| CI | GitHub Actions in a **private** repo (`yashj-23`), driven with `git` and `gh` directly | no Android SDK on the Mac, so every APK is built in CI |

Versions: the current stable version of each at scaffold time (step 3), pinned exactly by `package-lock.json`. Capacitor plugins must share the core's major version.

**Capacitor plugins:** `@capacitor/app` (back button, pause and resume), `@capacitor/haptics`, `@capacitor/local-notifications`, `@capacitor/filesystem` (backup files), `@capacitor/share` (sending a backup) and `@capacitor/clipboard` (the AI prompt). **No camera plugin:** a normal `<input type="file" accept="image/*">` opens Android's picker, which already offers the camera.

---

## 2. Module layout

```
src/
  domain/          pure logic, no React, no I/O; most of the tests live here
    schema.ts        Zod schemas = the ONE definition of AppState; LIMITS
    types.ts         only `export type X = z.infer<typeof XSchema>`, never hand-written
    seed.ts          first-run content (Yash's areas, identities, routines, playbook)
    dates.ts         local "day keys" with a 4 am day start; ranges; month grids (DST-safe)
    ids.ts           id generation
    palette.ts       the 20 colours, nextColor()
    areas.ts         NEXT, today ≤ 3, later, done, Too big?, leave-a-next-step, priority order
    routines.ts      tick and untick per day; which days a routine is active
    identities.ts    create, edit lists, tick (4 ticks), tile lines (first line of each list)
    streaks.ts       day level 0–4, current, best, blooms, "of last 31", per-tick counts, active-day filter
    playbook.ts      cards, pins ("Before you start"), the 7-day daily plan
    overview.ts      priorities (rank, move up, add, remove), notes, own folders
    dump.ts          brain dump add, Sort it moves, keyword suggestion
    ritual.ts        when the ritual auto-opens; today's chosen areas
    undo.ts          inverse operations for deletes
    aiParse.ts       parse a pasted AI answer into identity lists
    migrations.ts    v1 → v2 → … pure functions on the whole saved document
    repair.ts        load-time repair: clamp or drop bad fields one at a time, with a report
    backup.ts        build and read a backup file (validate, migrate, preview counts)
  store/
    store.ts         Zustand store: { data: AppState, ui: UiState } + actions that call domain/
    selectors.ts     memoised derived views (NEXT, today, streaks); screens use these
    persist.ts       load / single-flight save / flush / snapshots / daily auto-backup
  platform/        ports; each has native + web + fake versions
    haptics.ts  notify.ts  files.ts  share.ts  clipboard.ts  lifecycle.ts  index.ts
  feedback/
    sound.ts         Web Audio marimba kit (note, S.tap/open/close/on/off/done, swell, fx)
    feedback.ts      one call per moment: feedback('done') → sound + haptic, respects settings
  nav/
    routes.ts        typed Level-2 and Level-3 routes (section 6)
    Stack.tsx        the layer stack: push / pop, zoom animation, pinch, back button
    Sheet.tsx  Toast.tsx  Burst.tsx  usePinch.ts  useHold.ts
  ui/              shared pieces from the prototype's element list (APP-GUIDE §3)
    PageCard  GlassFolder  Hero  NextCard  HoldButton  StepRow  PhotoRing  FlowerCalendar
    DotGrid  Segmented  Chip  Glyph  Swatches  Field  TopBar  Fab
  screens/
    home/  overview/  todo/  identity/  streaks/  playbook/  settings/  ritual/  recovery/
  styles/
    tokens.css       colours, radii, easing (cubic-bezier(.22,1,.36,1)), fonts, spacing
    base.css
  main.tsx  App.tsx
tests/
  fixtures/        saved documents for every schema version + a 3-year document + backup files (valid and broken)
  e2e/             Playwright specs
  perf/            the frame-budget script (section 9)
android/           generated by `npx cap add android`, committed (app id, signing, debug suffix)
.github/workflows/ ci.yml  release.yml
```

How it depends: `screens → ui, nav, store, feedback`; `store → domain, platform`; `domain → nothing`. A lint rule (`no-restricted-imports`) blocks `domain/` from importing React, the store or the platform folder, and blocks screens from importing `@capacitor/*` or `store/persist`.

---

## 3. Data model

### 3.1 The saved document

All data is **one JSON document** (`AppState`) plus photo blobs. One person's data stays small: about 1 MB after 3 years (section 4.4). One document means one schema, one migration path and one backup format, all with the same code.

It was weighed against a second shape: one IndexedDB store per entity, with a repository each. That shape needs more code and has no use for it, because there are no queries beyond "load everything". The document hides storage behind two calls (`load`, `save`). The source of truth is `schema.ts`; the sketch below is only for reading.

```ts
type DayKey = string;            // 'YYYY-MM-DD' in local time, day starts at settings.dayStartHour
type Id = string;                // short random id
type Color = string;             // '#RRGGBB'

AppState {
  schemaVersion: 1;
  createdAt: string;             // ISO
  areas: Area[];                 // manual order; priorities sort the To-do view
  steps: Step[];
  routines: Routine[];
  routineLog: Record<Id, DayKey[]>;            // routineId → days it was ticked
  identities: Identity[];
  checkins: Record<Id, Record<DayKey, Ticks>>; // identityId → day → 4 ticks
  priorities: { areaId: Id; line: string }[];  // ranked, index 0 = #1
  folders: Folder[];             // Overview and Playbook folders, including the built-in ones
  cards: Card[];                 // notes, playbook cards, own-folder cards
  dump: DumpItem[];
  dailyPlan: { day: DayKey; cardIds: Id[] }[]; // today + the next 6 days, fixed once planned
  pinSeen: Record<Id, DayKey>;   // areaId → day its "Before you start" chip last rotated
  ritual: { doneOn: DayKey | null; day: DayKey | null; areaIds: Id[] }; // today's chosen areas
  settings: Settings;
}

Area     { id, name, color, icon, keywords: string[], archived, createdAt }
Step     { id, areaId, text, order,              // lower order = earlier
           doneOn: DayKey | null,                // null = open
           origin?: 'leftNote' | 'smaller',      // small tag ("from past you")
           activeFrom?: DayKey }                 // hidden from NEXT until this day
Routine  { id, name, color, days: number[] /* 0–6, all by default */, order, archived, createdAt }
Identity { id, name, areaId, color, iam,
           lists: { thought[], choice[], behavior[], feel[], drop[] },
           photoId: Id | null, onHome: boolean /* max 4 */, order, archived, createdAt }
Ticks    = [boolean, boolean, boolean, boolean]   // Thought, Choice, Behavior, Feeling
Folder   { id, section: 'overview' | 'playbook', name, color, icon,
           kind: 'notes' | 'priorities' | 'cards', order }  // built-in Notes and Priorities can't be deleted
Card     { id, folderId, text,                   // first line = "main line" shown in lists
           identityId: Id | null,                // Overview notes: linked identity (null = General)
           pinAreaIds: Id[] | 'all',             // Playbook: where it appears as "Before you start"
           lastPinnedOn: DayKey | null,          // rotation of the area chip
           lastPlannedOn: DayKey | null,         // rotation of the daily cards (separate, so they don't fight)
           order, createdAt }
DumpItem { id, text, type: 'Task' | 'Idea' | 'Worry' | 'Note' | 'Question', createdAt }
Settings { sound, volume /* 0–1 */, vibration,
           dayStartHour /* default 4 */, streakMinTicks: 1 | 2 | 3 | 4 /* default 1 */,
           dailyCount /* default 3 */, ritualUntilHour /* default 12 */,
           reminders: { morning: 'HH:MM' | null, night: 'HH:MM' | null }, // '08:00' / '21:30'
           autoBackup: boolean /* default true */, lastBackupAt: string | null,
           todoTab: 'areas' | 'dump', streakMode: 'dots' | 'flowers' }
```

Notes on the model:
- **Today ≤ 3, Later and NEXT are derived, not stored.**
  - NEXT is the open, active step (`activeFrom` empty or ≤ today) with the lowest `order`.
  - Today is the open active steps ranked 1–3, plus the steps done today.
  - Later is everything else. Done steps from earlier days are hidden, but kept and counted.
- **Routines get streaks too.** A ticked routine day draws as level 4 (bloom). Days on which the routine isn't active **neither count nor break** the streak.
- **Archive, don't delete,** for areas, identities and routines, because they own history.
  - Archived areas drop out of priorities, the To-do grid and the Home card.
  - Identities whose area is archived show under an "Other" folder.
  - Steps, cards and dump items are really deleted, with an **Undo** toast (5 s, section 5).
- **The 4 tick-tile lines** are `lists.thought[0]`, `choice[0]`, `behavior[0]` and `feel[0]`. They are not stored separately (APP-GUIDE §6c).

### 3.2 First run

`seed.ts` creates the prototype's content:
- 4 areas with their steps and keywords
- 5 identities with their lists
- 5 routines
- 4 Playbook folders with their cards
- the built-in Overview folders (Priorities and Notes)
- the priorities Study › Coding › Gym

There is **no fake history**: streaks start at 0. The 4 Home rings default to the first 4 identities. The seed holds personal text, so the repo is **private**.

### 3.3 Colours

`palette.ts` holds the prototype's 20 colours. `nextColor(state)` returns the first colour not used by any area, identity, routine or folder that isn't archived. When all 20 are taken it repeats, least-used first.

### 3.4 Text limits (one `LIMITS` object, used by the inputs and the edit schema)

| Text | Max chars |
|---|---|
| steps, routines, identity list lines, dump items, priority lines | 100 |
| "I am" sentence | 120 |
| cards and notes (first line shown; may hold more lines) | 280 |
| names (area, identity, folder) | 32 |

- A counter appears in the last 20 characters.
- Typed or pasted text over the limit is cut at the limit, with a toast.
- The AI paste flags long lines for an edit instead of cutting them.
- **Limits are enforced where text enters** (inputs, AI paste, import). They are **not** a reason to reject a saved document on load (section 4.2), so a future change to a limit can never lock old data out.

---

## 4. Storage and safety

### 4.1 Where data lives
IndexedDB database `becoming`, DB version 1, with object stores:
- `doc`: key `'state'` holds the AppState JSON; key `'meta'` holds `{ schemaVersion, savedAt }`.
- `photos`: key = photoId, value = JPEG `Blob`.
- `snapshots`: recovery copies `{ id, at, reason, pinned, state, photoIds }`.
  - **Daily:** the first open of each day; the last 7 are kept.
  - **Before a migration** and **before an import:** the last 5 are kept.
  - **Raw-failure:** the exact document that failed to load. **Pinned**, never evicted automatically.

On Android this lives in the app's private WebView storage. It survives app updates and is removed only by "Clear data" or uninstalling. The app calls `navigator.storage.persist()` on first start and does **not** assume WebView storage can't be evicted. That is why the daily backup file (4.6) exists.

**Pinned forever** (written in `capacitor.config.ts` with a warning comment): `appId`, `server.androidScheme = 'https'`, `server.hostname = 'localhost'`, and the DB name `becoming`. Changing any of these makes old data invisible.

**Photos:** they are stored as **resized JPEG blobs in IndexedDB** (max side 512 px, quality 0.85, about 40–60 KB each), not as files. That gives one storage system and one backup path, and the same code on web, Android and in tests. A blob is deleted only when **no** live state and **no** snapshot refers to it, so going back to any snapshot brings its photos back too.

### 4.2 Load
```
open DB → read doc/state
 ├─ nothing            → seed → save
 ├─ newer schema       → read-only screen "Install the latest app" + Export backup (data untouched)
 ├─ older schema       → snapshot (pre-migration) → migrate → continue below
 └─ parse with the STRUCTURAL schema (types and shapes only, no text limits)
      ├─ ok            → done
      └─ problems      → save the raw document as a PINNED snapshot first
                         → repair.ts: fix field by field (cut long text, drop one broken entry,
                           default a missing setting), keeping everything else
                         → show "We fixed 2 small problems in your data" + details
                         → if the document can't be repaired at all: recovery screen
                           listing the snapshots WITH DATES; adopting one needs a tap;
                           Export raw data is always offered. Nothing is ever wiped automatically.
```

### 4.3 Save
- Every action updates the store, then calls `scheduleSave()`, which is debounced by 250 ms.
- **Single-flight writer:**
  - Only one write runs at a time.
  - If changes arrive during a write, one more write follows.
  - Every write serialises the **latest** state at the moment it starts, so a retry can never save an old copy over a newer one.
- **When it flushes:**
  - right away on `pause` (app to background) and on `visibilitychange` → hidden
  - after important actions (tick, done, import), but **after the reward animation** (`requestIdleCallback` with a 700 ms timeout), so the burst and chime never stutter
- The write is one IndexedDB transaction (`doc/state` + `doc/meta`), opened with `{ durability: 'strict' }`, so "committed" means on disk.
- **If a write fails:**
  - a toast says "Couldn't save. Trying again…"
  - it retries with backoff, and the state stays in memory
  - after 3 failures, a sticky banner offers **Export backup**
- `[⚠ verify on phone, step 3 skeleton]`: tick, then swipe the app away from recents within 1 s → reopen → the tick is there.

### 4.4 Size check
- **Worst case after 3 years:** 20 identities × 1,095 days × about 40 bytes is roughly 0.9 MB of check-ins, plus steps and cards under 0.3 MB.
- **Measured, not assumed:** a test loads the 3-year fixture. Load (parse + structural check) must stay under 300 ms at 4× CPU throttle. Save serialisation must stay under 50 ms.
- If either budget fails, a migration moves check-ins into their own store. That is planned only if needed.

### 4.5 Migrations
- `migrations.ts` exports `MIGRATIONS: Record<number, (doc: unknown) => unknown>`, where `MIGRATIONS[1]` turns v1 into v2 and so on. `migrate(doc)` runs them in order up to `CURRENT_SCHEMA`.
- **The same function** handles loading and importing a backup.
- An IndexedDB `onupgradeneeded` chain is kept only for **object-store** changes, which are rare. Changes to the document's shape never need a DB version bump.
- **Tests:** `tests/fixtures/state-v<N>.json` exists for every version ever released. A test migrates each one to the current version and parses it. A fixture is never deleted.

### 4.6 Backup and restore (built in Slice A, not at the end)

**File format:** `{ app: 'becoming', schemaVersion, exportedAt, appVersion, state, photos: { [id]: dataUrl } }`.

**Daily automatic backup** (default on, switch in Settings):
- On the first open of each day, after Home has drawn, it writes `Documents/Becoming/becoming-YYYY-MM-DD.json` through `Filesystem` (Directory.Documents) and keeps the newest 7.
- The file lives outside the app's private storage, so it **survives an uninstall or a "Clear data"**.
- It is silent. Only a failure shows a toast ("Daily backup couldn't be saved"), and Settings shows the last good one.
- `[⚠ verify on phone, step 3 skeleton]`: writing to `Documents/` under scoped storage on Yash's Android version, with no extra permission, and that the file is still readable after a reinstall. Fallback if it isn't: the Share sheet once a week.

**Manual export:** the same file goes to the Cache directory, then `Share.share({ files })`, so Yash picks Drive, Files or WhatsApp-to-self. On the web it is a download.

**Import** (security-review "Input Validation" applies here):
1. Read the file through `<input type="file">` with **no `accept` filter**, because some Android pickers grey out `.json`. The content is what gets checked. Reject anything over 30 MB before parsing.
2. `JSON.parse` inside try/catch, then check that `app === 'becoming'`.
3. If `schemaVersion` > current → reject ("made by a newer version").
4. Migrate, then validate with Zod's default (`.strip()`, which **drops** unknown keys), plus the text limits from 3.4 (cut with a count, never rejected).
5. Each photo must be a `data:image/jpeg` or `data:image/png` URL under 2 MB. It is decoded, and broken photos are dropped with a count.
6. Show a preview ("4 areas · 5 identities · 212 check-ins · from 3 Dec") and ask **Replace everything?**
7. Take a snapshot of the current data **with its photo ids** (`reason: 'pre-import'`), then replace.

Text from a backup is only ever rendered as React text (never `dangerouslySetInnerHTML`), so a crafted file can't inject markup.

---

## 5. State and actions

- One Zustand store: `{ data: AppState, ui: UiState }`. `ui` holds the nav stack, the open sheet, toasts and transient hold states, and it is **not** saved.
- Actions are thin. For example: `tickIdentity(id, k)` calls `set(s => ({ data: identities.tick(s.data, id, k, today()) }))`, then `scheduleSave('important')`, then `feedback('on')`.
- **Domain functions are pure:** `(state, args, today) => newState`, written with Immer `produce`. Time is always passed in, never read inside, so the tests control the clock.
- **Reading state:**
  - Screens read through `selectors.ts`.
  - Derived lists are memoised, keyed on the input slices, or read with `useShallow`. A new array on every call would re-render every screen on every tick.
  - Nothing writes state during render.
- **Undo is an inverse operation, not a time machine.**
  - A delete returns `{ state, undo }`, where `undo` re-inserts the removed item (and its order position, plus a folder's cards) into **whatever the state is by then**.
  - A tick made inside the 5 seconds survives an Undo.
- **A day changing while the app is open:** `lifecycle.ts` checks the day key on `resume` and every minute while the app is visible. When the day changes, the derived views, the daily plan, the daily snapshot and the daily backup all run again.

---

## 6. Navigation (the zoom stack)

The prototype's layer stack, typed so it can't break the 3-level rule.

```ts
type L2 = { s: 'overview' } | { s: 'identity' } | { s: 'todo' } | { s: 'streaks' } | { s: 'playbook' };
type L3 =
  | { p: 'area'; id: Id } | { p: 'routines' } | { p: 'identity'; id: Id } | { p: 'streak'; id: Id }
  | { p: 'folder'; id: Id } | { p: 'priorities' } | { p: 'notes' };
type Stack = [] | [L2] | [L2, L3];                       // Home is the empty stack
```

**Zoom in: the same look as the prototype, built only on `transform` and `opacity`** (rule 7):
1. On `pointerdown` on a card, render the target page into a hidden layer (`visibility: hidden`, already laid out).
2. On tap:
   - A **ghost** copy of the card (its glow and rounded rectangle) grows with `transform: translate() scale()` from the card's rect to full screen, in 560 ms with `cubic-bezier(.22,1,.36,1)`.
   - The page content fades and rises in over the second half.
   - The layer underneath scales to 0.92 and fades to 0.3.
3. **No blur during animation:** while any layer is moving, the glass folders in the moving layers swap `backdrop-filter` for a pre-mixed solid tint (class `.moving`). Blur comes back when the animation settles.
4. Theme variables (`--a`) are set on the layer only, never on `:root`.

**Zoom out:**
- `pop()` reverses this in 460 ms back into the **same card** (found again by a `data-nav` key if it was re-rendered), then gives it a small bounce.
- Only the card that changed is re-rendered underneath.

**Back paths:**
- The Android back button (`App.addListener('backButton')`) closes, in order: the open sheet, the ritual (= Skip), then the top layer.
- At Home it calls `App.minimizeApp()`.
- The pinch-out (`usePinch`: 2-finger scale below 0.88 on release) and ctrl+wheel on a trackpad both call `pop()`.

**Sheets:**
- Edit identity, edit card, Dump it, Sort it, Too big?, settings, new area and the like all live in a single `<Sheet>` host above the stack, never a 4th level.
- One sheet at a time.
- Focus moves into the sheet, is trapped there, and returns to the opener when it closes.

**Reduced motion:** `prefers-reduced-motion` swaps the zoom for a 150 ms fade and turns off bursts and pop-ins.

**If it looks different:** the ghost method is checked against the prototype's video side by side at the end of Slice A. If the feel differs, clip-path is allowed back **only** if it meets the frame budget (section 9).

---

## 7. Sound and haptics

- **`sound.ts`** is a direct port of the prototype kit:
  - one shared `AudioContext`, a master gain, a feedback-delay echo through a lowpass, and a compressor
  - `note()` mixes a sine with overtones; `S.tap/open/close/on/off/done`; `swell()` for holds; `fx()` snaps to the C pentatonic scale
  - the master gain = `settings.volume`
- **Waking the audio:** the context is created on the first `pointerdown`, not inside the first tap's animation. It is **resumed** (`ctx.resume()`) on the app's `resume` event and on the first tap after it, because Android suspends it when the app goes to the background.
- `feedback(moment)` is the only API screens use. It maps each moment to a sound plus a haptic pattern (the table in APP-GUIDE §10), and checks `settings.sound` and `settings.vibration`.
- **Haptics port:**
  - Native uses `Haptics.impact({ style: Light | Medium })`. Patterns (double or triple pulse, the hold ticks) are short scheduled impact sequences that are cancelled if a hold ends early.
  - The web version uses `navigator.vibrate`.
  - The test fake records the calls.
- `[⚠ verify on phone]`: how the Light and Medium impacts feel, and the delay of Web Audio in the WebView. Tuned in `feedback.ts` only.

---

## 8. Features: how each one works

### 8.1 To-do (domain: `areas.ts`, `routines.ts`, `dump.ts`)
- **Hold to mark done** (`useHold`, 650 ms): sets `doneOn = today`. The NEXT step moves up, followed by a burst, the `done` feedback and the "Done. One more vote…" toast.
- **Too big? Make it smaller:** inserts a step with `origin: 'smaller'` and an `order` just before the current NEXT. It becomes NEXT right away, and the big step comes after it.
- **Leave a next step:**
  - Inserts a step at the top of the area, with `origin: 'leftNote'` and `activeFrom = tomorrow`.
  - It stays out of NEXT for the rest of today, then becomes NEXT tomorrow with a small "from past you" tag.
  - Several notes keep the order you wrote them in.
- **Priority order:** areas are sorted by rank, unranked areas come last, and archived areas are hidden.
- **Home To-do card:** it shows the NEXT of the first area picked in today's ritual. Without a ritual pick, it shows priority #1.
- **Routines:** each routine is ticked per day (`routineLog`). The list shows only the routines active today, and it resets by itself because ticks are stored per day.
- **Brain dump:** add an item with a type, then **Sort it** one item at a time. The choices are:
  - an area's Later (the item becomes the last step there)
  - Notes
  - Bin
  - Keep

  `suggestArea(text, areas)` offers a one-tap "Move to Study?" when a whole word of the item matches an area keyword (case-insensitive). Keywords are editable in the area's edit sheet.

### 8.2 Identity and Streaks (domain: `identities.ts`, `streaks.ts`)
- **Ticks:** holding a tile toggles `checkins[id][today][k]`.
- **The streak maths** (all pure, all tested):
  - `levelOf(ticks)` = the number of true ticks (0–4).
  - A day **counts** when its level ≥ `streakMinTicks`.
  - **Current streak:** the run of counting days ending today. If today doesn't count yet, the run ends yesterday, so the morning never shows 0.
  - **Best:** the longest run ever. **Blooms:** days at level 4. **"of last 31":** the counting days in the last 31. **Per-tick counts:** the bars on the big streak page.
  - **Routines:** the functions get an active-day filter. Days outside the routine's `days` are skipped, so they neither count nor break the run.
- **Changing the streak rule** in Settings shows a preview before saving ("Strong Body: 40 → 31 days"), so progress never vanishes without warning.
- **Edge cases tested:**
  - no data; today only; a 1-day gap
  - a month boundary; a year boundary; a daylight-saving change
  - a 1 am tick with a 4 am day start
  - an identity created mid-month (earlier days don't count as slipped)
  - a routine that's off on Sundays
- **Home "Day N"** = the highest current streak among the Home identities.
- **Photo:**
  - The file input → `createImageBitmap` → a canvas resized to max 512 px → JPEG blob → the `photos` store.
  - If decoding fails (HEIC from some phones) → toast "Couldn't read that photo. Try another one.", and nothing else changes.
  - It is shown through a cached object URL, revoked when the photo changes.
- **AI prompt:**
  - **Copy prompt** fills in the area and identity, and `clipboard.write` copies the prompt from `prompts/identity-prompt.md`.
  - **Paste from AI** opens a sheet with a textarea. `aiParse.ts` (a port of `prompts/parse_check.py`) handles both the clean and the messy formats.
  - Each line has a tick box, and only the ticked lines are added. Long lines are flagged for an edit.

### 8.3 Overview and Playbook (domain: `overview.ts`, `playbook.ts`)
- **Priorities:** move up, edit the line, remove, add from the remaining areas.
- **Notes and own folders:** Card CRUD with an identity link. Own folders can be renamed, recoloured or deleted. Deleting a folder with cards asks first, and Undo brings back the folder and its cards.
- **Playbook folders:** the 4 seeded ones plus **New folder**.
- **Before you start:**
  - The area page shows one card pinned to this area (or to all areas).
  - The chip rotates **at most once per day per area**: the first time the area opens that day, an **action** picks the card with the oldest `lastPinnedOn` and records `pinSeen[areaId] = today`.
  - Opening the area again that day shows the same card. Nothing is written during render.
- **Daily plan (today's 3):**
  - On the first open of a day, `planDays(state, today, 7)` fills `dailyPlan` up to 7 days ahead. For each new day it picks `dailyCount` Playbook cards with the oldest `lastPlannedOn` (never-planned first), then stamps them.
  - Days already planned are **kept** (cards deleted since are dropped from them), so the app and the notifications always show the same cards.
  - They appear on the Home Playbook card and in the morning ritual.

### 8.4 Morning ritual (`screens/ritual/`, domain `ritual.ts`)
- **When it opens on its own:** on the first open of a day, only **before `ritualUntilHour` (12:00)**, and only if `ritual.doneOn` ≠ today. Opening from the night reminder never triggers it. A small "Morning" entry in the Home menu opens it by hand.
- It is full-screen **above Home** and counts as level 1, not a new level.
- **The 4 steps:**
  1. your Home identities' "I am" lines
  2. today's 3 cards
  3. tap the areas you'll work in today, saved in `ritual.areaIds` for today
  4. your first move: the NEXT of the first picked area → **Start** sets `doneOn` and lands on Home
- There is a **Skip** button on every step, and back = Skip.
- **What the area pick changes:** the Home To-do card shows the picked area's NEXT for the rest of the day (8.1), and the picked areas sort first in To-do for that day.
- It is built in Slice D because it needs the daily plan.

### 8.5 Reminders (`platform/notify.ts`)
- **Permissions:**
  - Asked the first time a reminder is switched on (Android 13's `POST_NOTIFICATIONS`).
  - **If you refuse:** the switch stays off, and a line says "Notifications are blocked for Becoming" with an **Open Android settings** button.
  - Inexact `allowWhileIdle` timing is used, so no exact-alarm permission is needed.
- **Morning reminder** (default 08:00):
  - It shows the main line of that day's first planned card, read from `dailyPlan`.
  - Every open and resume cancels and re-creates notifications 1–7, using stable ids (`1000 + dayOffset`).
  - A day past the plan falls back to "Who are you being today?".
- **Night reminder** (default 21:30): "4 ticks tonight?". A repeating daily notification (id 2000).
- **Tapping a notification:** the morning one opens the ritual (only within its time window, otherwise Home). The night one opens Identity.
- Both reminders can be changed or turned off in Settings.

### 8.6 Settings (sheet from the Home menu button)
Settings has:
- sound, volume, vibration
- the reminder times
- the day start hour, the ritual time window, the streak rule (with a preview) and the number of daily cards
- the Home identities (pick up to 4)
- the daily auto-backup switch and its last date; Back up now; Restore from backup
- the app version

---

## 9. Testing strategy

| Level | What | Tool | Where it runs |
|---|---|---|---|
| Unit | every `domain/*` function, migrations, repair, backup validation, the AI parser, dates, undo, the daily plan | Vitest | local + CI |
| Persistence | load / repair / pinned raw snapshot / single-flight save / stale-write ordering / flush on pause / daily snapshot + auto-backup / photo blob kept while a snapshot refers to it | Vitest + `fake-indexeddb` + platform fakes | local + CI |
| Component | each screen's behaviour (tap, hold, sheet, edit, delete + undo after a tick), with an axe check in each test file | Vitest + Testing Library (`getByRole` first, `userEvent`) + vitest-axe | local + CI |
| E2E | at 390×844 with touch: finish a NEXT step; 4 ticks → the streak updates; brain dump → Sort it; edit an identity; add a priority; **reload keeps data**; export → import round-trip; leave-a-next-step shows up tomorrow (clock moved) | Playwright on `vite preview` | local + CI |
| Frame budget | the zoom in/out, hold-done and tick bursts at 4× CPU throttle: median ≤ 16.7 ms, worst ≤ 33 ms, no long tasks (motion-and-sound.md script) | Playwright + CDP, `tests/perf/` | local, at the end of each slice and before release (not a CI gate: too noisy on runners) |
| Native | the skeleton APK (step 3) and every release APK: signed with the release key, `apksigner verify` + fingerprint check; on the phone: plugins work under the final CSP, a tick survives a swipe-away, the backup file is written, an update keeps data | CI + Yash's phone | step 3, then every release |

- **Test-first:** every task in the build plan names its test, and the test is written and seen failing before the code (superpowers TDD).
- **Platform fakes:** `platform/index.ts` picks native, web or fake. Tests use the fakes and check the calls (for example "re-scheduled notifications 1001–1007 with the planned card text").
- **Visual check:** for each slice, Playwright screenshots of each screen sit next to the prototype's on a contact sheet, reviewed by eye.
- **Coverage goal:** `domain/`, `store/persist.ts` and `store/selectors.ts` ≥ 90 % lines. Screens are judged by behaviour tests, not by the number.

---

## 10. Build, CI and release

**Order changed after review:** the signing key, the private repo and a first "walking skeleton" APK all come in **step 3**, not step 12. The reason: Android installs an update only over an app signed with the same key. A test APK signed with a temporary key would force an uninstall later, which deletes data. Yash approved this on 2026-12-06. Each push still asks first.

- **Repo:** private, on `yashj-23`. Created and pushed with `gh` and `git` directly (not a connector).
- **Scripts:** `dev`, `build`, `preview`, `test`, `test:e2e`, `test:perf`, `lint`, `typecheck`, `cap:sync`.
- **`ci.yml`** (every push and PR):
  - `npm ci` → `lint` → `typecheck` → `test` → `build` → Playwright e2e (Chromium) → upload the report on failure
  - a second job, `android`, on pushes to main: `cap sync` → `assembleRelease` signed with the **release key** → upload the APK as a build artifact. So every main build installs over the last one without an uninstall.
- **`release.yml`** (tag `v*`):
  1. the same checks and the same signed build
  2. `apksigner verify --print-certs`, checking that the certificate's SHA-256 matches the pinned fingerprint (it catches a wrong key before anything ships)
  3. upload `becoming-<version>.apk` to a GitHub Release
- **Debug builds** (only if one is ever needed) use `applicationIdSuffix ".debug"` and the label "Becoming Dev", so they install **next to** the real app and can never replace it.
- **Versions:** `versionName` = the package.json semver; `versionCode` = `major*10000 + minor*100 + patch`, so it always goes up.
- **Signing key** (step 3):
  - It is made **once** on the Mac with `openssl` as PKCS12, with `-days 10000` and the **key password the same as the store password** (PKCS12 needs that).
  - Before it is stored, `apksigner` in the CI skeleton run proves it can read it.
  - The secrets are `KEYSTORE_B64`, `KEYSTORE_PASSWORD` and `KEY_ALIAS`.
  - **Yash keeps a copy** in his password manager or Drive. If the key is lost, an update can't install over the app, and data can only come back through a backup file.
- **App id:** `com.yashj.becoming`. It is final once the first APK is installed.
- **Walking skeleton** (end of step 3): an almost empty app with the final CSP and config.
  - **It calls:** haptics, one test notification, a write to `Documents/Becoming`, share, clipboard, and an IndexedDB write + reload.
  - **On the phone, Yash checks:** it installs, each call works, a tick survives a swipe-away, and the next CI build installs over it.
  - This finds every native problem in week 1 instead of at the end.
- **Debugging CI-only failures:** read the logs with `gh run view --log-failed`. Use systematic-debugging (root cause first), because each Android CI run costs about 6–10 minutes.
- **Android developer verification:**
  - Google announced that sideloaded APKs will need a registered developer and package name (regional start Sept 2026, global 2027). `adb install` is exempt.
  - `[⚠ verify before the first release]`: whether it applies in Yash's country yet, and the free hobbyist registration.
  - Logged as a TODO with the package name and certificate fingerprint ready.

---

## 11. Security and privacy

- **CSP** in `index.html`:
  - `default-src 'self'`
  - `script-src 'self'`
  - `img-src 'self' blob: data:`
  - `media-src 'self' blob:`
  - `style-src 'self' 'unsafe-inline'` (CSS variables are set inline)
  - `connect-src 'self'`
  - no remote origins
  - **Proven on the phone by the step 3 skeleton**, because Capacitor injects its bridge script and Playwright never runs the native shell.
- No `dangerouslySetInnerHTML`. Icons are inline SVG components. Fonts are bundled locally.
- **Android permissions:** `POST_NOTIFICATIONS`, `VIBRATE`, and Capacitor's defaults. `INTERNET` stays (the local server needs it), and the CSP blocks remote calls.
- **The repo is private,** because the seed holds personal text. Nothing personal goes in Actions logs.
- `android:allowBackup="true"` stays on, but it is **not** counted as a safety net (it runs about once a day, only when charging on Wi-Fi, and isn't checked). The daily backup file is the safety net.

---

## 12. Traceability: every APP-GUIDE feature → code → slice

| APP-GUIDE | Feature | Domain / module | Screen | Slice |
|---|---|---|---|---|
| §2 | 3 levels, zoom in/out, pinch, back | nav/Stack, routes | all | A |
| §3, §10, §10b | elements, sound, vibration, motion, colours | ui/*, feedback/*, palette | all | A (+ polish in step 9) |
| §13 | local data, repair, snapshots, **daily auto-backup, export, import** | persist, backup, migrations, repair | settings, recovery | **A** |
| §4 | Home: 5 page-cards, Identity rings + Day N, FAB → Dump it | streaks, areas, playbook | home | A shell, filled in B–D |
| §4b | Overview: Priorities, Notes, own folders, Add | overview | overview | D |
| §5a | Areas ⇄ Brain dump switch, New area | areas, dump | todo | B |
| §5b | Area page: hero, Before you start, NEXT + hold, Too big?, Today ≤ 3, Later, leave a next step | areas, playbook | todo/Area | B (chip rotation in D) |
| §5c | Routines + daily reset + active days | routines | todo/Routines | B |
| §5d | Brain dump, types, Sort it, keyword suggestion | dump | todo | B |
| §6 | Identity folders, page, photo ring, ticks, edit sheet, new identity, AI copy/paste | identities, aiParse | identity | C (AI paste in E) |
| §7, §8 | Streak grids, Dots/Flowers, Check in, big streak page, growth stages | streaks | streaks | C |
| §9 | Playbook folders, cards, pins, new folder, daily plan | playbook | playbook | D |
| §11 | Morning ritual + today's areas | ritual, playbook, areas | ritual | D |
| §12 | Self-sorting (area ownership, keywords, auto order, priorities, playbook timing) | areas, dump, overview, playbook | various | B, D |
| §14 | Reminders, settings | notify, settings | settings | E |

Nothing in APP-GUIDE is left without a home. The **parked** items from DESIGN v2 stay parked: focus timer, laptop version, weekly review, widget and sync.

---

## 13. Defaults I chose (they were open questions; each is a setting or a one-line change)

| Question | Default | Source |
|---|---|---|
| Streak rule | 1 tick keeps the streak alive (a setting from 1 to 4, with a preview) | DESIGN v2: "a weak day still counts" |
| Reminders | yes, morning 08:00 and night 21:30, both editable or off | DESIGN v2 "Reminders" |
| Routines get streaks? | yes (ticked = bloom; days off don't break it) | APP-GUIDE §7a already shows them |
| Playbook cards per day | 3 (a setting) | APP-BRIEF §2 |
| Home Identity card | the 4 identities you pick (default: the first 4) | the Home design (4 rings) |
| Auto-sorting (§12) | **suggestions only** (one tap to accept), never moved without asking | safest reading of §12 |
| Day boundary | the day starts at 4 am | ADHD late nights (my call) |
| Morning ritual | opens by itself only before 12:00 | review finding |
| Daily auto-backup | on, keeps 7 files | Yash, 2026-12-06 |

---

## 14. Risks

| Risk | Impact | What I do about it |
|---|---|---|
| The signing key is lost | updates can't install | Yash backs it up at creation; the daily backup file means data still survives a reinstall |
| The WebView origin or app id changes | data looks "gone" | pinned in config with a warning comment; the cert fingerprint is checked in CI |
| A bad migration or a damaged document | data damaged | pinned raw copy, field-by-field repair, daily snapshots, fixtures for every version |
| Data deleted by an uninstall or "Clear data" | everything gone | the daily backup file in `Documents/Becoming` |
| The zoom stutters on a mid-range phone | feels cheap | transform/opacity only, no blur while moving, the frame budget measured each slice |
| Native-only failures found late | lost days | the walking-skeleton APK on the phone in step 3; the android CI job on every main push |
| Notifications don't fire after a reboot or in Doze | missed reminders | re-scheduled on every open; inexact `allowWhileIdle`; checked on the phone `[⚠ verify]` |
| Android developer verification reaches Yash's country | sideloaded updates blocked | a TODO before the first release; `adb install` as the fallback |
| Scope creep | the build never ends | the parked list; everything new goes to APP-BRIEF first |

---

## 15. Done check for this document

- [x] Every APP-GUIDE feature maps to a module, data and a slice (section 12).
- [x] The data model, storage, migrations, backup, navigation, sound and haptics, plugins, tests and CI are described.
- [x] Open questions are resolved as defaults (section 13), for Yash to veto.
- [x] Reviewed by plan-eng-review and an independent reviewer; fixes applied (report below).

---

## Eng review: findings and dispositions (2026-12-06)

Target: docs/TECH-DESIGN.md v1. Scope Challenge: about 40 proposed files across 7 modules. The arrangement (domain / store / platform / feedback / nav / ui / screens) is already the smallest that keeps the feature list. **Scope accepted as-is.**

**Architecture (8)**
1. [CRITICAL] (9/10) §5 v1: "Undo keeps the previous `data` for 5 s". A tick made within those 5 s would be erased → Undo is now an inverse operation. *Accepted.*
2. [CRITICAL] (9/10) §6 v1 animated `clip-path`, with `backdrop-filter` under a scaling layer. This breaks motion-and-sound.md rule 1 → ghost transform zoom, no blur while moving, pre-render on pointerdown. *Accepted.*
3. [CRITICAL] (9/10, outside voice) §10 v1 made the key at step 12. Test APKs signed with another key would force an uninstall and lose data → key, private repo and skeleton APK moved to step 3. *Accepted by Yash.*
4. [INFO] (8/10) §4.3: a retry could write stale state → single-flight latest-state writer. *Accepted.*
5. [INFO] (8/10, outside voice) §4.2: one over-limit field would drop the whole document back to an old snapshot → structural load + field repair + a pinned raw copy + snapshots adopted only with a tap. *Accepted.*
6. [INFO] (8/10, outside voice) Backup came only in Slice E and was manual only → daily auto-backup file + export/import moved to Slice A. *Accepted by Yash.*
7. [INFO] (7/10) §8.3/8.5: future notifications and the in-app pick could disagree → a stored 7-day `dailyPlan`. *Accepted.*
8. [INFO] (7/10, outside voice) Snapshots existed only before migrations and imports; the pre-import snapshot lost photos → daily snapshots, and photo blobs are kept while any snapshot refers to them. *Accepted.*

**Design-twice:** the shapes compared were the single document and per-entity stores (3.1). The document was picked: two calls hide all of storage. Red flag 8 (a hand-synced list) was found in `types.ts` vs `schema.ts` → the types are now derived with `z.infer`. *Accepted.*

**Code quality (9)**
1. The `.json` accept filter → removed.
2. HEIC decode failure → a toast.
3. Notification permission refused → explained, with an Android settings button.
4. The Zod strict/strip mix-up → strip.
5. Archived areas in priorities and identity folders → filtered, with an "Other" group.
6. `ritualDoneOn` moved out of settings.
7. Leave-a-next-step became NEXT immediately → `activeFrom`.
8. The ritual area pick did nothing → it drives the Home card and the To-do order.
9. The "Before you start" chip was stamped during render and fought with the daily 3 → stamped once a day in an action, with a separate `lastPlannedOn`.

*All accepted.*

**Tests:** gaps added to section 9: Undo after a tick; stale-write ordering; flush on pause; the daily plan matching notifications; the ritual time window; import with an odd file type; photo decode failure; day rollover; a routine's days off; archived areas; a 3-year load budget; leave-a-next-step tomorrow. The coverage diagram is in `.skill-plan/eng-review-notes.md`.

**Performance (5)**
1. Zustand selectors and `useShallow`.
2. The frame budget script.
3. The 3-year load and save budgets.
4. The important-action flush delayed until after the reward animation.
5. `durability: 'strict'`.

*All accepted.*

**Outside voice** (a Claude subagent; Codex isn't installed): 18 findings, all accepted, and 3 of them asked to Yash. Also folded in: routine streaks honour days off; a preview before changing the streak rule; AudioContext resume; the openssl PKCS12 settings; a private repo for the personal seed; Android developer verification logged as a risk and a TODO.

**Not in scope:** sync, widget, laptop version, focus timer and weekly review (parked in DESIGN v2). Multi-tab editing on the web build (Android has one instance; the web is only for tests).

**Failure modes:** every path above has a handling plan and a test row. Critical gaps (no test + no handling + silent): **0** after the fixes.

## GSTACK REVIEW REPORT

| Review | Trigger | Why | Runs | Status | Findings |
|--------|---------|-----|------|--------|----------|
| CEO Review | `/plan-ceo-review` | Scope & strategy | 0 | — | — |
| Outside Review | Claude subagent (native fallback; Codex not installed) | Independent 2nd opinion | 1 | unavailable (in-host fallback completed) | 18 findings, 18 accepted |
| Eng Review | `/plan-eng-review` | Architecture & tests (required) | 1 | issues_open → all resolved in v2 | 22 issues, 0 critical gaps |
| Design Review | `/plan-design-review` | UI/UX gaps | 0 | — | — |
| DX Review | `/plan-devex-review` | Developer experience gaps | 0 | — | — |

- **OUTSIDE COVERAGE:** Codex not installed; a native Claude subagent reviewed it (in-host). It does not count as cross-model coverage.
- **VERDICT:** ENG REVIEW done; every finding accepted and applied in v2. The design was already signed off through 2 prototypes, so no design review is needed. Ready for step 2 (implementation plan).

NO UNRESOLVED DECISIONS
