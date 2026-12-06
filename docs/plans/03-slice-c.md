# Slice C: Identity and Streaks Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:**
- **Identity:** identities with the 4 daily ticks, the photo ring, the flower calendar, the edit sheet and new identity
- **Streaks:** real streak maths, the Streaks grids (Dots/Flowers, routines included), the big streak page, and the Home Identity card with "Day N"

**Architecture:**
- `domain/identities.ts` and `domain/streaks.ts` are pure, and the streak maths is the most tested code in the app.
- Photos are resized in `screens/identity/photo.ts` and stored as blobs through `store/photos.ts`.

**Tech Stack:** as in plan 01.

**Spec:** [TECH-DESIGN.md](../TECH-DESIGN.md) §3.1, §8.2. [APP-GUIDE.md](../APP-GUIDE.md) §4 (Identity card), §6, §7, §8.

## Global Constraints

- **Ticks:** the order is Thought, Choice, Behavior, Feeling. A day's level = the number of true ticks (0–4).
- **What a counting day is:** a day counts when its level ≥ `streakMinTicks`, and only days on or after the identity's `createdAt` day count.
- **Current streak:** the run ending today, or the run ending yesterday if today doesn't count yet.
- **Routines:**
  - level = 4 if ticked, else 0
  - days not in `days` are skipped: they neither count nor break the run
  - a routine counts only from its `createdAt` day (Routine has `createdAt` in the schema; see TECH-DESIGN §3.1)
- **Growth stage names** (prototype `GROW`): Slipped, 1 · sprout, 2 · leaves, 3 · bud, 4 · bloom. The `g0`–`g4` SVG symbols are copied from the prototype.
- **Tile lines** = the first line of `thought`, `choice`, `behavior` and `feel`. An empty list shows "Add one in Edit".
- **Photos:** max side 512 px, `image/jpeg`, quality 0.85. HEIC or any decode failure shows the toast "Couldn't read that photo. Try another one."
- At most **4 `onHome` identities**.
- **Copy:**
  - "All 4 ticks. Today is a full flower."
  - "Day {n} · best {b}"
  - "Tonight's check-in"
  - "Thoughts, choices, behaviors · Edit"
  - the edit list headings "Thought cues", "Choices", "Behaviors", "Feel instead", "Old emotions to drop"; "+ Add a line"; Save / Cancel
  - the big page labels "best", "of 31 days", "full blooms"

## Review Focus

1. **An identity created today with no ticks:** Day 0, an empty calendar before the creation day (no grey "slipped" days), best 0. Test in Task 2, `created mid-month`.
2. **Raising the streak rule from 1 to 3:** the preview shows the drop, and nothing changes until it's confirmed. Test in Task 3, `rule change preview`.
3. **Ticking just after midnight, before 4 am:** it counts for the previous day. Test in Task 2, `1 am tick`.
4. **Archiving the area of an identity:** the identity shows in an "Other" folder, and its streak stays. Test in Task 6, `other group`.
5. **Choosing a fifth Home identity:** it is blocked, with the toast "Home shows 4. Turn one off first.". Test in Task 1, `onHome max 4`.

---

### Task 1: Identity domain

**Files:**
- Create: `src/domain/identities.ts`
- Test: `src/domain/identities.test.ts`

**Interfaces:**
- Produces:

```ts
ticksOf(s, identityId, day): Ticks                                    // default [false,false,false,false]
toggleTick(s, identityId, k: 0|1|2|3, today): AppState
tileLines(i: Identity): [string, string, string, string]
createIdentity(s, input: { name; iam; areaId; color }, now): AppState
editIdentity(s, id, patch: Partial<Pick<Identity,'name'|'iam'|'color'|'areaId'|'lists'>>): AppState   // lines trimmed, empties dropped, each clamped to 100
setPhoto(s, id, photoId: Id | null): AppState
setOnHome(s, id, on: boolean): { state: AppState; blocked: boolean }
archiveIdentity(s, id): AppState                                      // also onHome=false
identitiesByArea(s): { area: Area | null; identities: Identity[] }[]  // null area = "Other" (archived/missing area); empty groups omitted
```

**Tests:**
- `toggle on and off`.
- `tile lines use first lines`, and an empty list → "Add one in Edit".
- `edit drops empty lines and clamps`.
- `create uses next colour, empty lists, no history`.
- `onHome max 4` → `blocked: true` and the state is unchanged.
- `archive removes from home`.
- `grouping puts archived-area identities in Other`.

**Commit:** `feat(domain): identities, ticks and tile lines`

---

### Task 2: Streak maths

**Files:**
- Create: `src/domain/streaks.ts`
- Test: `src/domain/streaks.test.ts` (table-driven), `src/domain/streaks.london.test.ts` (DST)

**Interfaces:**
- Produces:

