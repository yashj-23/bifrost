# plan-eng-review notes: docs/TECH-DESIGN.md (draft, before outside voice)

Scope Challenge: 1 doc reviewed; proposed new modules ~40 files (estimate). Complexity gate trips (8+ files), but the arrangement already is the smallest that keeps the feature list (domain / store / platform / feedback / nav / ui / screens). Scope accepted as-is.

## Section 1: Architecture
1. [CRITICAL] (9/10) TECH-DESIGN §5: "Undo keeps the previous `data` for 5 s after a delete." A tick or step done inside those 5 s is wiped by Undo. Fix: Undo re-inserts the deleted entity (and its order position) as an inverse operation.
2. [CRITICAL] (8/10) §6 animates `clip-path`, and the glass folders use `backdrop-filter` under a scaling layer. Owner's own rule (motion-and-sound.md rule 1): animate only transform and opacity; blur was the #1 lag cause. Fix: zoom via a ghost card that grows with transform scale, then cross-fade the page; while a layer animates, the layer underneath swaps blur for a solid tint. Also rules 5 and 6: pre-render on pointerdown; theme variables only on the layer.
3. [INFORMATIONAL] (8/10) §4.3: retry after a failed write could save an old snapshot over a newer one. Fix: single-flight writer that always serialises the latest state at write time.
4. [INFORMATIONAL] (7/10) §8.3 and §8.5: notifications for the next 7 days are computed by simulation, but the in-app pick happens on open, so they can disagree. Fix: store a 7-day `dailyPlan` schedule; the app uses it for today, notifications use the same rows.
5. [INFORMATIONAL] (7/10) §8.4: the ritual auto-opens on the first open of a day, which includes opening from the 21:30 reminder. Fix: auto-open only before 12:00; back = Skip.
6. Design-twice: shape B = normalised stores per entity with repositories. Shape A (one document) hides storage behind load/save. Pick A. Red flag 8 (hand-synced list): types.ts and schema.ts. Fix: types come from `z.infer`.

## Section 2: Code quality
7. [INFORMATIONAL] (7/10) §4.6: `<input accept="application/json,.json">`; some Android pickers label .json as octet-stream and grey it out. Fix: no accept filter; validate the content.
8. [INFORMATIONAL] (6/10) §8.2: photos from Samsung may be HEIC; createImageBitmap can fail. Fix: catch and toast "Couldn't read that photo".
9. [INFORMATIONAL] (7/10) §8.5: notification permission denied has no defined UI. Fix: the toggle stays off; a line explains, with an "Open Android settings" button.
10. [INFORMATIONAL] (9/10) §4.6 says "Zod strict mode, which drops unknown keys". Strict rejects; strip drops. Factual fix: use the default strip.
11. [INFORMATIONAL] (6/10) archived areas: the priorities, identities grouped by area and the Home To-do card must skip archived areas. Fix: an "Other" group for identities whose area is archived; tests.
12. [INFORMATIONAL] (6/10) `settings.ritualDoneOn` is state, not a setting. Move it to the top level.

## Section 3: Tests (see diagram in report)
Gaps to add: Undo after an intervening tick; the stale-write ordering; dailyPlan matches the notification text; the ritual time window; import of a file with a wrong MIME; a photo decode failure; flush on pause; day rollover while open; archived-area filtering.

## Section 4: Performance
13. [INFORMATIONAL] (7/10) Zustand: whole `data` is replaced per action; components must subscribe with selectors, or every screen re-renders on every tick.
14. [INFORMATIONAL] (6/10) A perf budget is missing: median 16.7 ms, worst ≤ 33 ms, no long tasks at 4× CPU throttle (motion-and-sound.md). Fix: add a Playwright perf script, run in step 9 and before release.
15. [INFORMATIONAL] (5/10) Zod validation of the full document on every load: about 22k check-in entries after 3 years. Fix: measure the load time in a test with a 3-year fixture; budget 300 ms.
