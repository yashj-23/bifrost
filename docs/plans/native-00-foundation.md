# N0 Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline, chosen by Yash) with superpowers:test-driven-development to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `native/` becomes the real app, "Bifrost Next". It has:
- every domain rule ported with its web tests
- safe file storage with snapshots and a daily backup
- one app store
- the zoom stack
- sounds and haptics
- a Home screen that shows live data

**Architecture:** One Gradle module with plain packages (DESIGN §3.2):
- `domain/` holds the data classes and pure rules `(state, args, today) -> state`. They are tested on the JVM.
- `data/` hides files behind small interfaces that have fakes in tests.
- `app/AppStore` holds one `StateFlow<AppState>`.
- The look and the zoom move over from the approved test app (`native/…/spike/`).

**Tech Stack:**
- Kotlin 2.5, Compose BOM 2026.12.00 (ui, foundation, animation; no Material), activity-compose 1.13.0
- kotlinx-serialization-json, kotlinx-coroutines-test
- JUnit 4 + kotlin-test on the JVM, Compose ui-test on the M13
- Homebrew `gradle`. The wrapper is not used.

**Spec:** [docs/native/DESIGN.md](../native/DESIGN.md) (approved 2026-12-10).
- **Rules:** the web domain code and its tests in `src/domain/`, `src/store/` and `src/feedback/`. The web tests are the acceptance cases.
- **Storage and safety:** [TECH-DESIGN.md](../TECH-DESIGN.md) §3–§5.
- **Speed:** [docs/perf/m13.md](../perf/m13.md).

## Global Constraints

- **App id while building:** `com.yashj.bifrost.next`, label "Bifrost Next".
  - Kotlin package: `com.yashj.bifrost`.
  - minSdk 31, compileSdk 37.2, targetSdk 36. versionName `0.8.0-next`, versionCode 800.
- **No `INTERNET` permission.** The merged manifest must not contain it.
- **Dependencies** are only the ones listed under Tech Stack: no DI, no Room, no navigation library, no Material.
- **Data format:** the web schema v2, field for field. JSON key names are identical, and unknown keys are ignored on read.
  - `CURRENT_SCHEMA = 2`. Unused fields (`ritual`, `pinSeen`, `pinAreaIds`, `identityId`, `lastPinnedOn`) are kept and written back.
- **Days:** a day is `YYYY-MM-DD` in the phone's time zone and starts at `dayStartHour` (4). Time is always passed in, never read inside `domain/`.
- **Limits (characters, counted as graphemes):**
  - steps, routines, list lines, dump items, priority lines: 100
  - "I am": 120
  - cards and notes: 280
  - names: 32
- **Undo toast:** 5 s.
- **Save timing:** debounce 250 ms; flush on `ON_STOP`; idle flush 700 ms after important actions.
- **Snapshots:**
  - daily: keep 7
  - pre-migration and pre-import: keep 5
  - raw-failure: pinned, never evicted
- **Daily backup:** `Documents/Bifrost/bifrost-YYYY-MM-DD.json`, keep the newest 7. The backup file format is unchanged from web §4.6.
- **Motion:**
  - open 600 ms `CubicBezier(.3,.9,.3,1)`; close 480 ms `CubicBezier(.4,0,.2,1)`
  - bloom 780 ms; landing ring 480 ms
  - When Android animations are off (`ANIMATOR_DURATION_SCALE == 0`), a 150 ms fade replaces the zoom.
- **Speed:**
  - Every screen and card face is `CompositingStrategy.Offscreen` (`cached()`), with its shadows outside the cache.
  - Nothing inside a cached layer animates.
  - There is no live blur of a whole page.
- **Font scale** is capped at 1.15× (DESIGN §2.1).
- **Haptics (ms, on/off/on…):**
  - tap 5; open 7; close 5; off 7
  - on 10,40,14
  - done 12,60,12,60,30
  - holdStart 4,140,4,140,4,140,4
- **Commands:**
  - Run all commands from `native/` with `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`.
  - JVM tests: `gradle --console=plain -q testReleaseUnitTest`.
  - Phone tests: `gradle --console=plain connectedDebugAndroidTest`.
  - Install: `gradle -q assembleRelease && adb install -r app/build/outputs/apk/release/app-release.apk`.

