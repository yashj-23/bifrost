# N1 Identity + Streaks Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline) with superpowers:test-driven-development. Steps use checkbox (`- [ ]`) syntax.

**Goal:** The Identity and Streaks sections work fully on real data, with the zoom, holds, bursts and sounds. This is DESIGN §1.4 and §1.6.

**Architecture:**
- Screens live in `screens/identity/` and `screens/streaks/`.
- They read slices of `AppStore.state`, and change data only through `store.act { rule(it, …) }` with the rules from N0 Tasks 6 and 5 (routines).
- Sheets are added to `Sheet` as `IdentityNew`, `IdentityEdit(id)` and `RoutineEdit(id?)`.

**Tech Stack:** as in N0, plus `androidx.activity` `PickVisualMedia` for photos (already in activity-compose).

**Spec:**
- [DESIGN.md](../native/DESIGN.md) §1.4 and §1.6.
- Behaviour and copy are the web screens, verbatim: `src/screens/identity/*`, `src/screens/streaks/*`, `src/ui/FlowerCalendar.tsx`, `src/ui/DotGrid.tsx`, `src/ui/PhotoRing.tsx`.
- APP-GUIDE §6 and §7.

## Global Constraints

- Everything in N0's Global Constraints applies.
- **Tiles** (Thought, Choice, Behavior, Feeling):
  - Hold 650 ms toggles the tick.
  - Double-tap opens the full list; a "+N" badge shows when the list has more than 1 line.
  - On the 4th tick: a burst, the `Done` feel, and "All 4 ticks. Today is a full flower."
- **Flowers:**
  - grey on empty days
  - faint before the identity's `createdAt` day or on a routine day off
  - day numbers shown
  - never red
- **Photo:** the picker, then decode, then shrink to a max side of 512 px, JPEG quality 85, then `Photos.put`.
  - A decode failure shows the toast "Couldn't read that photo. Try another one." and changes nothing.
  - Remove shows an Undo toast.
- **Show on Home:** max 4. A 5th switch-on (`setOnHome(...).second == true`) shows the web's `HOME_FULL` toast copy (from `EditIdentitySheet.tsx`) and stays off.
- **Streak copy:** "Brighter = more ticks · grey = slipped, never red", "Day off", "Check in", "Checked in".

## Review Focus

1. **A HEIC or a broken photo from the gallery.** The toast shows and the old photo stays. Test in Task 3: `broken image keeps old photo`, with `tests/fixtures/broken.heic` copied to androidTest assets.
2. **An identity created today.** Earlier days of the month are faint, not grey-slipped, and the streak is 0, not "slipped". Test in Task 2: `new identity month is faint before start`.
3. **Archiving the identity you are looking at.** It pops back to the section, and the identity disappears from Home rings and Streaks. Test in Task 4: `archive from edit pops and hides`.
4. **Holding a tile, then scrolling away mid-hold.** The hold cancels: no tick, and the hold sound stops. Test in Task 2: `scroll cancels hold`.
5. **A routine that is off today in the Streaks grid.** It shows "Day off", the Check in button is hidden, and the streak is not broken. Test in Task 5: `day off routine`.

---

### Task 1: Identity section and New identity

**Files:**
- Create: `screens/identity/IdentitySection.kt`, `screens/identity/NewIdentitySheet.kt`
- Test: `IdentitySectionTest.kt` (androidTest)

**Interfaces:**
- Consumes: `identitiesByArea`, `createIdentity`, `nextColor`, `GlassFolder`, `Swatches`, `Field`.
- Produces:
  - `@Composable fun IdentitySection(store, nav)`
  - `Sheet.IdentityNew`
- Layout:
  - One `GlassFolder` per area (count = identities); "Other" for archived areas.
  - The rows inside open `Page.IdentityPage(id)`.
- New sheet:
  - Fields: name, colour, folder (an existing area, or "New folder" + name).
  - "It also shows in To-do." under the folder choice.