```ts
type DayLevels = { day: DayKey; level: 0|1|2|3|4; active: boolean; beforeStart: boolean }[];
identityDays(s, identityId, today, n = 31): DayLevels
routineDays(s, routineId, today, n = 31): DayLevels
streakStats(levels: DayLevelsAll, minTicks: number, today): { current: number; best: number; blooms: number; counted: number; activeDays: number }
// DayLevelsAll = full history from start to today (not just n days), built by allIdentityDays / allRoutineDays
perTickCounts(s, identityId, today, n = 31): [number, number, number, number]
homeDayN(s, today): number   // max current among onHome identities, 0 if none
```

**Tests** (each row of the table gives `levels`, `min` and the expected `current` and `best`):
- `no data` → 0/0.
- `today only counts` → current 1.
- `today not yet, yesterday counts` → current = the run up to yesterday.
- `one-day gap breaks` and `best keeps the longest`.
- `min 3 ignores level 2`.
- `blooms = level 4 count`.
- `created mid-month`: days before creation are `beforeStart`, are not counted, and don't break; `counted / activeDays` uses only the days since creation.
- `1 am tick`: with `dayStartHour 4`, a toggle at 01:00 on the 7th stores it on the 6th (through `dayKey`, as the store passes `today`).
- `month boundary` and `year boundary` runs carry across.
- London file: a 10-day run across the DST change → current 10.
- `routine day off neither counts nor breaks`: Mon–Fri ticked for 2 weeks, weekends off → current 10.
- `routine missed active day breaks`.
- `perTickCounts`.
- `homeDayN picks max`.

**Commit:** `feat(domain): streak maths with active days and creation start`

---

### Task 3: Streak rule change preview

**Files:**
- Modify: `src/domain/streaks.ts`
- Create: `src/screens/settings/StreakRule.tsx`
- Modify: `src/screens/settings/Settings.tsx`
- Test: `src/domain/streaks.preview.test.ts`, `src/screens/settings/StreakRule.test.tsx`

**Interfaces:**
- Produces: `previewRuleChange(s, newMin, today): { id: Id; name: string; from: number; to: number }[]`, listing only the changed identities.

**Tests:**
- `preview lists changed streaks only`.
- `rule change preview`: in the UI, picking 3 shows "Strong Body: 40 → 31 days", the setting is unchanged until **Apply**, and Cancel keeps it.
- axe check.

**Commit:** `feat: streak rule setting with a before/after preview`

---

### Task 4: Photo pipeline

**Files:**
- Create: `src/screens/identity/photo.ts`, `src/store/photos.ts`
- Test: `src/screens/identity/photo.test.ts`, `src/store/photos.test.ts`

