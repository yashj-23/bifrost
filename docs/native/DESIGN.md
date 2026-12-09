# Bifrost native: feature inventory and design

Version 1 · 2026-12-10 · step 1 of `.skill-plan/native-plan.md` · status: **approved by Yash 2026-12-10 (cuts and the 3 decisions in §2, as recommended)**

**What this is.** Bifrost web v0.7.3 (React + Capacitor) rebuilt as a native Android app in Kotlin + Jetpack Compose.

**Sources it builds on.** It keeps the web app's rules and data. It takes the look and zoom from the approved
native test app (`native/`, v4, 2026-12-10).

**Which document wins:**
- The *what* is still [APP-GUIDE.md](../APP-GUIDE.md), [APP-BRIEF.md](../APP-BRIEF.md) and the web app's
  behaviour.
- The web *how* is [TECH-DESIGN.md](../TECH-DESIGN.md).
- This file replaces TECH-DESIGN only where native is different. Where they disagree on native matters, this file
  wins.

---

## 0. Rules this app must never break

1. **Data never gets lost.**
   - Saves are atomic: a write either completes or leaves the old file.
   - There is a daily backup outside the app.
   - Every risky change (migration, restore, broken load) keeps a copy first.
2. **No network.** The app has no INTERNET permission at all.
3. **One clear path.** Home → section → page. Pages that go deeper are only folders inside folders (as in v0.7.0).
   Everything else opens as a sheet.
4. **Rules are pure and tested.**
   - Every rule (NEXT, Today ≤ 3, streaks, routines, the daily plan, undo) is a pure Kotlin function:
     `(state, args, today) -> state`.
   - Each is ported **with the web test cases, case for case**, before the screen that uses it.
5. **Smooth on the M13.** These rules come from `docs/perf/m13.md` and are checked with the phone probe:
   - Every screen and card is a cached GPU layer.
   - Animations only move, scale, fade or clip finished layers.
   - There is no live blur of a whole page.
   - Nothing inside a cached layer moves during an animation. (A card "settle" re-rendered all of Home.)
6. **Small and boring.** No dependency without a clear job:
   - No DI framework, Room, navigation library or Material UI kit.
   - One module, plain classes.

---

## 1. Feature inventory (everything in web v0.7.3)

Status: **Port** = in v1 · **Cut** = stays out (already removed from the web app, or web-only) · **Later** =
after v1, only if Yash still wants it.

### 1.1 Home
| Feature | Status |
|---|---|
| 5 page-cards with glow + light pool: Overview, Identity, To-do, Streaks, Playbook | Port (native look) |
| Date line and "Bifrost" title | Port |
| Identity card: rings with photos, "Day N" (highest current streak) | Port |
| Identity row: every live identity, Home ones first, exactly 4 per page, swipe by 4 with snap + edge fade | Port |
| To-do card: NEXT of priority #1 (bigger text) + every area with progress, swipe by 4 | Port |
| Streaks card: 4 mini grids + "N of last 35 days" | Port |
| Playbook card: today's card ("Today's reminder"), or "Add your first card" | Port |
| Quick capture button (tap = Dump it sheet, hold = Settings) | Port |
| App-open intro: "Bifrost" big under a rainbow arc, flies to the title, cards rise; tap skips | Port |

### 1.2 Navigation and motion
| Feature | Status |
|---|---|
| Zoom in/out from the card (native v4: 600/480 ms, 3-light bloom, landing ring) | Port (from `native/`) |
| Android back = close sheet → go up one level; at Home, leave the app | Port |
| Pinch out to go back (page shrinks with the fingers, closes past 0.88) | Port |
| Ctrl + trackpad wheel to go back | Cut (web only) |
| Reduced motion: if Android's "Remove animations" is on, a 150 ms fade instead of the zoom | Port |
| One sheet at a time, slides up above the stack | Port |
| Toasts with Undo (5 s) | Port |
| Hints that fade after ~3.5 s | Port |

### 1.3 Overview
| Feature | Status |
|---|---|
| Section: Priorities and Notes folders + own folders; Add → New folder / New note | Port |
| Priorities page: frosted rows over each area's glow, #1 big, tap to remove, add from the remaining areas, move up | Port |
| Notes page: write on top, tap a note to edit or delete (Undo) | Port |
| Note linked to an identity | Cut (cut in Slice D) |

### 1.4 Identity
| Feature | Status |
|---|---|
| Section: one folder per area, plus "Other" for archived areas; New identity | Port |
| New identity sheet: name, colour, folder (or a new folder, which becomes an area in To-do) | Port |
| Identity page: photo ring (add / remove with Undo), "I am" line, 4 hold tiles (Thought, Choice, Behavior, Feeling) | Port |
| Double-tap a tile to read its whole list (+N badge) | Port |
| Flower calendar for the month: grey flowers on empty days, faint before the start date or on a day off, dates shown | Port |
| "All 4 ticks. Today is a full flower." + burst | Port |
| Other identities in this area (switch between them) | Port |
| Edit sheet: name, the 5 lists, Show on Home (max 4), archive | Port |
| Photo: pick → shrink to 512 px JPEG; unreadable photo → toast | Port |
| Copy prompt / Paste from AI | Later |

