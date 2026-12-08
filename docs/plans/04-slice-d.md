# Slice D: Overview, Playbook and Morning Ritual Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:**
- **Overview:** Priorities, Notes, your own folders, and Add
- **Playbook:** folders and cards with pins and a new folder; the "Before you start" chip, rotated once a day per area; the stored 7-day daily plan
- **Morning ritual:** it opens on its own before noon, and the areas you pick drive the Home To-do card
- **Home:** the Overview and Playbook cards

**Architecture:** pure `domain/overview.ts`, `domain/playbook.ts` and `domain/ritual.ts`. The rotation stamps happen in **actions** that run on screen entry, never during render.

**Tech Stack:** as in plan 01.

**Spec:** [TECH-DESIGN.md](../TECH-DESIGN.md) §3.1, §8.3, §8.4. [APP-GUIDE.md](../APP-GUIDE.md) §4b, §9, §11, §12.

## Scope cuts (Yash, 2026-12-08, "keep the app simple")

These override the tasks below:
- **Cut:** pinning Playbook cards to areas, `rotatePin`/`pinnedCardFor`, and the "Before you start" chip on the area page (Task 2 pin parts, Task 3 chip). Cards have no "Show it inside" row.
- **Cut:** the ritual's "Where will you work today?" step and `setRitualAreas`. The ritual is 3 steps: who you are, Remember (today's cards; skipped when none), Your first move (`homeTodoArea`'s NEXT) → Start.
- **Cut:** "Link it to" identity chips on Overview cards and their colour line.
- **Changed:** the ritual never opens by itself. A "Morning" entry on Home opens it; `shouldAutoOpen` is not built. Skip/back close it; Start sets `doneOn`.
- **Kept:** own Overview folders (+ Add with New folder / New note), Priorities, Notes, Playbook folders and cards, the 7-day daily plan, the Home Overview and Playbook cards.

## Global Constraints

- **The daily plan:**
  - It covers today plus 6 days, made by `planDays(s, today, 7)`. Days already planned are kept; a planned card that was deleted is dropped from its day (that day is not refilled); days before today are pruned.
  - Each new day gets `settings.dailyCount` Playbook cards. The pick goes oldest `lastPlannedOn` first (never-planned first), then `folder order`, then `card order`. The picked cards are stamped with that day.
  - With fewer cards than `dailyCount`, all of them are used and the day isn't padded.
- **The "Before you start" chip:**
  - It shows the cards pinned to this area or to `'all'`.
  - On the first area open of the day (`pinSeen[areaId] !== today`), it picks the oldest `lastPinnedOn` and stamps it, together with `pinSeen`. Other opens that day show `pinnedCardFor(s, areaId)`, the card stamped most recently for that area.
- **The ritual:**
  - It auto-opens when the hour < `settings.ritualUntilHour` (12), `ritual.doneOn !== today`, and the app wasn't opened from the night notification.
  - Back = Skip. Skip does not set `doneOn`, but the ritual won't auto-open again that day (`ritual.day = today`).
- **Built-in folders:** Overview "Priorities" (kind `priorities`) and "Notes" (kind `notes`) can't be deleted or renamed.
- **Copy:**
  - "Write a note…", "Write a new card…", "Write a card…", "Card added"
  - "Tap a card to edit it, pin it to an area, or delete it."
  - "Show it inside", "All areas", "Link it to", "General"
  - "New folder", "New note", "Add to priorities", "Before you start", "Skip", "Start"
  - the ritual headings "Who you are today", "Remember", "Where will you work today?", "Your first move"

## Review Focus

1. **The Playbook has 0 or 1 cards:** the Home Playbook card shows "Add your first card", the ritual skips step 2, and the daily plan is empty or holds 1 card with no crash. Test in Task 2, `few cards`.
2. **The card picked for today is deleted:** Home and the ritual drop it, and the notification text is re-planned only for future days. Test in Task 2, `deleted planned card`.
3. **An area pinned to no cards:** the chip is hidden. Test in Task 3, `no pins`.
4. **Opening the app at 11:59 and again at 12:01:** the ritual opens once, and never after noon. Test in Task 4, `time window`.
5. **Deleting an own folder with 12 cards, then Undo after adding a note elsewhere:** the folder and all 12 cards come back, and the new note survives. Test in Task 1, `folder undo`.

---

### Task 1: Overview domain

**Files:**
- Create: `src/domain/overview.ts`
- Test: `src/domain/overview.test.ts`

**Interfaces:**
- Produces:

```ts
movePriorityUp(s, areaId): AppState            // no-op at #1
setPriorityLine(s, areaId, line): AppState     // clamp 100
addPriority(s, areaId, line = ''): AppState    // appended last; ignores archived or duplicate
removePriority(s, areaId): AppState
addCard(s, folderId, text, now, opts?: { identityId?: Id | null; pinAreaIds?: Id[] | 'all' }): AppState  // newest first (order = min - 1)
editCard(s, id, patch: Partial<Pick<Card,'text'|'identityId'|'pinAreaIds'>>): AppState
addFolder(s, section: 'overview' | 'playbook', name, color): AppState     // kind 'cards'
editFolder(s, id, patch: Partial<Pick<Folder,'name'|'color'>>): AppState  // no-op on built-ins
removeFolderWithUndo(s, id): { state; undo: (later: AppState) => AppState }  // removes folder + its cards; refuses built-ins
mainLine(text: string): string                 // first non-empty line
```

**Tests:**
- `move up swaps with previous`.
- `add ignores duplicates and archived`.
- `remove`.
- `card newest first`.
- `mainLine`.
- `built-in folder can't be renamed or removed`.
- `folder undo`: remove a folder with 12 cards → add a note in Notes in `later` → undo → the folder and its 12 cards are back in their order, and the new note is kept.

**Commit:** `feat(domain): overview priorities, cards and folders`

---

### Task 2: Playbook domain: pins and daily plan

**Files:**
- Create: `src/domain/playbook.ts`
- Test: `src/domain/playbook.test.ts`

**Interfaces:**
- Produces:

```ts
playbookCards(s): Card[]                                   // cards in playbook folders, folder order then card order
planDays(s, today, days = 7): AppState
todaysCards(s, today): Card[]                              // from dailyPlan, missing ids skipped
rotatePin(s, areaId, today): AppState                      // stamps once per day per area
pinnedCardFor(s, areaId): Card | null                      // the most recent lastPinnedOn among the area's pinned cards
```

**Tests:**
- `plans 7 days with dailyCount cards each`.
- `never-planned first, then oldest`.
- `keeps already planned days` (running it twice gives the same output).
- `prunes past days`.
- `every card comes back`: 9 cards, 3 a day → over 3 days each card appears exactly once.
- `few cards`: 1 card → each day holds that 1 card; 0 cards → days with `[]`.
- `deleted planned card`: delete a card in today's plan → `todaysCards` skips it, and `planDays` doesn't refill already planned days.
- `rotatePin stamps once a day`: 2 opens on the same day → the same card; the next day → the next oldest.
- `no pins` → `pinnedCardFor` returns null.
- `'all' pins show in every area`.
- `pin stamps don't affect daily planning` (separate fields).

**Commit:** `feat(domain): playbook daily plan and once-a-day pin rotation`

---

### Task 3: Playbook section, folder page and Before-you-start chip

**Files:**
- Create: `src/screens/playbook/PlaybookSection.tsx`, `src/screens/cards/CardsPage.tsx` (shared by Playbook folders, Notes and own Overview folders), `src/screens/cards/CardSheet.tsx`, `src/screens/cards/FolderSheet.tsx`
- Modify: `src/screens/todo/AreaPage.tsx` (the chip), `src/screens/todo/AreaPage` entry effect (calls `act(rotatePin)` once on mount)
- Test: `src/screens/cards/CardsPage.test.tsx`, `src/screens/playbook/PlaybookSection.test.tsx`, `src/screens/todo/AreaPage.pin.test.tsx`

**Build:**
- [ ] **PlaybookSection:** a `GlassFolder` per playbook folder (count + newest main line), plus the dashed **New folder** (→ `FolderSheet`: name + colour).
- [ ] **CardsPage** (one component, configured by its folder kind; the prototype's `wireCards`):
  - the write field at the top, then cards showing **only their main line**, with a colour line for linked identities on Overview cards
  - tapping a card → `CardSheet`: the text area, then a chip row ("Show it inside": All areas + each area, multi-select for playbook; or "Link it to": General + each identity for overview), then Delete (Undo toast) and Save
  - own folders get a pen button → `FolderSheet` (rename, recolour, delete with confirm + Undo)
- [ ] **The chip on AreaPage:** a lightning icon + `pinnedCardFor` main line under "Before you start".

**Tests:**
- `add card shows main line only`.
- `edit pins`.
- `delete with undo`.
- `new playbook folder`.
- `chip shows the area's pinned card`.
- `opening the area twice the same day shows the same card` (the act spy is called once per day).
- `no pins` → no chip.
- axe check.

**Commit:** `feat(screens): playbook folders, shared cards page, Before you start chip`

---

### Task 4: Ritual domain

**Files:**
- Create: `src/domain/ritual.ts`
- Test: `src/domain/ritual.test.ts`

**Interfaces:**
- Produces: `shouldAutoOpen(s, now: Date, today, source: 'launch' | 'resume' | 'notification-night' | 'notification-morning'): boolean`, `setRitualAreas(s, today, areaIds): AppState`, `finishRitual(s, today): AppState` (`doneOn = today`), `skipRitual(s, today): AppState` (`day = today`, `doneOn` unchanged).

**Tests:**
- `time window`: 11:59 → true; 12:01 → false.
- `not after done today`.
- `not after skip today`.
- `night notification never opens it`.
- `morning notification opens within window`.
- `new day resets`.
- `areas stored for today only`, so `homeTodoArea` (plan 02) uses them today and ignores them tomorrow.

**Commit:** `feat(domain): morning ritual rules`

---

### Task 5: Ritual screen

**Files:**
- Create: `src/screens/ritual/Ritual.tsx`
- Modify: `src/App.tsx` (on boot and resume: `planDays`, then `shouldAutoOpen` → `ui.ritualOpen`), `src/screens/home/Home.tsx` (the menu entry "Morning")
- Test: `src/screens/ritual/Ritual.test.tsx`

**Build:**
- [ ] A full-screen overlay above Home (not a stack level), with 4 steps and a fade or slide between them (transform only):
  1. the "I am" lines of the onHome identities
  2. `todaysCards`; skipped if there are none
  3. area chips, multi-select
  4. "Your first move": the NEXT of the first picked area (or `homeTodoArea`) → **Start** (`finishRitual`, toast "Go.") → Home
- [ ] **Skip** on every step; back = Skip.

**Tests:**
- `walks 4 steps and lands on Home`.
- `skip closes without done`.
- `back skips`.
- `no cards skips step 2`.
- `chosen areas drive the Home To-do card`.
- axe check.

**Commit:** `feat(screens): guided morning ritual`

---

### Task 6: Overview section, Priorities page and Add

**Files:**
- Create: `src/screens/overview/OverviewSection.tsx`, `src/screens/overview/PrioritiesPage.tsx`, `src/screens/overview/AddSheet.tsx`
- Test: `src/screens/overview/OverviewSection.test.tsx`, `src/screens/overview/PrioritiesPage.test.tsx`

**Build:**
- [ ] **Section:** the Priorities folder (amber; line = "Study · Coding · Gym"), the Notes folder (lavender; count + newest line), the own folders, and the dashed **Add** → `AddSheet` with 2 big choices: New folder (→ `FolderSheet`) and New note (a text field → Notes).
- [ ] **PrioritiesPage:** ranked rows with a big number, the area colour edge, the name and the line; an ↑ button; tapping a row → a sheet to edit the line or **Remove**; "Add to priorities" chips for the areas not ranked yet.
- [ ] Notes and own folders open `CardsPage` (Task 3).

**Tests:**
- `move up reorders and To-do folders follow`.
- `remove and re-add`.
- `add note from Add sheet lands in Notes`.
- `new own folder opens with pen button`.
- axe check.

**Commit:** `feat(screens): overview with priorities, notes and own folders`

---

### Task 7: Home Overview and Playbook cards, slice D e2e

**Files:**
- Modify: `src/screens/home/Home.tsx`
- Create: `tests/e2e/slice-d.spec.ts`
- Test: `src/screens/home/Home.playbook.test.tsx`

**Build:**
- [ ] The Overview card shows only the big silver word "Overview".
- [ ] The Playbook card shows today's first planned card's main line (or "Add your first card").

**Tests:**
- unit: `playbook card shows today's first card`.
- e2e `ritual morning`: set the clock to 08:00 → launch → the ritual → pick Gym → Start → the Home To-do card shows Gym's NEXT; relaunch the same day → no ritual.
- e2e `priorities reorder`: Overview → Priorities → ↑ on Gym → To-do shows Gym as #2.
- e2e `pin card to area`: Playbook → Rules → new card → pin it to Study → open Study → the chip shows it (if it's the oldest) or, the next day, rotates in.
- e2e `daily plan rotates`: move the clock across 3 days → the Home Playbook card changes each day.
- Run `test:perf` and the contact sheet vs the prototype (overview, priorities, notes, playbook, folder page).

**Done when:**
- Everything is green and the visuals match.
- The CI APK installs over the previous one.
- Then run senior-dev-review on Slice D.

**Commit:** `feat: home overview and playbook cards + slice D e2e`
