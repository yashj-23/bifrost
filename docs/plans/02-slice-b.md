# Slice B: To-do Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** the whole To-do side works on real data. It covers:
- the Areas ⇄ Brain dump switch
- area folders sorted by priority
- the area page: NEXT + hold to mark done, Too big?, Today ≤ 3, Later, leave a next step
- New area, Routines, the brain dump with Sort it, and the Home FAB "Dump it"
- the Home To-do card

**Architecture:** pure functions in `domain/areas.ts`, `domain/routines.ts` and `domain/dump.ts`. Memoised selectors in `store/selectors.ts`. The screens in `screens/todo/` only call `act(...)` and read selectors.

**Tech Stack:** as in plan 01.

**Spec:** [TECH-DESIGN.md](../TECH-DESIGN.md) §3.1, §5, §8.1. [APP-GUIDE.md](../APP-GUIDE.md) §4 (FAB), §5a–5d, §12.

## Global Constraints

- **NEXT** = the open step with `activeFrom` empty or ≤ today, with the lowest `order`.
  - Today = the open active steps ranked 1–3, plus the steps with `doneOn === today`.
  - Later = the rest of the open steps (inactive left-notes included, with their tag).
- **Area order:** by priority rank; unranked areas follow in their manual order; archived areas are hidden everywhere.
- **The ritual's areas sort first for that day** (`ritual.day === today`). That field is written in plan 04; read it here.
- **Leave a next step** sets `activeFrom = addDays(today, 1)`, `origin: 'leftNote'`, `order = min(order) - 1`. Several notes keep the order they were written in: each new note goes after the earlier notes and before the other steps.
- **Too big?** sets `origin: 'smaller'` and `order` = midway between the previous step and NEXT (or NEXT − 1). It is active today.
- **Dump types and colours:** Task `#3B82F6`, Idea `#FACC15`, Worry `#F472B6`, Note `#A78BFA`, Question `#34D399`.
- **Keyword match:** whole word, case-insensitive. It ties to the first area in area order.
- **Copy, from the prototype:**
  - "Done. One more vote for who you are becoming."
  - "Too big? Make it smaller", "What's a 2-minute version?", the quick ideas "Just open it" / "Do the first line only" / "Set a 5-minute timer" / "Read it once, slowly", "Use this"
  - "Leave a next step for future you", "Sorted. The rest can wait.", "Sort it", "{n} items · about {ceil(n/2)} min"
  - the tag "from past you"

## Review Focus

1. **Every step in an area is done:** NEXT shows "All done for today", the hold button is hidden, and Today lists the done steps. Test in Task 1, `all done`.
2. **An area with no steps, a new area:** "Write your first step below", and the add box focuses. Test in Task 6, `empty area`.
3. **Sort it with items added from Home during the sort:** the new items show up after the current pass, and the count stays right. Test in Task 9, `items added mid-sort`.
4. **Archiving an area that has priorities, open steps and a pinned card:** it disappears from To-do, the priorities and the Home card; its steps stay stored. Test in Task 3, `archive area`.
5. **Unticking a step done yesterday:** it isn't possible from Today (yesterday's done steps are hidden), so nothing changes. Test in Task 1, `done yesterday is hidden`.

---

### Task 1: Area step logic

**Files:**
- Create: `src/domain/areas.ts`
- Test: `src/domain/areas.test.ts`

**Interfaces:**
- Produces:

```ts
nextStep(s: AppState, areaId: Id, today: DayKey): Step | null
todaySteps(s, areaId, today): Step[]        // done-today + up to 3 open active, in order
laterSteps(s, areaId, today): Step[]
progress(s, areaId, today): { done: number; total: number }   // total = done-today + open active in Today
markDone(s, stepId, today): AppState
toggleStep(s, stepId, today): AppState      // open ↔ done-today only
addStep(s, areaId, text, today, where: 'end' | 'top'): AppState
makeSmaller(s, areaId, text, today): AppState
leaveNote(s, areaId, text, today): AppState
editStep(s, stepId, text): AppState
// delete: removeWithUndo(s, 'steps', id) from plan 01
```

