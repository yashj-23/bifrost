# N4 Settings + Safety Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline) with superpowers:test-driven-development. Steps use checkbox (`- [ ]`) syntax.

**Goal:** The app is safe and complete for daily use. This is DESIGN §1.8:
- Settings
- backup and restore (web backups included)
- the recovery and newer-version screens
- the save-failed banner
- the app-open intro
- a final speed check of every section on the M13

**Architecture:**
- The screens live in `screens/settings/` and `screens/recovery/`. They use N0's `data/` pieces (`Backup.kt`, `Snapshots.kt`, `Load.kt`, `Saver`).
- **Restore:**
  - It uses the system picker (`ActivityResultContracts.OpenDocument`, `"*/*"`).
  - It checks the file's size from the `OpenableColumns.SIZE` query before reading.
- **Share:** a `FileProvider` path under `cacheDir/share/` and `Intent.ACTION_SEND`.

**Tech Stack:** as in N0. `androidx.core` `FileProvider` comes with activity-compose.

**Spec:**
- [DESIGN.md](../native/DESIGN.md) §1.8 and §3.3.
- TECH-DESIGN §4.2 (load screens) and §4.6 (import steps).
- Behaviour and copy:
  - `src/screens/settings/*`
  - `src/screens/recovery/*`
  - `src/ui/SaveBanner.tsx`
  - `src/screens/home/opening.ts` (the intro timings)

## Global Constraints

- Everything in N0's Global Constraints applies.
- **Settings sheet** (opened by holding quick capture), in this order:
  - Sound
  - Volume
  - Vibration
  - Streak rule (1–4, with a preview)
  - Backup: the daily switch, "Last backup: today / yesterday / N days ago / never", Back up now, Restore from backup
  - the version `0.8.0-next`
- **Restore errors** (verbatim):
  - TooBig "That file is too big to be a backup."
  - NotJson / NotBifrost "That file isn't a Bifrost backup."
  - Newer "This backup is from a newer version of the app."
  - Invalid "That backup is damaged and couldn't be read."
- **Restore:**
  - Preview: "4 areas · 5 identities · 212 check-ins · from 3 Dec".
  - It asks "Replace everything?".
  - It takes a `PreImport` snapshot with photo ids, then replaces. Toast: "Restored". "Fixed while reading" lists the cuts.
- **Recovery:**
  - It lists the snapshots with dates and reasons ("Daily copy", "Before an update", "Before a restore", "The copy that couldn't be read").
  - Adopting one needs a tap, then "Replace with this copy?".
  - Export raw data is always offered. Nothing is ever wiped automatically.
- **Newer screen:** "This data is from a newer version. Install the latest app." plus Export backup; the data is untouched.
- **Save banner:** after 3 failed saves, "Your changes couldn't be saved." plus Export backup. It hides after the next good save.
- **Intro:** only on the first Home after the app starts.
  - "Bifrost" fades in at the centre under the rainbow arc, then flies to the title, then the cards rise.
  - A tap skips it.
  - It uses the timings from `opening.ts`, and only transform and alpha animate.

## Review Focus

1. **Restoring a large backup (the 3-year fixture, plus photos) on the M13.** The work runs off the main thread with a spinner; no ANR, and the preview shows in under 2 s. Test in Task 2: `3-year restore off main thread`. The phone timing is recorded in Task 6.
2. **Cancelling the picker, or picking a 0-byte or non-JSON file.** Nothing changes, and the right error copy shows. Test in Task 2: `cancel and junk files`.
3. **The newer-version screen.** Export works, and nothing is written to `state.json`, even after 10 minutes open (the day clock must not save). Test in Task 3: `newer never writes`.
4. **Changing the streak rule.** The preview lists each identity's "Name: 40 → 31 days" before saving, and Cancel changes nothing. Test in Task 1: `rule preview and cancel`.
5. **Restoring with photos the current data still uses.** The old photos stay on disk while a snapshot refers to them, so going back to the pre-import copy brings them back. Test in Task 2: `pre-import snapshot keeps photos`.

---

### Task 1: Settings sheet and streak rule

**Files:**
- Create: `screens/settings/SettingsSheet.kt`, `screens/settings/StreakRule.kt`
- Modify: `ui/Fab.kt` (hold opens `Sheet.Settings`)
- Test: `SettingsTest.kt` (the parts of `src/screens/settings/Settings.test.tsx` that are not about the web)