## Review Focus

1. **The app is killed in the middle of a save** (the phone dies, or the app is swiped away). The old file must stay readable, with no half-written `state.json`. Test in Task 8: `crash between temp write and rename keeps old file`.
2. **A web backup made by v0.7.3 restores into native exactly.** Every field round-trips, including photos and unused fields. Test in Task 2: `web backup round-trips byte-equivalent JSON`. Test in Task 10: `web backup restores with photos`.
3. **A tick at 1 am, a DST change, and a phone on another time zone.** These must give the same day keys as the web app. Test in Task 3 (port of `dates.london.test.ts`) and Task 6 (`streaks.london`).
4. **The day changes while the app sits open overnight.** Today, the daily plan, the snapshot and the backup run once, not twice. Test in Task 11: `day change runs daily jobs once`.
5. **Two quick actions during a slow write.** The last state wins on disk, and an older copy never lands over a newer one. Test in Task 9: `write during write saves latest`.

---

### Task 1: The test app becomes "Bifrost Next"

**Files:**
- Modify: `native/app/build.gradle.kts`, `native/settings.gradle.kts`, `native/build.gradle.kts`, `native/app/src/main/AndroidManifest.xml`
- Move: `native/app/src/main/java/com/yashj/bifrost/spike/{Zoom,Look}.kt` → `…/bifrost/nav/Zoom.kt`, `…/bifrost/ui/Look.kt` (package lines updated). Move `Screens.kt` and `MainActivity.kt`'s demo and `Probe` → `…/bifrost/debug/` (kept for the frame probe).
- Create: `native/app/src/main/java/com/yashj/bifrost/MainActivity.kt`, `native/app/src/test/java/com/yashj/bifrost/SmokeTest.kt`

- [ ] **Step 1: Write the failing test.** `SmokeTest.manifest has no internet`: parse `app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml` and `assertFalse(text.contains("android.permission.INTERNET"))`.
- [ ] **Step 2: Run** `gradle -q testReleaseUnitTest`. Expected: FAIL (no test source set or deps yet).
- [ ] **Step 3: Set the ids and dependencies.**
  - `namespace = "com.yashj.bifrost"`, `applicationId = "com.yashj.bifrost.next"`, `versionCode = 800`, `versionName = "0.8.0-next"`.
  - Label `Bifrost Next`.
  - Add the plugin `org.jetbrains.kotlin.plugin.serialization`.
  - Add the deps `kotlinx-serialization-json`, `kotlinx-coroutines-android`, test `junit:junit:4.13.2`, `kotlin("test")`, `kotlinx-coroutines-test`, androidTest `androidx.compose.ui:ui-test-junit4` and `ui-test-manifest`.
  - Add `testOptions.unitTests.isReturnDefaultValues = true`.
  - The probe intent extras (`demo`, `x`, `close`) keep working from `debug/`.
- [ ] **Step 4: Run** the tests and `gradle -q assembleRelease`. Expected: PASS. The APK installs next to the test app, and `adb shell am start -n com.yashj.bifrost.next/com.yashj.bifrost.MainActivity --ei demo 1` logs `SPIKE move=` lines.
- [ ] **Step 5: Commit.** `git commit -m "build(native): the test app becomes Bifrost Next (com.yashj.bifrost.next)"`

### Task 2: Data model and JSON

**Files:**
- Create: `native/app/src/main/java/com/yashj/bifrost/domain/Model.kt`, `domain/Json.kt`
- Test: `native/app/src/test/java/com/yashj/bifrost/domain/ModelTest.kt`
- Copy into `native/app/src/test/resources/fixtures/`: `tests/fixtures/{state-v1,state-v2,backup-valid,backup-3year,backup-newer,backup-not-bifrost,backup-bad-photo}.json`