- [ ] **Step 1: Tests.**
  - `seed shows one folder per area`
  - `new identity in new folder creates area`: the area also appears in `orderedAreas`
  - `name over 32 is cut`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): identity section and new identity`

### Task 2: Identity page: ticks, lists, flowers

**Files:**
- Create: `screens/identity/IdentityPage.kt`, `ui/FlowerCalendar.kt`, `ui/Tile.kt`
- Test: `IdentityPageTest.kt` (androidTest)

**Interfaces:**
- `@Composable fun IdentityPage(store, nav, id: String)`
- `FlowerCalendar(days: Map<String, Int>, today, startDay, activeDay: (String) -> Boolean, onDay: ((String) -> Unit)?)`
  - It is drawn in one `Canvas` inside `cached()`, never as 31 composables.
- **Page layout, top to bottom:**
  - the photo ring (Task 3) and the "I am" line
  - the 4 tiles in a 2×2 grid
  - the month's flowers
  - the other identities in this area (a horizontal row; tap switches with a crossfade, not a new level)
  - "Read or edit everything for this identity" (opens the Task 4 sheet)
- [ ] **Step 1: Tests.**
  - `hold tile 650 ms ticks today`
  - `hold again unticks`
  - `double tap opens full list`
  - `fourth tick shows full flower line`
  - Review Focus: `new identity month is faint before start`, `scroll cancels hold`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone probe):** tick 4 tiles in a row. Lost time per tick stays under 16 ms, because the flower redraw happens only in its Canvas.
- [ ] **Step 6:** Commit. `feat(native): identity page with hold tiles and flower calendar`

### Task 3: Photo

**Files:**
- Create: `data/PhotoShrink.kt`, `ui/PhotoRing.kt`
- Test: `PhotoShrinkTest.kt` (androidTest, with `face.jpg` and `broken.heic` in androidTest assets)

**Interfaces:**
- `fun shrinkToJpeg(src: InputStream, maxSide: Int = 512, quality: Int = 85): ByteArray?`
  - Uses `ImageDecoder` with `setTargetSize`.
  - Returns null on failure.
- `PhotoRing(photoFile: File?, color, size, onPick, onRemove)`
  - It loads the bitmap off the main thread once (`produceState`) and caches it by photo id.
- [ ] **Step 1: Tests.**
  - `face shrinks to max 512 side`
  - `broken image returns null`
  - Review Focus: `broken image keeps old photo`
  - `remove shows undo and undo restores`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): identity photo pick, shrink, remove with undo`

### Task 4: Edit identity sheet

**Files:**
- Create: `screens/identity/EditIdentitySheet.kt`
- Test: `EditIdentityTest.kt`

**Interfaces:**
- `Sheet.IdentityEdit(id)`
- Fields:
  - name (32) and "I am" (120)
  - the 5 lists: Thought cues, Choices, Behaviors, Feel instead, Old emotions to drop. Each line is ≤ 100, with add and remove.
  - Show on Home (max 4)
  - Archive
- Save happens on "Save" only. Back without saving discards the edits.
- [ ] **Step 1: Tests.**
  - `edit name and list line saves`
  - `fifth show on home refused with toast`
  - Review Focus: `archive from edit pops and hides`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): edit identity sheet`

### Task 5: Streaks section

**Files:**
- Create: `screens/streaks/StreaksSection.kt`
- Modify: `ui/DotGrid.kt` (N0) to add the flower mode
- Test: `StreaksSectionTest.kt`

**Interfaces:**
- `@Composable fun StreaksSection(store, nav)`
- One card per live identity, then per live routine. Each card has:
  - a 35-day grid (dots or flowers, by `settings.streakMode`)
  - "Day N · best M · K of last 35"
  - Check in / Checked in (identity: opens its page; routine: toggles today)
  - "Day off" when the routine is off today
- The Dots/Flowers `Segmented` writes `settings.streakMode`.
- A card opens `Page.Streak(id, isRoutine)`.
- [ ] **Step 1: Tests.**
  - `switch to dots persists`
  - `routine check in ticks today`
  - Review Focus: `day off routine`
  - `card shows day best and of last 35 from streakStats`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): streaks section`

### Task 6: Big streak page and routine sheet

**Files:**
- Create: `screens/streaks/BigStreak.kt`, `screens/todo/RoutineSheet.kt` (N2's Routines page reuses it)
- Test: `BigStreakTest.kt`

**Interfaces:**
- `@Composable fun BigStreak(store, nav, id, isRoutine)`
  - A big grid; tap a day to show "Thu 26 Nov · 3 · bud".
  - "How a day grows" (the 0–4 legend).
  - "Which ticks you kept" bars from `perTickCounts` (identities only).
  - Edit opens `IdentityEdit` or `RoutineEdit`.
- `Sheet.RoutineEdit(id: String?)`:
  - Fields: name (100), colour, and days (7 toggles; all on by default).
  - Edit mode adds Archive.
  - `id == null` means a new routine.
- [ ] **Step 1: Tests.**
  - `tap day shows its label`
  - `tick bars match perTickCounts`
  - `routine days change keeps history`
  - `new routine via sheet appears in streaks`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone):** probe open/close on Identity → page and Streaks → big streak. Record in `docs/perf/m13.md`.
- [ ] **Step 6:** Commit. `feat(native): big streak page and routine sheet (N1 done)`
- [ ] **Step 7:** Send Yash the APK: "Identity and Streaks work. Try ticks, photo, flowers."
