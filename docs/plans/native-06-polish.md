# N6 Polish (Yash's N5 feedback) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (inline) with superpowers:test-driven-development.

**Goal:** Balanced folders with a clear gap to the close ring, and Home rows with no dark edges
(`native-06-yash-feedback.md`).

**Spec:** `docs/plans/native-06-yash-feedback.md` (Yash's words win), `STYLE-BIBLE.md`, picks from
`design/boards/n6/folders.html`.

## Global Constraints
- Simple, clean, symmetric. Keep the M13 budgets in `docs/perf/m13.md`; Home scroll must not get worse than N5.
- Visual changes are checked on the phone before each commit.

## Review Focus
1. All three folder grids (Compass, Identity, To-do areas) and nested folders use the same new shape.
2. The close ring gap is even on all four sides, and at font scale 1.15.
3. A Home row with exactly 4 items, and one with 5+, both look right; a row scrolled to its end shows its last item whole.

---

### Task 0: Picks (Yash): none of the board's options
Folder: same look, smaller (inset 12 dp, front 88 dp), ring 10 dp outside. Home rows: just no edge fade.

### Task 1: Balanced folder + ring gap (feedback 1, 2)
- `GlassFolder` (`ui/Look.kt`): inset 12 dp each side, front 88 dp; papers and photos unchanged. `NewFolder` matches.
- The zoom ring is drawn a fixed gap outside the folder (the tracked rect stays the folder).
- Tests: `folderSmallerThanTile`, `landRingHasGap`; `landRingMatchesFolder` stays.
- Commit `style(native): balanced folders`.

### Task 2: Home rows without dark edges (feedback 3)
- `FourRow` (`screens/home/HomeCards.kt`): remove the DstIn edge mask. Nothing else changes.
- Check: phone screenshot of both rows, edge items fully lit.
- Commit `style(native): clear Home rows`.

### Task 3: Phone pass and review
- Full JVM + device suites, Home scroll probe, recordings; final review; ask before push and PR.