**Interfaces:**
- Produces:
  - `@Serializable data class AppState(…)`, `Area`, `Step`, `Routine`, `Identity`, `Lists`, `Folder`, `Card`, `DumpItem`, `Settings`, `Reminders`, `Ritual`, `PlanDay`, `Priority`.
  - The field names and types match `src/domain/schema.ts` exactly.
  - Enums are serialised as the web strings, via `@SerialName`: `Step.origin` `"leftNote"|"smaller"`; `Folder.section`, `Folder.kind`; `DumpItem.type`; `Settings.todoTab`, `Settings.streakMode`.
  - `typealias Ticks = List<Boolean>` (size 4).
  - `Card.pinAreaIds: PinAreas` with a custom serializer for the union: `PinAreas.All` ↔ `"all"`, `PinAreas.Some(ids)` ↔ an array.
  - `val DEFAULT_SETTINGS: Settings` (the values from `schema.ts`).
  - `val AppJson: Json` (`ignoreUnknownKeys = true`, `encodeDefaults = true`, `explicitNulls = true`).
  - `const val CURRENT_SCHEMA = 2`.
- Mark all model classes `@Immutable`.

- [ ] **Step 1: Port `schema.test.ts`** (7 cases) as `ModelTest`. Add:
  - `web backup round-trips byte-equivalent JSON`: decode `backup-valid.json`'s `state`, encode it, then `assertEquals(Json.parseToJsonElement(original), Json.parseToJsonElement(encoded))`.
  - `unknown keys are ignored`.
  - `pinAreaIds all and list both round-trip`.