**Tests:**
- `next is lowest open active order`.
- `today has at most 3 open`, plus the steps done today.
- `later holds the rest`.
- `all done` → `nextStep` returns null and `progress` = `{done: n, total: n}`.
- `done yesterday is hidden from today and later`, but still in `s.steps`.
- `markDone moves next forward`.
- `makeSmaller becomes next, big step right after`.
- `leaveNote is not next today, is next tomorrow`, with `origin 'leftNote'`.
- `two notes keep write order`.
- `addStep end vs top`.
- `text is clamped to 100`: domain functions clamp quietly with `clampText` as a safety net. The visible cut and its toast happen earlier, in `Field` (plan 01 Task 14).

**Commit:** `feat(domain): area steps — next, today, later, smaller, leave a note`

---

### Task 2: Priority order and area management

**Files:**
- Modify: `src/domain/areas.ts`
- Test: `src/domain/areas.order.test.ts`

**Interfaces:**
- Produces: `orderedAreas(s, today): Area[]`, `rankOf(s, areaId): number | null` (1-based), `addArea(s, name, color, today): AppState`, `editArea(s, id, patch: Partial<Pick<Area,'name'|'color'|'icon'|'keywords'>>)`, `archiveArea(s, id)`, `homeTodoArea(s, today): Area | null` (the first ritual area, else priority #1, else the first area).

**Tests:**
- `ranked first in rank order, unranked after in manual order`.
- `ritual areas first today only`: `ritual {day: today, areaIds: [gym]}` → gym first; with `day` yesterday → the normal order.
- `archive area`:
  - it is gone from `orderedAreas` and its priority is removed
  - `homeTodoArea` skips it
  - its steps remain in `s.steps`
  - its pinned cards keep their other pins (`pinAreaIds` minus this id)
- `addArea uses nextColor and seeds no steps`.
- `name clamped to 32`.

**Commit:** `feat(domain): priority-ordered areas, add, edit, archive`

---

### Task 3: Routines

**Files:**
- Create: `src/domain/routines.ts`
- Test: `src/domain/routines.test.ts`

**Interfaces:**
- Produces: `activeToday(r: Routine, today): boolean`, `routinesForToday(s, today): Routine[]`, `isTicked(s, routineId, day): boolean`, `toggleRoutine(s, routineId, today): AppState`, `addRoutine(s, name, color, days = [0..6])`, `editRoutine`, `archiveRoutine`, `routineProgress(s, today): {done, total}`.

**Tests:**
- `toggle adds and removes today` in `routineLog`.
- `not active on a day off`: `days [1..5]` on a Sunday → excluded from the list.
- `resets by itself`: ticked yesterday → `isTicked(today)` is false.
- `progress counts only active routines`.
- `log stays sorted and unique` (double toggle-on is impossible through the UI, but a duplicate in the input is cleaned).

**Commit:** `feat(domain): daily routines with active days`

---

### Task 4: Brain dump and Sort it

**Files:**
- Create: `src/domain/dump.ts`
- Test: `src/domain/dump.test.ts`

**Interfaces:**
- Produces: `addDump(s, text, type, now): AppState`, `suggestArea(text: string, areas: Area[]): Area | null`, `sortItem(s, itemId, target: { kind: 'area'; areaId: Id } | { kind: 'notes' } | { kind: 'bin' } | { kind: 'keep' }, today): AppState`, `TYPES: Record<DumpType, string>` (the colours from Global Constraints).

**Tests:**
- `add puts newest first`.
- `suggestArea matches whole words`: "solve PYQ 2023" → Study; "recode" → no match for "code".
- `case-insensitive`.
- `no keywords → null`.
- `sort to area` → a new step at the end of that area's Later, and the item is removed.
- `sort to notes` → a card in the Notes folder with `identityId null`.
- `bin` removes the item; `keep` leaves it.

**Commit:** `feat(domain): brain dump with keyword suggestions`

---

### Task 5: Selectors for To-do

**Files:**
- Create: `src/store/selectors.ts`
- Test: `src/store/selectors.test.ts`

**Interfaces:**
- Produces hooks:
  - `useOrderedAreas()`
  - `useAreaView(areaId)` → `{ area, next, today, later, progress, identity, pin }`, where `identity` = the first identity of that area that isn't archived, and `pin` = null until plan 04
  - `useRoutinesToday()`
  - `useDump()`
  - `useHomeTodo()` → `{ area, next, boxes: {area, done, total}[] }`, with 4 boxes in area order
- Each hook is memoised on its input slices (`useShallow` or a small memo keyed on `data.steps`, `data.areas`, `today`).

**Tests:**
- `same inputs → same reference`: call twice and compare with `toBe`.
- `tick elsewhere doesn't change area view reference`: changing `checkins` leaves `useAreaView` with the same reference.
- `home todo uses homeTodoArea`.

**Commit:** `feat(store): memoised To-do selectors`

---

### Task 6: To-do section (level 2) and New area

**Files:**
- Create: `src/screens/todo/TodoSection.tsx`, `src/screens/todo/NewAreaSheet.tsx`, `src/screens/todo/AreasGrid.tsx`
- Test: `src/screens/todo/TodoSection.test.tsx`

**Build:**
- [ ] The `Segmented` switch reads "Areas" | "Brain dump · {n}" and remembers its choice in `settings.todoTab`.
- [ ] The Areas side: the hint "Sorted by your priorities. Each area shows only its next step.", then `GlassFolder` per area showing count `#{rank} · {done}/{total}` and line = NEXT text. Then the Routines folder (green `#22C55E`, "Every day, no matter what", `{done}/{total}`). Then the dashed **New area** folder.
- [ ] **New area sheet:** name (max 32) + `Swatches` (default `nextColor`) + Create. It pushes nothing and toasts "Area added".
- [ ] Touching a folder fans out its papers (`:active` transform), as in the prototype.
- [ ] **EditAreaSheet** (`src/screens/todo/EditAreaSheet.tsx`): it opens from a pen button in the area page's TopBar. It holds name (32), colour `Swatches`, keywords (comma-separated chips, max 10) and **Archive area** (with the confirm "Archive {name}? Its steps are kept.") → `editArea` / `archiveArea`.

**Tests:**
- `folders follow priority order and show rank`.
- `switch remembers the tab` (state).
- `brain dump count in the tab label`.
- `new area appears with the first free colour`.
- `edit area renames, recolours, sets keywords`; `archive hides the folder and pops back`.
- `empty area` (created new) → opening it shows "Write your first step below" and focuses the add field.
- axe check.

**Commit:** `feat(screens): To-do section with priority-sorted folders and New area`

---

### Task 7: Area page (level 3)

**Files:**
- Create: `src/screens/todo/AreaPage.tsx`, `src/screens/todo/TooBigSheet.tsx`
- Test: `src/screens/todo/AreaPage.test.tsx`

**Build** (APP-GUIDE §5b, from top to bottom):
1. **Hero:** the title, the glow in the area colour, the segmented progress bar (one segment per Today step), and the linked identity's photo + "I am" line. Tapping that line pushes nothing in this slice; plan 03 wires it to the identity page.
2. **"Before you start" chip:** hidden until plan 04.
3. **NextCard:** the text, then `HoldButton` "Hold to mark done", then the quiet "Too big? Make it smaller".
4. **Today · max 3:** step rows, tap to toggle.
5. **"Later · {n} more":** a folded row; it unfolds with a stagger and shows the "from past you" tags.
6. **The leave-a-next-step field** + a save button, with the toast "Saved for tomorrow".
7. **The add-step field** at the bottom.

**Hold done:** `act(markDone, 'important')` → `burst(nextCard, area.color)` → `feedback.play('done')` → the toast copy.

**Tests:**
- `hold marks next done and shows the toast`.
- `next slides to the following step`.
- `tap a today row toggles it`.
- `later unfolds`.
- `too big sheet: pick 'Just open it' → becomes NEXT`.
- `too big custom text`.
- `leave a note → not NEXT now, toast shown`, and with `today` moved by +1 it is NEXT with the tag.
- `delete a step via long-press menu → Undo restores it` (Undo toast action); the long-press menu has "Edit" and "Delete".
- `all done` → "All done for today", and the hold button is absent.
- axe check.

**Commit:** `feat(screens): area page with hold to mark done, Too big?, Today and Later`

---

### Task 8: Routines page (level 3)

**Files:**
- Create: `src/screens/todo/RoutinesPage.tsx`, `src/screens/todo/RoutineSheet.tsx`
- Test: `src/screens/todo/RoutinesPage.test.tsx`

**Build:**
- [ ] TopBar "Routines" / "Every day". A step row per routine active today, in its colour; tap to tick, with the `on` and `off` feedback.
- [ ] The add field at the bottom. Long-press → the sheet: name, colour, the days of the week (7 chips), Archive.

**Tests:**
- `shows only today's routines`.
- `tick and untick`.
- `edit days hides it on a day off`.
- `archive removes it`.
- axe check.

**Commit:** `feat(screens): routines page with active days`

---

### Task 9: Brain dump side, Sort it, and Home "Dump it"

**Files:**
- Create: `src/screens/todo/DumpPane.tsx`, `src/screens/todo/SortSheet.tsx`, `src/screens/home/DumpItSheet.tsx`
- Modify: `src/screens/home/Home.tsx` (wire the FAB)
- Test: `src/screens/todo/DumpPane.test.tsx`, `src/screens/todo/SortSheet.test.tsx`

**Build:**
- [ ] **DumpPane:** the intro "Anything that pops into your head. Get it out, sort it later.", the field "What's on your mind?" (its colour is the chosen type), the type chips, the **Sort it** button with "{n} items · about {m} min", then the rows with a type badge.
- [ ] **SortSheet:** it shows "{i} of {n} · where does this go?" with the item in big text. If `suggestArea` finds an area, it shows the suggested chip first: "Move to {Area}?". Then a chip per area ("{Area} · later"), Notes, Bin it and Keep for now. It goes through a fixed **snapshot of the item ids** taken when it opens. At the end: `feedback.play('done')` + "Sorted. The rest can wait."
- [ ] **DumpItSheet** (from the Home FAB): the same field + type chips → `addDump` → close → toast "In your brain dump".

**Tests:**
- `add with type`.
- `sort routes each choice` (area, notes, bin, keep).
- `suggestion chip appears and moves to Study`.
- `items added mid-sort`: open Sort, add an item through the store → the pass still ends after the original n items; the new item stays in the dump; the next "Sort it" shows it.
- `FAB opens Dump it and adds to the dump`.
- axe check on both.

**Commit:** `feat(screens): brain dump, Sort it with suggestions, Home Dump it`

---

### Task 10: Home To-do card and slice B e2e

**Files:**
- Modify: `src/screens/home/Home.tsx`
- Create: `tests/e2e/slice-b.spec.ts`
- Test: `src/screens/home/Home.todo.test.tsx`

**Build:**
- [ ] The To-do card shows the big NEXT of `homeTodoArea` + the 4 area boxes "{done}/{total}" with thin bars, as in the prototype.

**Tests:**
- unit: `home card shows next of priority #1` and `updates after done`.
- e2e `finish a NEXT step`: Home → To-do → Study → hold the button for 800 ms → the toast is visible → the NEXT text changed → back twice → the Home card shows the new NEXT.
- e2e `brain dump to area`: FAB → type "solve PYQ 2023" → To-do → Brain dump → Sort it → "Move to Study?" → Study's Later contains it.
- e2e `leave a note shows tomorrow`: leave a note → `page.clock` +1 day → reload → NEXT = the note with "from past you".
- e2e `reload keeps a ticked routine`.
- Run `test:perf` (the zoom into an area page) and the contact sheet of the To-do section, area page, routines and brain dump vs the prototype.

**Done when:**
- Everything is green and the visuals match.
- The push (ask first) gives a CI APK that installs over the previous one.
- Then run senior-dev-review on Slice B.

**Commit:** `feat: home To-do card + slice B e2e`