**Interfaces:**
- `Sheet.Settings`
- `lastBackupLabel(iso: String?, today, dayStartHour, zone): String`, a pure function with JVM tests (`today`, `yesterday`, `3 days ago`, `never`)
- `StreakRule`: four options. Picking one shows `previewRuleChange` rows ("No streak changes." if none) with Save and Cancel.
- [ ] **Step 1: Tests.**
  - `toggles persist`
  - `volume changes feel volume`
  - `last backup labels`
  - Review Focus: `rule preview and cancel`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): settings and streak rule`

### Task 2: Back up now and Restore

**Files:**
- Create: `screens/settings/RestoreFlow.kt`, `data/Share.kt`, `res/xml/file_paths.xml`
- Modify: `AndroidManifest.xml` (the `FileProvider` with `${applicationId}.files`)
- Test: `RestoreTest.kt` (androidTest, with the fixtures in androidTest assets)

**Interfaces:**
- **Share:**
  - `fun shareBackup(context, json: String, today)`: it writes `cacheDir/share/bifrost-$today.json`, then a chooser.
  - `fun shareRaw(context, raw: String)`
- **Restore:**
  - `RestoreFlow` reads the picked URI on `Dispatchers.IO`, calls `readBackup(text, size)`, then shows the preview sheet, then `replaceAll`.
  - `suspend fun replaceAll(store: AppStore, ok: ReadResult.Ok, snaps, photos, now)`: snapshot `PreImport` → write the photos → replace the state → flush.
- [ ] **Step 1: Tests.**
  - `valid backup preview counts`
  - `replace takes snapshot first`
  - `web v0.7.3 backup restores` (`backup-valid.json`)
  - `newer backup error`
  - `bad photo dropped with count`
  - Review Focus: `3-year restore off main thread`, `cancel and junk files`, `pre-import snapshot keeps photos`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): back up now and restore (web backups too)`

### Task 3: Recovery, newer screen, save banner

**Files:**
- Create: `screens/recovery/RecoveryScreen.kt`, `screens/recovery/NewerScreen.kt`, `ui/SaveBanner.kt`
- Modify: `MainActivity.kt` (`LoadResult.Newer` → NewerScreen, `Broken` → RecoveryScreen, `Repaired` → Home plus the "We fixed N small problems in your data" sheet with details)
- Test: `RecoveryTest.kt` (a port of `src/screens/recovery/Recovery.test.tsx`)

**Interfaces:**
- `RecoveryScreen(snaps, onAdopt: (id) -> Unit, onFresh: () -> Unit, onExportRaw)`
  - Start fresh is offered: "Start with the example data? The unreadable copy stays saved."
- `NewerScreen(version, onExport)`
  - The AppStore is not created, so nothing can save.
- `SaveBanner(visible, onExport)`, driven by `UiState.saveFailed`
- [ ] **Step 1: Tests.**
  - `broken doc shows recovery with dates`
  - `adopt asks then loads`
  - `adopt unreadable copy shows error`
  - `repaired shows fixed sheet`
  - `banner after 3 failures hides after success`
  - Review Focus: `newer never writes`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): recovery, newer screen, save banner`

### Task 4: App-open intro

**Files:**
- Create: `screens/home/Intro.kt`
- Test: `IntroTest.kt`

**Interfaces:**
- `Intro(onDone)` sits above Home on the first Home of the process (`rememberSaveable` false after it plays).
  - The arc and the title are one cached layer; the cards rise with a stagger of `graphicsLayer` alpha and translation.
- [ ] **Step 1: Tests.**
  - `intro plays once per start`
  - `tap skips to end state`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone):** probe the intro. No frame over 50 ms lost.
- [ ] **Step 6:** Commit. `feat(native): app-open intro`

### Task 5: Leftovers from the web that every screen needs

**Files:**
- Modify:
  - every screen that shows a hint: `ui/Hint.kt`, fading after ~3.5 s, with the copy from the web
  - `MainActivity.kt`: the font cap is already in N0. Confirm the OnePlus case by setting `adb shell settings put system font_scale 1.3` on the M13, screenshot every section, then reset it to 1.0.
- Test: `FontScaleTest.kt`: at `fontScale = 1.3`, the effective `LocalDensity.fontScale == 1.15` and Home's cards don't overlap (their bounds are disjoint).
- [ ] **Steps 1–5:** fail → implement → pass → commit. `feat(native): hints and big-text check`

### Task 6: Full speed pass on the M13

**Files:**
- Modify: `debug/Probe` demo, which gets one move list per section (`--ei demo 2..6`)
- Modify: `docs/perf/m13.md` (a new "Native app" table)

**Steps:**
- [ ] **Step 1:** Run the probe for every section, 3 runs each, after `cmd package compile -m speed -f com.yashj.bifrost.next`.
- [ ] **Step 2: Check the targets.**
  - Closes under 15 ms lost.
  - Opens under 120 ms lost.
  - Scroll at 60 fps (`dumpsys gfxinfo framestats`).
  - 3-year fixture: load under 300 ms, save under 50 ms; restore preview under 2 s.
- [ ] **Step 3:** For any target missed, fix it with the m13.md rules (cache the layer, move the shadow out, drop the blur) and re-run. Never ship a miss silently; list it for Yash.
- [ ] **Step 4:** Commit. `perf(native): full M13 pass (N4 done)`
- [ ] **Step 5:** Send Yash the APK: "Bifrost Next is complete. Use it for a few days next to the old app; restore a web backup to bring your test data across."

Then plan step 8 (kotlin-reviewer review) and step 9 (M13 QA) follow from `.skill-plan/native-plan.md`.