- [ ] **Step 2: Run.** Expected: FAIL (no classes).
- [ ] **Step 3: Write `Model.kt` and `Json.kt`.** Optional web fields (`origin`, `activeFrom`) are nullable with `= null` and are left out when null (`@EncodeDefault(NEVER)`), so the round-trip test passes.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat(native): data model, same JSON as web schema v2`

### Task 3: Dates, ids, text limits, palette

**Files:**
- Create: `domain/Dates.kt`, `domain/Ids.kt`, `domain/Limits.kt`, `domain/Palette.kt`
- Test: `DatesTest.kt` (ports `dates.test.ts` + `dates.london.test.ts`), `LimitsTest.kt`, `PaletteTest.kt`

**Interfaces:**
- Produces:
  - **Dates:**
    - `fun dayKey(at: Instant, zone: ZoneId, dayStartHour: Int): String`
    - `addDays(day: String, n: Int): String`
    - `daysBetween(a: String, b: String): Int`
    - `weekday(day: String): Int` (0 = Sunday, as in JS)
    - `lastNDays(today: String, n: Int): List<String>`
    - `monthCells(today: String): List<String?>`
  - **Ids:** `newId(): String`.
  - **Limits:**
    - `object LIMITS { STEP=100; IAM=120; CARD=280; NAME=32 }`
    - `graphemeCount(s): Int`
    - `clampText(s, max): Pair<String, Boolean>` (the Boolean is true if it was cut), using `java.text.BreakIterator.getCharacterInstance()`
  - **Palette:** `PALETTE: List<String>` (the 20 colours from `palette.ts`) and `nextColor(s: AppState): String`.
- [ ] **Step 1:** Port every case of `dates.test.ts` (6), `dates.london.test.ts` (4) and `palette.test.ts` (7), plus the grapheme cases from the web limits code.
  - The London cases pass `ZoneId.of("Europe/London")`.
  - Add `emoji counts as one grapheme`: `graphemeCount("👍🏽") == 1`.
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Implement with `java.time`.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit. `feat(native): dates, ids, limits, palette with web tests`

### Task 4: Migrations, repair, seed

**Files:**
- Create: `domain/Migrations.kt`, `domain/Repair.kt`, `domain/Seed.kt`
- Test: `MigrationsTest.kt`, `RepairTest.kt`, `SeedTest.kt`

**Interfaces:**
- Consumes: Task 2 model and `AppJson`.
- Produces:
  - `fun migrate(doc: JsonObject): JsonObject` (v1 → v2 adds `Folder.parentId = null`; it throws `NewerSchema(version)` if > 2)
  - `fun schemaVersionOf(doc: JsonObject): Int?`
  - `data class Repaired(val state: AppState, val problems: List<String>)`
  - `fun repairDoc(doc: JsonObject): Repaired?` (null = can't be repaired)
  - `fun createSeed(now: Instant, zone: ZoneId): AppState` (the same content as `seed.ts`)
- [ ] **Step 1: Port the tests.**
  - Port `migrations.test.ts` (8), `repair.test.ts` (17) and `seed.test.ts` (8), case for case.
  - The problem strings match the web ones exactly, because Recovery and the "We fixed" sheet show them.
  - Migration fixtures: `state-v1.json` and `state-v2.json` both migrate and decode.
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3: Implement.** `repairDoc` works on the `JsonElement` tree field by field, as `repair.ts` does (cut long text, drop one broken entry, fill a missing setting), then decodes.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit. `feat(native): migrations, repair, seed`

### Task 5: To-do rules

**Files:**
- Create: `domain/Areas.kt`, `domain/Routines.kt`, `domain/Dump.kt`, `domain/Undo.kt`
- Test: ports of `areas.test.ts` (12), `areas.order.test.ts` (7), `routines.test.ts` (8), `dump.test.ts` (8), `undo.test.ts` (6)

**Interfaces:**
- Produces the web names in camelCase, with `today: String` passed in.
- **Areas:**
  - `nextStep(s, areaId, today): Step?`, `todaySteps`, `laterSteps`
  - `progress(s, areaId, today): Pair<Int, Int>`
  - `markDone(s, stepId, today)`, `toggleStep`
  - `addStep(s, areaId, text, today, top: Boolean)`, `leaveNote`, `editStep`
  - `rankOf(s, areaId): Int?`, `orderedAreas(s, today)`, `homeTodoArea(s, today)`
  - `addArea(s, name, color, now)`, `editArea`, `archiveArea`
- **Routines:**
  - `activeToday(r, today)`, `routinesForToday`, `isTicked`
  - `toggleRoutine(s, id, today)`, `routineProgress`
  - `addRoutine`, `editRoutine`, `archiveRoutine`
- **Dump:**
  - `addDump(s, text, type, now)`
  - `suggestArea(text, areas): Area?`
  - `sortItem(s, itemId, to: SortTarget)`, where `sealed interface SortTarget { Area(id); Notes; Bin; Keep }`
- **Undo:**
  - `enum class UndoKey { Steps, Cards, Dump }`
  - `fun removeWithUndo(s, key, id): Pair<AppState, (AppState) -> AppState>`
  - The inverse re-inserts the item at its old position into whatever the state is by then.
- [ ] **Step 1:** Port all 41 cases, plus Review Focus 4's `done yesterday is hidden` if it isn't already in the web file.
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Implement. Lists are immutable, built with `map`/`filter`/`copy`.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit. `feat(native): to-do rules (areas, routines, dump, undo)`

### Task 6: Identity and streak rules

**Files:**
- Create: `domain/Identities.kt`, `domain/Streaks.kt`
- Test: ports of `identities.test.ts` (9), `streaks.test.ts` (13), `streaks.london.test.ts` (1), `streaks.preview.test.ts` (2)

**Interfaces:**
- **Identities:**
  - `ticksOf(s, id, day): Ticks`, `toggleTick(s, id, k, today)`, `fillTicks`
  - `tileLines(i): List<String>`
  - `createIdentity(s, name, color, areaId?, newAreaName?, now)`
  - `editIdentity`, `setPhoto(s, id, photoId?)`, `setOnHome(s, id, on): Pair<AppState, Boolean>` (the Boolean is `blocked`, true when a 5th would go on Home), `archiveIdentity`
  - `identitiesByArea(s): List<Pair<Area?, List<Identity>>>` (null area = "Other")
- **Streaks:**
  - `data class StreakStats(current, best, blooms, ofLast31, ofLast35)`
  - `identityDays(s, id, from, to)`, `allIdentityDays`, `routineDays`, `allRoutineDays`
  - `streakStats(days, today, minTicks, activeDay: (String) -> Boolean = { true })`
  - `perTickCounts`, `homeDayN(s, today)`
  - `previewRuleChange(s, newMin, today): List<Triple<String, Int, Int>>`
- [ ] **Step 1: Port the 25 cases.** Include the TECH-DESIGN §8.2 edge list:
  - no data; today only; a 1-day gap; month and year boundaries; DST
  - a 1 am tick with a 4 am start
  - an identity created mid-month
  - a routine that's off on Sundays
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit. `feat(native): identity and streak rules`

### Task 7: Overview, folders, playbook rules

**Files:**
- Create: `domain/Overview.kt`, `domain/Folders.kt`, `domain/Playbook.kt`
- Test: ports of `overview.test.ts` (9), `folders.test.ts` (5), `playbook.test.ts` (8)

**Interfaces:**
- **Overview:**
  - `movePriorityUp(s, areaId)`, `addPriority(s, areaId, line)`, `removePriority`
  - `addCard(s, folderId, text, now)`, `editCard`, `removeCardWithUndo`
  - `addFolder(s, section, name, color, parentId?, now)`, `editFolder`, `removeFolderWithUndo` (the whole tree)
  - `mainLine(text): String`
- **Folders:**
  - `topFolders(s, section)`, `childFolders(s, id)`, `withDescendants(s, id)`
  - `folderPath(s, id)`, `treeCards(s, id)`, `folderCount(s, id)`
- **Playbook:**
  - `playbookCards(s)`
  - `planDays(s, today, 7)` (days already planned are kept; deleted cards are dropped from them)
  - `todaysCards(s, today): List<Card>`
- [ ] **Steps 1–5:** port → fail → implement → pass → commit. `feat(native): overview, folder and playbook rules`

### Task 8: File storage, snapshots, load

**Files:**
- Create: `data/DocStore.kt`, `data/FileDocStore.kt`, `data/Snapshots.kt`, `data/Photos.kt`, `data/Load.kt`
- Test: `FileDocStoreTest.kt`, `SnapshotsTest.kt`, `LoadTest.kt` (ports of `load.test.ts` 8 and `snapshots.test.ts` 10), with a JUnit `TemporaryFolder`

**Interfaces:**
- **DocStore:**
  - `interface DocStore { fun read(): String?; fun write(json: String) }`
  - `FileDocStore(dir: File)` writes `state.json` with `atomicWrite(file, bytes)`: write `state.json.tmp`, `FileOutputStream.fd.sync()`, then `Files.move(tmp, file, ATOMIC_MOVE, REPLACE_EXISTING)`.
  - On read, a stale `.tmp` is deleted.
- **Snapshots:**
  - `enum class SnapReason { Daily, PreMigration, PreImport, RawFailure }`
  - `class Snapshots(dir: File)` with `take(state: String, reason, at: Instant, photoIds: List<String>): String` (returns the id)
  - `list(): List<SnapshotMeta>`, `read(id): String`, `dailyIfNeeded(state, today, at)`
  - Keep 7 / 5 / 5; RawFailure is pinned.
- **Photos:**
  - `class Photos(dir: File)` with `put(id, jpeg: ByteArray)`, `file(id): File`, `delete(id)`, `gc(live: AppState, snapshots: Snapshots): Int`
  - A photo is deleted only if no live state and no snapshot refers to it.
- **Load:**
  - `sealed interface LoadResult { Loaded(state); Seeded(state); Repaired(state, problems); Newer(version); Broken(raw) }`
  - `fun load(store, snaps, now, zone): LoadResult`
  - It follows TECH-DESIGN §4.2 exactly: pre-migration snapshot; raw-failure snapshot before repair; nothing is ever wiped.
- [ ] **Step 1:** Port the 18 web cases. Add:
  - `crash between temp write and rename keeps old file`: write v1, create a `.tmp` with garbage, and don't rename it; `read()` returns v1.
  - `3-year fixture loads under 300 ms and saves under 50 ms` on the JVM, as a smoke bound. The real check is on the M13 in N4.
- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit. `feat(native): atomic file storage, snapshots, safe load`

### Task 9: Saver

**Files:**
- Create: `data/Saver.kt`
- Test: `SaverTest.kt` (port of `saver.test.ts`, 8), with `runTest` + `StandardTestDispatcher`

**Interfaces:**
- `class Saver(scope: CoroutineScope, latest: () -> AppState, store: DocStore, onFail: (Int) -> Unit, onOk: () -> Unit)`
  - `schedule()` (debounce 250 ms)
  - `important()` (flush after 700 ms idle)
  - `suspend fun flush()`
- Single-flight: one write at a time, and each write encodes `latest()` when it starts.
- Retry backoff: 1 s, 2 s, 4 s. `onFail(n)` reports the failure count (the banner shows at 3).
- Writes run on `Dispatchers.IO`.
- [ ] **Step 1:** Port the 8 cases. Add `write during write saves latest`: a slow fake store gets 2 schedules during its write, the final content is the latest state, and exactly 2 writes happen.
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): single-flight debounced saver`