### 1.5 To-do
| Feature | Status |
|---|---|
| Section: Areas grid (priority order) + Routines folder; tab to Brain dump | Port |
| Area page: hero glow, NEXT card, **Hold to mark done** (650 ms), burst + "Done. One more vote…" | Port |
| Today · max 3 and Later lists, step rows press, long-press a step → edit/delete (Undo) | Port |
| Add a step; "Leave a next step for future you" (shows from tomorrow, "from past you" tag) | Port |
| Edit area (name, colour, keywords), archive area | Port |
| New area | Port |
| Area hero → its identity | Port |
| Routines page: today's routines, tick, add/edit (name, colour, days), archive | Port |
| Brain dump: add with a type, Sort it one at a time (area / Notes / Bin / Keep), "Move to Study?" keyword suggestion | Port |
| Too big? Make it smaller | Cut (removed in v0.5.0) |
| "Before you start" pinned card + area chip | Cut (cut in Slice D) |

### 1.6 Streaks
| Feature | Status |
|---|---|
| Section: grids for identities and routines, Dots / Flowers switch, Check in, "Day off" | Port |
| Big streak page: big grid (tap a day), "How a day grows", "Which ticks you kept" bars, Edit (identity or routine sheet) | Port |
| Streak maths: current, best, blooms, of last 31/35, per-tick counts; routine days off neither count nor break | Port |
| Streak rule (1–4 ticks) with a preview before saving | Port |

### 1.7 Playbook
| Feature | Status |
|---|---|
| Section: folders; New folder | Port |
| Folders inside folders, any depth; delete takes the whole tree (Undo) | Port |
| Long-press a folder: New folder inside / Play cards / Edit (rename, recolour, delete) | Port |
| Cards page: write on top, tap a card to edit/delete (Undo); a folder holding only folders hides the card box | Port |
| Play cards: one at a time, full screen, swipe, back closes | Port |
| 7-day card plan (oldest-seen first), today's card on Home | Port |

### 1.8 Settings, safety, feel
| Feature | Status |
|---|---|
| Settings: sound, volume, vibration, streak rule, daily backup switch + last date, Back up now (share), Restore from backup, version | Port |
| Restore: checks the file, shows a preview, "Replace everything?", keeps a copy first | Port |
| **Restore accepts web Bifrost backups** (same file format), so test data can come across | Port (free) |
| Load safety: newer-version screen, repair with "We fixed N small problems", recovery screen listing saved copies, export raw data | Port |
| Save failed: retry with backoff, then a banner offering Export | Port |
| Daily snapshots (7), before migration/restore (5), unreadable copy kept forever | Port |
| Sounds (the pentatonic kit) and haptics per moment (APP-GUIDE §10) | Port |
| Day changes while the app is open (checked on resume and every minute) | Port |
| Morning and night reminders | Later |
| Settings for day start hour, daily card count, ritual time | Cut (fixed at 4 am, 3 cards; no ritual) |
| Morning ritual | Cut (removed in v0.7.0) |
| Fonts: Geist (text), Doto (numbers), bundled | Port |

Totals: **56 rows port** (some rows hold several small features), 6 stay cut, 2 are later.

---

## 2. Decisions for Yash (recommendation first)

1. **Big text (the OnePlus problem).**
   - Recommendation: follow the phone's font size, but cap it at **1.15×**. Text grows a little for people who need it,
     but never breaks the layout.
   - Option: ignore the phone's font size completely.
2. **Reminders and AI paste.**
   - Recommendation: **later**, after v1. They were never built in the web app either, and "keep it simple" says
     finish what exists first.
3. **Name while building.**
   - Recommendation: **"Bifrost Next"** (`com.yashj.bifrost.next`). It installs next to your current Bifrost, so you
     can compare.
   - At v1.0.0 it becomes `com.yashj.bifrost` and replaces the web app as an update. The web app's data stays
     behind; restore a web backup to bring it across.

---

## 3. How it is built

### 3.1 Project
- `native/` becomes the app: one Gradle module `app`, Kotlin 2.5, Compose (foundation + animation, no Material).
- Settings: minSdk 31 (live blur needs Android 12+; the M13 runs 14), target/compile 37.
- Release: minified and AOT-friendly (baseline profile).

### 3.2 Code layout (one module, plain packages)
```
domain/   data classes (AppState and its parts), pure rules, ported tests: dates, areas, routines, dump,
          identities, streaks, overview, folders, playbook, palette, undo, limits, migrations, repair, seed
data/     DocStore (load/save interface) + FileDocStore, PhotoStore, Snapshots, Backups (export/daily/restore)
app/      AppStore: one StateFlow<AppState> + UI state (stack, sheet, toasts); actions call domain, then save
ui/       look (glow card, glass folder, frost, sheet, toast, hold button, burst, grids, flower calendar)
nav/      the zoom stack from native/ (Level, Geo, bloom, landing ring), back + pinch
screens/  home, overview, identity, todo, streaks, playbook, settings, recovery, player
feel/     sounds + haptics
```
- From the android-clean-architecture sections, we take three things:
  - plain data classes for the model
  - the storage interface in `data/`, with a fake in tests
  - a sealed result type for load outcomes
