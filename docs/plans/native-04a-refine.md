# N4a Refinements (Yash's N3 feedback) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (inline) with superpowers:test-driven-development.

**Goal:** Make the app simpler and more finished, per Yash's list in `native-04-yash-feedback.md`, before N4's Settings
and Safety tasks. N4 Task 1 (Settings) then also gets the Archived list (feedback 5).

**Architecture:** Changes to existing screens only; one new piece is the Archived list in the Settings sheet (N4 Task 1).
Removing Play cards deletes `screens/player/`, `UiState.player`, `Nav.overlayOpen/closeOverlay` and their tests.

**Spec:** `docs/plans/native-04-yash-feedback.md` (Yash's words win over the web app where they differ), DESIGN.md.

## Global Constraints
- Simple, clean, symmetric; less text on screen. No new features beyond the list.
- Every change keeps the M13 budgets from `docs/perf/m13.md` (opens ≤ 120 ms lost, closes ≤ 15 ms lost warm).
- Visual changes are checked on the phone with screenshots before the commit.

## Review Focus
1. A tap on a card while its section is still zooming open opens the card (no lost tap, no stuck half-open page).
2. Two quick backs from three levels deep close two levels, ending on the right page, with no page left drawn.
3. Un-checking a check-in only works for today; yesterday's flower cannot be removed.
4. A routine hold released early does not tick it.
5. A restored (un-archived) area comes back with its steps and its priority dropped (not silently re-ranked).

---

### Task 1: Less text, no Play cards (feedback 1–3, 11, 17, 19)
- Remove the `intro` line from every section (`PageFrame` callers, To-do and its tabs, Brain dump) and the line under
  each folder's name (`GlassFolder.line`, every caller).
- Remove Play cards: Player, `UiState.player`, `openPlayer/closePlayer`, the ▶ button, the menu item, Nav overlay hooks,
  `PlayerTest`, `IconName.Play`.
- Tests: `sectionsShowNoIntro` (Identity, To-do, Overview, Playbook: the old intro copy does not exist);
  `folderTilesShowNoLine`; `noPlayAnywhere` (no "Play cards" in a folder page or its menu). Existing tests that assert
  intros or tile lines are updated.
- Commit `refactor(native): less text, no play cards`.

### Task 2: Every zoom can overlap (feedback 4)
- `Nav.push` while a page is opening: the opening jumps to its end and the new page opens at once.
- `Nav.pop` while the top is closing: that close ends at once and the next level starts closing.
- Tests (NavTest): `pushWhileOpeningOpens`, `backWhileClosingClosesNext` (Review Focus 1, 2).
- Phone: probe Identity → a folder tapped mid-open, and two quick backs. Lost frames recorded in m13.md.
- Commit `feat(native): taps and backs overlap any zoom`.

### Task 3: Priorities look (feedback 6–8)
- Clip the glow to the row's rounded shape; brighter, fuller area colours on the row (a gradient of the colour, not a
  dark tint); a cleaner rank number (tabular, lighter weight).
- Test: `priorityRowsClipGlow` (row draws inside its bounds: no node or layer bigger than the row). Phone screenshot.
- Commit `feat(native): brighter priorities`.

### Task 4: Folder page layout (feedback 9–10)
- Top of a folder page: two small, quiet, separate buttons, "New folder" and "Add cards". The card box shows only after
  "Add cards" (or when the folder already has cards). The bottom hint shows for 4.5 s after opening, then fades.
- Tests: `twoSmallChoices`, `addCardsOpensBox`, `hintFadesAfterOpen` (with the test clock).
- Commit `feat(native): cleaner folder page`.

### Task 5: Streaks (feedback 12–15)
- No border around today's flower; dots use Home's small, well-rounded squares; un-check today's check-in (same day
  only); the closing 30-day map shines as a whole instead of the white line.
- Tests: `uncheckToday`, `cannotUncheckYesterday` (Review Focus 3), `todayHasNoBorder` (no border node/tag).
- Commit `feat(native): streaks polish and same-day undo`.

### Task 6: Routines hold and brain dump input (feedback 16, 18)
- Routines tick by hold (the same hold bar as hold-to-done); on completion a soft glowing line runs around the row's
  border (like the closing folder's glow).
- Brain dump: the five type chips are hidden until the field gets focus, then rise in with a short stagger; the list sits
  clearly apart below.
- Tests: `routineTapDoesNotTick`, `routineHoldTicks`, `routineEarlyReleaseNoTick` (Review Focus 4), `chipsHiddenUntilFocus`.
- Phone: screenshots, probe the hold. Commit `feat(native): hold routines, calmer brain dump (N4a done)`.

Then N4's own Tasks 1–6 (`native-04-settings-safety.md`); Task 1 adds an "Archived" list (areas, identities, routines,
each with Restore; Review Focus 5, test `restoreArchivedArea`).