### Task 10: Backup files and daily backup

**Files:**
- Create: `data/Backup.kt`, `data/BackupDir.kt`, `data/MediaStoreBackupDir.kt`
- Test: `BackupTest.kt` (port of `backup.test.ts`, 12), `DailyBackupTest.kt` (port of `autoBackup.test.ts`, 12, with a fake `BackupDir`)

**Interfaces:**
- **Backup file:**
  - `fun buildBackup(state, photos: Map<String, ByteArray>, now, appVersion): String`
  - The format is `{app:"bifrost", schemaVersion, exportedAt, appVersion, state, photos:{id: "data:image/jpeg;base64,…"}}`.
- **Reading a backup:**
  - `sealed interface ReadResult { Ok(state, photos, fixed: List<String>, preview: Preview); Err(code: ReadError) }`
  - `enum class ReadError { TooBig, NotJson, NotBifrost, Newer, Invalid }`
  - `fun readBackup(text: String, sizeBytes: Long): ReadResult`, with the steps of web §4.6: 30 MB cap, app check, version, migrate, limits cut with a count, photos must be jpeg/png under 2 MB.
- **Backup folder:** `interface BackupDir { fun write(name, bytes); fun list(): List<String>; fun delete(name) }`
- **Daily backup:**
  - `fun runDailyBackup(dir, state, photos, today, now): Boolean`
  - It names the file `bifrost-$today.json`, keeps the newest 7, and is silent on success.
