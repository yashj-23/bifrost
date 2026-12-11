# N5 Polish (Yash's N4 feedback) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (inline) with superpowers:test-driven-development.

**Goal:** Make the app smoother and more refined, per Yash's 10-point list in `native-05-yash-feedback.md`.

**Architecture:** Changes to existing screens only. No new features. Colour picks (Task 0) come first because Tasks 2
and 5 use them.

**Spec:** `docs/plans/native-05-yash-feedback.md` (Yash's words win), `STYLE-BIBLE.md`, the glow reference
`design/boards/n5/streak-glow-ref.jpg`.

## Global Constraints
- Simple, clean, symmetric. No blue or purple in the accents Yash named (folder switch, new-card +, brain-dump ring).
- Every change keeps the M13 budgets from `docs/perf/m13.md` (opens ≤ 120 ms lost, closes ≤ 15 ms lost warm).
- Visual changes are checked on the phone (screenshots or screen recording) before the commit.
- Data is never removed: item 4 hides the "Old emotions to drop" list from the screen; `lists.drop` stays in the
  document and in backups.

## Review Focus
1. Home scroll stays smooth with 3-year data (`backup-3year.json`), not only with the seed.
2. Identity photo buttons: a photo pick that is still running when the buttons hide still lands; TalkBack can still
   reach "Add your photo" / "Remove photo" after they hide (custom actions on the photo ring).
3. A folder grid with an odd number of tiles and long names still lays out at the new, taller tile height and at
   font scale 1.15.
4. The streak back-shine and folder close ring line up at font scale 1.15 and on a card that was scrolled half
   off-screen.
5. Glow on checked squares does not cost Streaks scroll time (it was 31 ms median in N4: must not get worse).

---

### Task 0: Colour and glow picks (design, Yash chooses)
- Board `design/boards/n5/colors.html` (app-design-studio): options for (a) the accent that replaces blue on the folder
  switch and the new-card +, (b) the brain-dump ring (no blue/purple), (c) the streak-check glow, each drawn with the
  real screens. One ★ suggestion per row. Picks go into `STYLE-BIBLE.md`.
- Stop: wait for Yash's picks (design pick, per the standing rule).

### Task 1: Smooth Home scroll (feedback 1)
- Measure first: SPIKE probe scroll on Home (seed and 3-year data), and a frame trace of one fling, to see which card
  draw costs the most (`GlowCard`'s glow, the identity photo rings, Streaks' mini grid).
- Fix the cause found, e.g. draw each card's glow once into a cached layer (`cached()`), so a scroll only moves layers.
- Test: `HomeDrawsCachedWhileScrolling` (or the probe numbers) and the visual tests stay green. Target on the M13:
  median ≤ 20 ms, ≤ 10 % janky frames. Record in `docs/perf/m13.md`.
- Commit `perf(native): smooth home scroll`.

### Task 2: Accent colours (feedback 2, 3, 8)
- `FolderSwitch` (Teal/Sky knob) and the new-card + button (CardsPage) use the Task 0 pick.
- `DumpPane` `RING` and `ADD` use the Task 0 ring pick.
- Tests: existing FolderSwitch/Dump tests stay green; phone screenshots.
- Commit `style(native): refined accents`.

### Task 3: Identity edit and photo buttons (feedback 4, 5)
- `LISTS` (IdentitySheets) shows 4 lists; "Old emotions to drop" is gone from the edit sheet and any reading sheet.
- `PhotoButtons`: shown when the identity page opens, fade out after 4 s (opacity only, 300 ms); hidden buttons take
  no taps. TalkBack keeps both actions as custom actions on the ring.
- Tests: `editHasNoOldEmotions` (doc keeps `lists.drop`), `photoButtonsHideAfter4s`, `photoActionsStayForTalkBack`.
- Commit `feat(native): calmer identity page`.

### Task 4: Folders: taller tiles, symmetric close (feedback 6, 7)
- `GlassFolder`: taller front (about square: tile height close to its width at 2 per row), checked at font 1.15.
- The close/land ring tracks the folder itself, not the glow room below it (`body` height includes `GLOW`), so the ring
  sits evenly on all four sides.
- Tests: `folderTileNearlySquare` (height ≥ 0.8 × width), `landRingMatchesFolder` (tracked rect = visible folder rect).
- Commit `fix(native): square folders, even close ring`.

### Task 5: Streaks: glowing checks, whole-card back shine (feedback 9, 10)
- `DotGrid`: a checked square gets a soft halo in its colour (pick from Task 0; reference image), drawn once per grid
  in a cached draw, not per frame.
- `StreakCard`: `track(...)` moves to the whole card (title, grid and Check in), so the back shine covers all of it;
  the shine is refined (even edge, soft centre).
- Tests: `streakShineCoversWholeCard` (tracked rect = card bounds); Streaks scroll probe not worse than N4.
- Commit `feat(native): glowing streak checks`.

### Task 6: Phone pass and APK
- Full JVM + device suites; M13 timings; screen recordings of each item for Yash. Then ask before push, PR or release.
