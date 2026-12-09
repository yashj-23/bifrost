# N2 To-do Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline) with superpowers:test-driven-development. Steps use checkbox (`- [ ]`) syntax.

**Goal:** The whole To-do side works. This is DESIGN §1.5:
- areas and the area page with hold-to-done
- Today ≤ 3 and Later
- leave a next step
- routines
- the brain dump with Sort it
- the Home quick-capture button

**Architecture:**
- Screens live in `screens/todo/`.
- The rules come from N0 Task 5 (`Areas.kt`, `Routines.kt`, `Dump.kt`, `Undo.kt`).
- New sheets: `AreaNew`, `AreaEdit(id)`, `StepMenu(id)`, `DumpIt`, `Sort`.
- `RoutineEdit` exists from N1.

**Tech Stack:** as in N0.

**Spec:**
- [DESIGN.md](../native/DESIGN.md) §1.5 and §1.1 (quick capture).
- Behaviour and copy: `src/screens/todo/*`, `src/screens/home/DumpItSheet.tsx`, `src/ui/Fab.tsx`.
- TECH-DESIGN §8.1 (without Too big? and the pins, which are cut).

## Global Constraints

- Everything in N0's Global Constraints applies.
- **NEXT, Today and Later:**
  - NEXT is the open active step with the lowest `order`.
  - Today is up to 3 open active steps plus the steps done today.
  - Later is the rest, inactive left-notes included with the tag "from past you".
- **Area order:** priority rank first, then unranked areas in manual order. Archived areas are hidden.
- **Leave a next step:** `activeFrom = tomorrow`, at the top of the area, after earlier notes. Toast: "Saved for tomorrow".
- **Done:** hold 650 ms on NEXT, then a burst, the `Done` feel, and the toast "Done. One more vote for who you are becoming."
- **Dump types and colours:** Task `#3B82F6`, Idea `#FACC15`, Worry `#F472B6`, Note `#A78BFA`, Question `#34D399`.
- **Keyword match:** a whole word, case-insensitive, and the first area in area order wins. The offer reads "Move to {Area}?".
- **Copy** is verbatim from the web files, including:
  - "Today · max 3", "Hold to mark done"
  - "Leave a next step for future you", "Next step for later"
  - "Sorted. The rest can wait.", "Brain dump is clear"
  - "Empty. Your head is clear."
- **Quick capture:** tap opens the Dump it sheet; hold (650 ms) opens Settings (N4; until then it shows a toast "Settings come in the next build").

## Review Focus

1. **Every step in an area is done.** NEXT shows "All done for today", the hold button is hidden, and Today lists the done steps. Test in Task 2: `all done`.
2. **A brand-new area with no steps.** It shows "Write your first step below" and the add box takes focus. Test in Task 2: `empty area`.
3. **Items added from Home while a Sort is running.** They come after the current pass, and the count stays right. Test in Task 5: `items added mid-sort`.
4. **Archiving an area that has priorities and open steps.** It leaves To-do, the priorities and the Home card; its steps stay stored. Test in Task 3: `archive area`.
5. **The keyboard covers the add box on the M13.** The sheet and the page lift above the IME. Test in Task 2: `add box visible with ime`, by asserting the box's bounds are above the IME inset.

---

### Task 1: To-do section with the Areas / Brain dump switch

**Files:**
- Create: `screens/todo/TodoSection.kt`, `screens/todo/AreasGrid.kt`, `screens/todo/NewAreaSheet.kt`
- Test: `TodoSectionTest.kt`

**Interfaces:**
- `@Composable fun TodoSection(store, nav)`
  - A `Segmented` Areas | Brain dump, which writes `settings.todoTab`.
- `AreasGrid`:
  - a `GlassFolder` per area from `orderedAreas`, showing NEXT and progress
  - then the "Routines" folder ("Every day, no matter what")
  - then "New area"