- `MediaStoreBackupDir(context)`: `MediaStore.Files` with `RELATIVE_PATH = "Documents/Bifrost/"`. It lists and deletes only rows it owns.
- [ ] **Step 1:** Port the 24 cases. Add `web backup restores with photos`: `readBackup(backup-valid.json)` returns `Ok` with the same photo bytes.
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): backup file format and daily backup`
- [ ] **Step 6 (phone, ⚠ DESIGN §3.3):**
  - Install, open once, and check that `adb shell ls /sdcard/Documents/Bifrost` shows today's file.
  - Uninstall and reinstall. Opening the file through the system picker still works.
  - Record the result in `docs/perf/m13.md`.

### Task 11: AppStore and the day clock

**Files:**
- Create: `app/AppStore.kt`, `app/UiState.kt`, `app/DayClock.kt`, `app/BifrostApp.kt` (`Application`)
- Test: `AppStoreTest.kt` (port of `store.test.ts` 4 and `lifecycle.test.ts` 9)

**Interfaces:**
- **AppStore:** `class AppStore(initial: AppState, saver: Saver, feel: Feel, clock: () -> Instant, zone: () -> ZoneId)` with:
  - `val state: StateFlow<AppState>`, `val ui: StateFlow<UiState>`, `val today: StateFlow<String>`
  - `fun act(important: Boolean = false, f: (AppState) -> AppState)`
  - `fun actUndoable(message: String, f: (AppState) -> Pair<AppState, (AppState) -> AppState>)` (shows the toast with Undo for 5 s)
  - `fun toast(text: String)`, `fun openSheet(sheet: Sheet)`, `fun closeSheet()`
  - `fun onDayCheck()`: when `today` changes, it runs `planDays`, `Snapshots.dailyIfNeeded`, `runDailyBackup` and `Photos.gc`, once per day.
- **UiState:** `data class UiState(sheet: Sheet?, toast: Toast?, saveFailed: Boolean)`
  - `sealed interface Sheet`: each slice adds its sheets.
- **DayClock:** it runs `onDayCheck()` on `ON_START` and every 60 s while started.
- [ ] **Step 1:** Port the 13 cases. Add `day change runs daily jobs once`: move the clock past 04:00 and call `onDayCheck()` twice. The fake backup dir gets 1 file, and the plan has today.
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): app store, undo toasts, day clock`