- We skip use-case classes, multiple modules and DI: too much for a one-person app.

### 3.3 Data
- **The same document as web schema v2**, with the same field names:
  - Kotlin `@Serializable` data classes, read and written as JSON with kotlinx.serialization (unknown keys ignored).
  - So a web backup restores straight in, and native backups use the same format.
  - Unused fields (`ritual`, `pinSeen`, `pinAreaIds`, `identityId`, …) are kept so files round-trip.
- **Why a JSON file and not Room:** all the data is loaded at once and is small (~1 MB after 3 years). The web
  design made the same choice (TECH-DESIGN §3.1).
- **Files:**
  - `files/state.json`, written atomically (`AtomicFile`: write a temp file, then rename)
  - `files/photos/<id>.jpg`
  - `files/snapshots/<id>.json`
- **Save:**
  - Debounced 250 ms, single-flight: one write at a time, and each write saves the latest state.
  - It flushes right away when the app goes to the background, and after important actions once the reward
    animation is done.
- **Load** returns `Loaded | Seeded | Repaired(n) | Newer | Broken`. Each outcome leads to the matching screen
  (TECH-DESIGN §4.2).
- **Daily backup:** `Documents/Bifrost/bifrost-YYYY-MM-DD.json` through MediaStore, keeping the newest 7.
  - It survives uninstall.
  - ⚠ Check on the M13 that a reinstalled app can read it back. Fallback: Share once a week.
- **Restore:** the system file picker (any file type). The same checks as web §4.6: size, app name, version,
  migrate, limits, photos, preview, then a copy before replacing.

### 3.4 State
- **One `AppStore`**, created in `Application`:
  - It holds `StateFlow<AppState>` and the UI state.
  - Actions are one line each: `act { identities.toggleTick(it, id, k, today) }`, then save, then feedback.
- **Screens read slices** with `collectAsState` plus `remember`ed derived lists, so a tick never recomposes
  unrelated screens.
- **Undo** returns an inverse operation, as on the web (TECH-DESIGN §5).
- **Time is passed in**, never read inside the rules, so tests control the clock. Days run in the phone's time
  zone, starting at 4 am.

### 3.5 Navigation
- **The stack is typed:** `Home`, `Section(s)`, `Page(p, id)`, plus nested `Folder(id)` pages.
- **Each level is a `Level`** from `native/`: the zoom clip, the ghost snapshot, the sink of the level below, the
  bloom and the landing ring.
- **Back:** a `BackHandler` closes the sheet first, then the top level.
- **Pinch:** two fingers drive the top level's progress live, and letting go past 0.88 closes it.

### 3.6 Look
- **The tokens:**
  - colours, glow cards, pools, frost (live `Modifier.blur` of the papers + white sheen), tab, radii
  - all copied from the test app and `docs/DESIGN.md`
- **Every card and screen is wrapped in `cached()`.** Shadows sit outside the cached layer.
- **Font scale is capped** per decision 1.

### 3.7 Sound and haptics
- **Sounds:**
  - The web kit makes notes live with Web Audio (sine + overtones, echo, compressor).
  - Natively, the same maths renders each note and moment to short WAV clips once at first start (cached in
    `files/sounds`), played with `SoundPool` for low delay.
  - Volume = the setting.
- **Haptics:** `VibrationEffect` patterns per moment (APP-GUIDE §10), cancelled if a hold ends early.

### 3.8 Testing
- **Domain:**
  - JUnit + kotlin.test, one test file per web test file, the same cases.
  - It includes the London-time and DST date cases and the 3-year size fixture: load under 300 ms, save under 50 ms
    on the M13.
- **Data:** a fake `DocStore`, round-trip tests, migration fixtures (`state-v1.json`, `state-v2.json` from the web
  repo), web backup → native restore.
- **Screens:** Compose UI tests for the main flows (tick, hold done, add/undo, restore).
- **Phone:** the frame probe from `native/` (`--ei demo N`), extended to every section. Targets per move: closes
  under 15 ms lost, opens under 120 ms.

### 3.9 Release
- **While building:** `com.yashj.bifrost.next`, debug-signed, sent as APK files.
- **At v1.0.0:**
  - the id becomes `com.yashj.bifrost`, signed with the existing release key (never committed)
  - versionCode above the web app's, so it installs as an update
  - a GitHub release, after Yash says yes
- **Checklist (app-design-studio Step 6):** seed data, update, check it survives; verify the signed APK; update the
  docs.

---

## 4. Slices (filled in by step 2, the build plan)

| Slice | Contents |
|---|---|
| N0 Foundation | model + JSON + migrations + repair; all domain rules with tests; FileDocStore + snapshots + daily backup; AppStore; the nav stack; look kit (with the 1.15× font cap); Home with live data; sounds + haptics |
| N1 Identity + Streaks | §1.4 and §1.6 |
| N2 To-do | §1.5 |
| N3 Overview + Playbook | §1.3 and §1.7 |
| N4 Settings + safety | §1.8 (restore, recovery, save banner, intro, big-text check on the phone) |