- `Sheet.AreaNew`: name (32) and colour (`nextColor`). Toast: "Area added".
- [ ] **Step 1: Tests.**
  - `areas in priority order`
  - `tab persists`
  - `new area appears last`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): to-do section and new area`

### Task 2: Area page

**Files:**
- Create: `screens/todo/AreaPage.kt`, `screens/todo/StepRow.kt`, `screens/todo/StepMenuSheet.kt`
- Test: `AreaPageTest.kt`

**Interfaces:**
- `@Composable fun AreaPage(store, nav, id)`
- **Layout, top to bottom:**
  - the hero glow, with the area name
  - a link to the area's identity, which replaces the top page with `IdentityPage` (a crossfade, not a new level)
  - the NEXT card with the `HoldButton`
  - Today · max 3
  - Later
  - the add box (`Field`, 100) with "Add step"
  - "Leave a next step for future you"
- **Rows:**
  - A tap toggles open ↔ done-today.
  - A long press opens `Sheet.StepMenu(id)`: Edit step / Delete (Undo "Step deleted").
- [ ] **Step 1: Tests.**
  - `hold next marks done and shows toast`
  - `today shows at most 3 open`
  - `leave note hidden from next until tomorrow` (move the fake clock)
  - `long press edit step`
  - `delete step undo`
  - Review Focus: `all done`, `empty area`, `add box visible with ime`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone):** hold-done 5 times in a row. The burst and the sound don't stutter, and the save runs after the burst (the idle flush).
- [ ] **Step 6:** Commit. `feat(native): area page with hold to done, today and later`

### Task 3: Edit area

**Files:**
- Create: `screens/todo/EditAreaSheet.kt`
- Test: `EditAreaTest.kt`

**Interfaces:**
- `Sheet.AreaEdit(id)`: name, colour, keywords (comma-separated chips, each ≤ 32) and Archive.
- [ ] **Step 1: Tests.**
  - `keywords saved trimmed lowercase-insensitive`
  - Review Focus: `archive area`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): edit and archive area`

### Task 4: Routines page

**Files:**
- Create: `screens/todo/RoutinesPage.kt`
- Test: `RoutinesPageTest.kt`

**Interfaces:**
- `@Composable fun RoutinesPage(store, nav)`
  - It lists `routinesForToday`; a tap toggles (`On`/`Off` feel).
  - It has "Add a routine" (opens `RoutineEdit(null)`) and "Nothing today. Add a routine below."
  - A long press opens `RoutineEdit(id)`.
- [ ] **Step 1: Tests.**
  - `only today's routines`
  - `tick then next day unticked`
  - `add routine`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): routines page`

### Task 5: Brain dump, Sort it, quick capture

**Files:**
- Create: `screens/todo/DumpPane.kt`, `screens/todo/SortSheet.kt`, `screens/home/DumpItSheet.kt`, `ui/Fab.kt`
- Modify: `screens/home/HomeScreen.kt` (adds the Fab)
- Test: `DumpTest.kt`

**Interfaces:**
- `DumpPane`:
  - the input ("What's on your mind?" plus 5 type chips)
  - the list
  - "Sort it" with "{n} items · about {ceil(n/2)} min"
- `Sheet.Sort`:
  - It shows one item at a time, with the choices: each area ("Move to {Area}?" first when `suggestArea` matches), Notes, Bin, Keep.
  - When done: "Sorted. The rest can wait."
  - The pass list is fixed when the sheet opens.
- `Sheet.DumpIt`: the same input. It closes on add with the toast "In your brain dump".
- `Fab(onTap, onHold)`
- [ ] **Step 1: Tests.**
  - `add dump with type`
  - `sort to area adds last step`
  - `sort to notes adds note card`
  - `bin deletes with undo`
  - `keyword suggestion first`
  - `fab tap opens dump it`
  - Review Focus: `items added mid-sort`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone):** probe To-do → area open/close. Record in `docs/perf/m13.md`.
- [ ] **Step 6:** Commit. `feat(native): brain dump, sort it, quick capture (N2 done)`
- [ ] **Step 7:** Send Yash the APK: "To-do works. Try hold-to-done, leave a next step, the brain dump."