### Task 12: Sounds and haptics

**Files:**
- Create: `feel/Synth.kt`, `feel/Feel.kt`, `feel/AndroidFeel.kt`
- Test: `SynthTest.kt` (the pure parts of `sound.test.ts`, 11), `FeelTest.kt` (port of `feedback.test.ts`, 8)

**Interfaces:**
- **Synth:**
  - `object Synth { fun snap(f: Double): Double; fun render(name: SoundName, rate: Int = 44100): ShortArray; fun swell(ms: Int): ShortArray }`
  - It is the same maths as `sound.ts`: the pentatonic `PENTA`, partials `[1,1,sine] [4,.16,sine] [2,.1,triangle]`, the echo and the soft compressor.
- **Feel:**
  - `enum class Moment { Tap, Open, Close, On, Off, Done, HoldStart }`
  - `interface Feel { fun play(m: Moment); fun hold(): () -> Unit }`
  - `FakeFeel` records the calls.
- **AndroidFeel:**
  - At first start it renders every sound to `cacheDir/sounds/*.wav` (in the background), then loads `SoundPool`.
  - Haptics use `VibrationEffect.createWaveform` with the Global Constraints patterns.
  - It reads `settings.sound`, `volume` and `vibration`.
- [ ] **Step 1:** Port the cases.
  - `render(Done)` is non-empty, peaks ≤ 1.0 after compression, and its length matches the web note durations ± 10 ms.
  - `snap(300.0) == 293.66`.
  - Muted plays nothing; vibration off sends no haptics.
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): sounds and haptics`
- [ ] **Step 6 (phone):** tap a Home card 10 times quickly. Sound delay must be under ~50 ms by ear, with no crackle. If it isn't, lower the SoundPool `maxStreams` or the rate (22050).

### Task 13: Typed stack, back and pinch

**Files:**
- Create: `nav/Route.kt`, `nav/Nav.kt`
- Modify: `nav/Zoom.kt` (it takes `Route` and keys instead of the spike's `Screen`)
- Test: `RouteTest.kt` (JVM); `NavTest.kt` (androidTest)

**Interfaces:**
- **Routes:**
  - `sealed interface Route`
  - `Section(s: SectionId)`, with `enum class SectionId { Overview, Identity, Todo, Streaks, Playbook }`
  - `sealed interface Page : Route`: `Area(id)`, `Routines`, `IdentityPage(id)`, `Streak(id, isRoutine)`, `Folder(id)`, `Priorities`, `Notes`
- **The stack:**
  - `class Nav { val stack: List<Route> }` (Home = empty)
  - `fun canPush(stack, r): Boolean` (Section only on empty; Page only on `[Section]`; Folder also on a Folder top)
  - `fun push(r, fromKey: String)`, `fun pop()`, `fun popWhile(pred: (Route) -> Boolean)` (no animation for the hidden levels; the top one zooms out), `fun navKey(r): String` (the same keys as web `navKey`)
- **Back:** a `BackHandler` order: close the sheet → `pop()` → at Home, `activity.moveTaskToBack(true)`.
- **Pinch:** a 2-finger `transformable` on the top `Level`. Its scale drives the progress live, and release below 0.88 calls `pop()`; otherwise it springs back.
- **Reduced motion:** `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` → a 150 ms crossfade.
- [ ] **Step 1: Write the tests.**
  - JVM `canPush` cases: a 4th level is refused unless it is a folder in a folder; a Page on Home is refused.
  - androidTest:
    - `back closes sheet first`
    - `back pops then minimises`
    - `pinch below 0.88 pops`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): typed zoom stack with back and pinch`

### Task 14: Look kit