**Interfaces:**
- Produces:
  - `resizePhoto(file: Blob, max = 512): Promise<Blob>`, which throws `PhotoError` on decode failure
  - `savePhoto(db, blob): Promise<Id>`
  - `usePhotoUrl(photoId: Id | null): string | null` (a cached object URL, revoked when it's replaced or unmounted)

**Tests:**
- `resize keeps aspect, longest side 512` (stub `createImageBitmap` and the canvas through `OffscreenCanvas` or a jsdom-canvas mock).
- `small images are not upscaled`.
- `decode failure throws PhotoError`.
- `object URL is revoked on change`.
- `setting a new photo keeps the old blob until gcPhotos` (with a snapshot referencing it → kept).

**Commit:** `feat: photo resize and blob storage`

---

### Task 5: Identity drawings (PhotoRing, FlowerCalendar, DotGrid, Glyph)

**Files:**
- Create: `src/ui/PhotoRing.tsx`, `src/ui/FlowerCalendar.tsx`, `src/ui/DotGrid.tsx`, `src/ui/Glyph.tsx`, `src/ui/glyphs.svg.tsx` (the `<symbol>` definitions `g0`–`g4` copied from the prototype)
- Test: `src/ui/drawings.test.tsx`

**Build:**
- [ ] **PhotoRing:** port of `arcs()`: 4 arcs (Thought top-right, Choice bottom-right, Behavior bottom-left, Feeling top-left), lit in the identity colour. On mount they draw in one by one through `stroke-dashoffset`. That is a paint-only animation on a small SVG, so it's allowed; check it in the perf run.
- [ ] **FlowerCalendar:** `days: DayLevels` + `big?: boolean`. Today gets a ring, `beforeStart` days are blank, and each `level` uses glyph `g{level}`.
- [ ] **DotGrid:** the same input, as 5 shades of the colour.
- [ ] Each cell has an `aria-label` like "Thu 26 Nov · 3 · bud".

**Tests:**
- `ring lights k arcs for k ticks`.
- `calendar renders 31 cells with labels`, `today has the ring`, and `beforeStart cells are blank`.
- `dots use 5 levels`.
- axe check.

**Commit:** `feat(ui): photo ring, flower calendar and dot grid from the prototype`

---

### Task 6: Identity section (level 2) and New identity

**Files:**
- Create: `src/screens/identity/IdentitySection.tsx`, `src/screens/identity/NewIdentitySheet.tsx`
- Test: `src/screens/identity/IdentitySection.test.tsx`

**Build:**
- [ ] One `GlassFolder` per group from `identitiesByArea`, with the identity photos peeking out (prototype `folder({pics})`), then the dashed **New identity** folder.
- [ ] **New identity:** name (32), "I am…" (120), area chips, colour `Swatches` → `createIdentity`, with the toast "Identity added".

**Tests:**
- `one folder per area with identities`.
- `other group` for an archived area.
- `new identity appears in its area folder with empty month`.
- axe check.

**Commit:** `feat(screens): identity folders and New identity`

---

### Task 7: Identity page (level 3) and the edit sheet

**Files:**
- Create: `src/screens/identity/IdentityPage.tsx`, `src/screens/identity/EditIdentitySheet.tsx`
- Modify: `src/screens/todo/AreaPage.tsx` (tapping the hero identity line now pushes `{p:'identity', id}`; when already at L3 it **replaces** the L3 route, so the depth stays 3)
- Test: `src/screens/identity/IdentityPage.test.tsx`, `src/screens/identity/EditIdentitySheet.test.tsx`

**Build** (APP-GUIDE §6b, from top to bottom):
1. the header: name + "{Area} · identity"
2. chips when the area has ≥ 2 identities (switching replaces the route)
3. PhotoRing + the camera button (file input with `accept="image/*"`)
4. the "I am" sentence
5. FlowerCalendar + "Day {n} · best {b}"
6. "Tonight's check-in": 4 hold tiles with their tile lines
7. "Thoughts, choices, behaviors · Edit"

**A tick:** `act(toggleTick, 'important')` → the arc lights → today's cell grows with a spin → burst → `on` feedback. All 4 ticks → `done` feedback + "All 4 ticks. Today is a full flower.". Holding a ticked tile unticks it (`off`).

**The edit sheet:** Name, I am, and the 5 lists, with a row per line (×), "+ Add a line", Save / Cancel, plus "Show on Home" (a switch through `setOnHome`) and "Archive identity" (with a confirm).

**Tests:**
- `hold a tile ticks and lights the arc`.
- `fourth tick shows the full-flower toast`.
- `hold again unticks`.
- `chips switch identity`.
- `edit first behavior changes the tile line`.
- `cancel discards`.
- `photo pick stores and shows`; `bad photo shows the toast`.
- `hero line from area page opens identity at depth 3` (the stack length is still 2 below Home).
- axe check.

**Commit:** `feat(screens): identity page with 4 ticks, photo ring and edit sheet`

---

### Task 8: Streaks section (level 2) and big streak page (level 3)

**Files:**
- Create: `src/screens/streaks/StreaksSection.tsx`, `src/screens/streaks/BigStreak.tsx`
- Test: `src/screens/streaks/StreaksSection.test.tsx`, `src/screens/streaks/BigStreak.test.tsx`

**Build:**
- [ ] **Section:** the header "Day {n} · best {b} · {counted} of last 35" (for the top Home identity); the Dots / Flowers `Segmented` (saved in `settings.streakMode`; changing it re-pops the cells with a ripple, transform only); a grid card per identity, then one per routine, 2 per row, each tinted. **Check in** on an identity card sets all 4 ticks for today (`act`, bloom spin + burst); on a routine card it ticks it. Then the legend of the 5 stages. Tapping a card pushes the big page.
- [ ] **Big page** (APP-GUIDE §7b):
  - the glowing header with the name and the huge dot-matrix number (the current streak)
  - a glass strip: best / of 31 days / full blooms
  - the big calendar aligned to weekdays, with date numbers; tapping a day shows the toast "Thu 26 Nov · 3 · bud"
  - 4 tick bars from `perTickCounts`
  - the "How a day grows" row
- [ ] Routine big pages hide the tick bars.

**Tests:**
- `grids for identities and routines`.
- `mode switch persists`.
- `check in fills today`.
- `big page numbers match streakStats`.
- `tap a day shows its label`.
- axe check on both.

**Commit:** `feat(screens): streak grids and the big streak page`

---

### Task 9: Home Identity card, Streaks card and slice C e2e

**Files:**
- Modify: `src/screens/home/Home.tsx`
- Create: `tests/e2e/slice-c.spec.ts`
- Test: `src/screens/home/Home.identity.test.tsx`

**Build:**
- [ ] **Identity card:** 4 mini PhotoRings (the `onHome` identities, with today's ticks) + "Day {homeDayN}". No other text.
- [ ] **Streaks card:** 4 tiny grids of the last 28 days.

**Tests:**
- unit: `home rings reflect today's ticks`, `Day N = max current`.
- e2e `4 ticks update streak`: Identity → Coding → hold the 4 tiles → toast → back to Home → the ring is full and Day ≥ 1 → Streaks → the card shows today as a bloom.
- e2e `edit identity`: change the first Behavior → the tile shows the new text after a reload.
- e2e `photo`: upload `tests/fixtures/face.jpg` → the ring shows an image; upload `tests/fixtures/broken.heic` → the toast.
- Run `test:perf` (the identity page open + a tick burst) and the contact sheet vs the prototype (identity folders, identity page, streaks, big streak).

**Done when:**
- Everything is green and the visuals match.
- The APK from CI (push asks first) installs over the previous one.
- Then run senior-dev-review on Slice C.

**Commit:** `feat: home identity and streak cards + slice C e2e`