**Files:**
- Create:
  - `ui/Tokens.kt` (colours, radii, `CardShape`, text styles)
  - `ui/Fonts.kt` + `res/font/geist.ttf`, `res/font/doto.ttf`
  - `ui/Sheet.kt`, `ui/ToastHost.kt`, `ui/HoldButton.kt`, `ui/Burst.kt`, `ui/Field.kt`, `ui/Swatches.kt`, `ui/Chip.kt`, `ui/Segmented.kt`, `ui/TopBar.kt`, `ui/Hint.kt`
- Modify: `ui/Look.kt` (it keeps `GlowCard`, `GlassFolder`, `Frost`, `cached`, `glowShadow`)
- Test: `ui/HoldButtonTest.kt` and `ui/FieldTest.kt` (androidTest)

**Interfaces:**
- `@Composable fun Sheet(onClose: () -> Unit, content)`: it slides up, one at a time, and back closes it. Use `Modifier.imePadding()`.
- `HoldButton(ms = 650, onStart, onDone, onCancel)`: `onStart` → `feel.hold()`; letting go early → cancel.
- `Field(value, max, onChange, onCutToast)`: the counter shows in the last 20 characters; pasted text over the limit is cut, with the toast "Cut to {max} characters" (only one such toast at a time, as in `src/ui/Field.tsx`).
- `ProvideFontCap(content)`: `LocalDensity` gets `fontScale.coerceAtMost(1.15f)`.
- **Fonts:**
  - `python3 -m pip install --user brotli` (one dev tool)
  - `python3 -c "from fontTools.ttLib import TTFont as T; f=T('node_modules/@fontsource-variable/geist/files/geist-latin-wght-normal.woff2'); f.flavor=None; f.save('native/app/src/main/res/font/geist.ttf')"`, and the same for doto
  - Weights go through `FontVariation.Settings(FontVariation.weight(n))`.
- [ ] **Step 1: Write the tests.**
  - `hold under 650 ms does not fire`
  - `hold 650 ms fires once`
  - `paste over limit cuts and toasts`
  - `counter shows at 81 of 100`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): look kit, fonts, sheet, toast, hold, field`

### Task 15: Home with live data

**Files:**
- Create: `screens/home/HomeScreen.kt`, `screens/home/HomeCards.kt`, `ui/Rings.kt`, `ui/DotGrid.kt`
- Modify: `MainActivity.kt` (it loads through `load()`, then shows Home; Loaded/Seeded/Repaired go to Home for now, and Newer/Broken get a plain text placeholder until N4)
- Test: `HomeTest.kt` (androidTest, with a seeded store and `FakeFeel`)

**Interfaces:**
- Consumes: the AppStore (Task 11), Nav (Task 13), rules (Tasks 5–7) and the look kit (Task 14).
- **Header:** the date line and the "Bifrost" title.
- **Home cards** (DESIGN §1.1), in this order: Overview, Identity, To-do, Streaks, Playbook.
  - **Identity:** rings with photos, Home ones first, 4 per page with swipe snap and edge fade, plus "Day N" (`homeDayN`).
  - **To-do:** the NEXT of `homeTodoArea` (big), then every area with progress, 4 per page.
  - **Streaks:** 4 mini `DotGrid`s plus "N of last 35 days".
  - **Playbook:** `todaysCards(today).firstOrNull()` under "Today's reminder", or "Add your first card".
  - Copy is taken verbatim from `src/screens/home/Home.tsx`.
- Each card opens its Section with the zoom. Sections show an empty placeholder page until N1–N3.
- Derived lists are `remember(state.slice)` (no new list on every frame).
- [ ] **Step 1: Write the tests.**
  - `seed shows 5 cards with seed names`
  - `ticking an identity updates Day N`
  - `To-do card shows priority 1 next step`
  - `no playbook cards shows Add your first card`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone):**
  - Install and run the probe (`--ei demo 1`) on the M13.
  - Opens of Overview/Playbook must stay within 20% of the spike's numbers in `docs/perf/m13.md`, and closes must stay under 15 ms lost.
  - Record the numbers.
- [ ] **Step 6:** Commit. `feat(native): Home with live data (N0 done)`
- [ ] **Step 7:** Send Yash the APK, as a file, not a release, with: "Bifrost Next: Home with your data shape. Tap cards to feel the zoom. Sections are empty for now."
