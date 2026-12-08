# Slice E: Smooth Motion, Reminders and AI Paste Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

> Rewritten 2026-12-08 after v0.7.1. The ritual is gone (v0.7.0), and Yash asked for smoothness first.
> So part A, smooth motion, is the main job and goes first.
> Part B keeps the old Slice E features, trimmed: no ritual routing, and no "Your day" settings block.

**Goal:**
- **A. Smooth motion:** opening and closing a section or folder feels smooth on Yash's Samsung M13. Measure it on the phone itself.
- **B. Reminders:** a morning reminder with today's first Playbook card, and a night "4 ticks tonight?" reminder. Each has a switch and a time.
- **B. AI paste:** "Copy prompt" and "Paste from AI" when making or editing an identity.

**Architecture:**
- **A, the probe:** a preview APK (`com.yashj.bifrost.preview`, WebView debugging on) installs next to the real app and can't touch its data.
  - Playwright's Android driver (`_android`) attaches to its WebView over USB.
  - It runs scripted opens and closes, then reads frame times and a Chrome trace.
- **A, the fix:** the fixes cut what the GPU has to blend per frame during the zoom, then the probe measures again.
- **B:** `domain/reminders.ts` builds the notification list purely from the state, and `platform.notify` (it already exists) schedules it. `domain/aiParse.ts` ports `prompts/parse_check.py`.

**Tech Stack:** as in plan 01, plus Android platform-tools (`adb`, installed with Homebrew; asks first).

**Spec:**
- [TECH-DESIGN.md](../TECH-DESIGN.md) §8.2 (AI prompt) and §8.5 (reminders).
- [prompts/identity-prompt.md](../../prompts/identity-prompt.md).
- app-design-studio `references/motion-and-sound.md` (the performance rules learned on a real Android phone).

## Global Constraints

- **Real app untouched:** the appId `com.yashj.bifrost`, the hostname and the scheme stay pinned. The preview APK has its own appId and label "Bifrost Preview", and is never a release asset.
- **Motion budget, measured on the M13 through the probe, for each of these:**
  - open Overview
  - close Overview
  - open Playbook
  - open a Playbook folder
  - close it
  - Pass mark for each: at most 2 frames over 25 ms, and no frame over 50 ms. Run each 5 times and take the median run.
- **Only transform and opacity animate** (zoom.ts rule). No backdrop-filter during motion (the `.prep` / `.moving` guard stays).
- **APK size:** up to 10 MB is fine (Yash, 2026-12-08). But a WebView can't use a different browser engine, so extra size only helps if it replaces drawing work. An example is a pre-made image in place of a live blur. Never add size for its own sake.
- **Keep it simple:** no motion-quality setting. If the weak-GPU path is needed, it switches on by itself.
- **Reminder ids:**
  - Morning is `1000 + dayOffset` for days 0–7. Day 0 only if today's time hasn't passed.
  - Night is `2000`, repeating daily.
- **Reminder text:**
  - Morning: title "Bifrost", body = the first planned Playbook card for that day, or "Who are you being today?". Tapping it opens Home.
  - Night: body "4 ticks tonight?". Tapping it opens Identity.
- **Rescheduling** happens on boot, on resume, after Playbook cards or the plan change, and after a reminder setting changes. Cancel `1000..1007`, then schedule again.
- **Permission** is asked only when a reminder is switched on.
  - If it is denied, the switch goes back off.
  - Settings then shows "Notifications are blocked for Bifrost" with **Open Android settings**.
- **AI parse and copy:** headings, mapping and copy exactly as in the old plan. See TECH-DESIGN §8.2:
  - IDENTITY, AREA, I AM, THOUGHT CUES, CHOICES, BEHAVIORS/BEHAVIOURS, OLD EMOTIONS TO DROP
  - "old -> new" (or →) splits into `drop` and `feel`
  - lines over 100 characters are flagged, not cut
  - the copy: "Copy prompt", "Prompt copied. Paste it into any AI chat.", "Paste from AI", "Paste the AI's answer here", "Add {n} lines", "Nothing to read. Paste the whole answer."

## Review Focus

1. **A fix that only looks faster on the Mac:** every motion change is judged by the probe's numbers on the M13, not by the desktop perf test. Task 3 records before and after numbers in `docs/perf/m13.md`.
2. **A cheaper zoom that loses the zoom feel** (the page no longer grows out of the card): there's a side-by-side screen recording for Yash in Task 3. He approves the feel, not just the numbers.
3. **Back pressed mid-zoom, or two quick taps:** the stack still ends on the right page. Covered by the existing Stack tests, which must stay green after Task 3.
4. **The reminder time is set to a time already passed today:** it starts tomorrow. Test in Task 4, `time passed today`.
5. **An AI answer wrapped in chat text, with bold headings and "Behaviours":** it parses the same as the clean answer. Test in Task 6, `messy answer`.

---

### Task 1: Phone probe (preview APK + Playwright on Android)

**Files:**
- Create:
  - `scripts/preview-apk.sh`: builds `com.yashj.bifrost.preview` with WebView debugging on, via a Capacitor config override; the real config is untouched
  - `tests/phone/motion.phone.ts`
  - `playwright.phone.config.ts`
- Modify: `package.json` (script `test:phone`)

**Interfaces:**
- Produces: `npm run test:phone` prints a table per scenario (frames, number over 25 ms, worst ms) and saves a trace to `test-results/phone/`.

**Steps:**
- [ ] Ask Yash before running `brew install --cask android-platform-tools`.
- [ ] Yash turns on Developer options and USB debugging, plugs in the phone, and taps "Allow" on the phone.
  - Never approve that prompt for him.
- [ ] Build the preview APK. Locally, if the Android SDK is here; otherwise as a CI workflow artifact, or a `preview-*` tag release (asks first, because it's a push).
- [ ] Install it with `adb install`.
- [ ] Write the probe: `_android.devices()` → `device.webView({ pkg })` → the page.
  - For each scenario, it collects frame times with a requestAnimationFrame loop for 1 s around the tap, plus `tracing.start({ screenshots: true })`.
- [ ] Check: `npm run test:phone` prints the five scenarios with numbers.

**Commit:** `test(perf): measure motion on a real phone through a preview APK`

---

### Task 2: Baseline and diagnosis

**Files:**
- Create: `docs/perf/m13.md`

**Steps:**
- [ ] Run the probe 5 times on v0.7.1 code and record the medians.
- [ ] Read the trace for the worst scenario and name what costs the time. Check each:
  - GPU raster
  - composite (layer count, overdraw)
  - main-thread style or layout
  - React render on tap
- [ ] Toggle one suspect at a time, with a temporary query flag in the preview build only, then re-measure. Suspects, in order:
  1. The page underneath being scaled and faded at full size (`under`).
  2. The ghost and the view both full screen at once.
  3. The bloom.
  4. The 6 rising blocks, each its own layer.
  5. The folder glass and shadows.
- [ ] Write the ranking with numbers into `docs/perf/m13.md`.

**Commit:** `docs(perf): M13 baseline and what costs the frames`

---

### Task 3: Motion fixes, cheapest first, until the budget passes

**Files:**
- Modify: `src/nav/zoom.ts`, `src/nav/Stack.css`, `src/ui/GlassFolder.css`, `src/styles/base.css` (only what Task 2 points at)
- Test: `src/nav/zoom.test.ts`, `src/ui/primitives.test.ts` (CSS guards), `tests/perf/*` (desktop perf stays green)

**Candidate fixes** (use only the ones Task 2's numbers justify, one commit each, re-measured after each):
- **The underneath page moves only.** It only scales (no opacity fade), and gets `visibility:hidden` once covered. That's one less full-screen blend per frame.
- **The ghost is dropped** once the view is opaque, or is the view itself. That's one full-screen layer, not two.
- **Rising blocks move as one wrapper**, not 6 separate layers.
- **The bloom is skipped** where the GPU is weak.
- **Weak-GPU path:** switches on by itself after the first 3 zooms average over 25 ms per frame (measured with a requestAnimationFrame loop). Stored in `localStorage`, not app data. It uses a shorter, simpler zoom with the same direction and shape.
- **Pre-made images in place of live effects**, if Task 2 shows blur or shadows cost the most (allowed by the size budget).

**Tests:**
- `zoom.test.ts`: the keyframes for each new path, and that under-the-cover hides after the push.
- The weak-GPU switch flips after 3 slow zooms and stays off after fast ones.

**Done when:**
- The probe passes the motion budget on the M13.
- A screen recording of before and after is sent to Yash, and he approves the feel.

**Commit:** one per fix, e.g. `perf(motion): the page underneath only scales and hides once covered`

---

### Task 4: Reminder list builder

**Files:**
- Create: `src/domain/reminders.ts`
- Test: `src/domain/reminders.test.ts`

**Interfaces:**
- Produces: `buildReminders(s, now: Date, today): { morning: ScheduleItem[]; night: ScheduleItem | null }`. `ScheduleItem` is the `Platform.notify.schedule` item type.

**Tests:**
- `7 future mornings with planned card text`
- `today included only if time not passed`
- `time passed today` → the first item is tomorrow
- `unplanned day fallback`
- `morning off → none`
- `night daily at 21:30 opens identity`
- `ids are 1000+offset and 2000`
- `dayStartHour does not shift clock times`

**Commit:** `feat(domain): build reminder notifications from the daily plan`

---

### Task 5: Scheduling, permission, tap routing, Settings block

**Files:**
- Create: `src/store/reminders.ts`
- Modify: `src/App.tsx` (boot, resume, `onTap`), `src/screens/settings/Settings.tsx` (a Reminders block: Morning switch + time, Night switch + time, the blocked line + button)
- Test: `src/store/reminders.test.ts`, `src/screens/settings/Reminders.test.tsx`

**Interfaces:**
- Produces:
  - `syncReminders(p: Platform, s: AppState, now, today): Promise<'ok' | 'denied' | 'off'>`
  - `routeNotificationTap(extra): 'home' | 'identity'`

**Tests:**
- `cancels 1000–1007 then schedules`
- `switching on asks permission once`
- `denied flips switch off and shows the line`
- `granted after resume`
- `night tap opens Identity`
- `morning tap opens Home`
- `card edit reschedules`
- axe check

**Commit:** `feat: schedule reminders with permission handling and tap routing`

---

### Task 6: AI answer parser

**Files:**
- Create: `src/domain/aiParse.ts`, `tests/fixtures/ai-clean.txt`, `tests/fixtures/ai-messy.txt`
- Test: `src/domain/aiParse.test.ts`

**Interfaces:**
- Produces: `parseAiAnswer(text): { name; area; iam; lists: { thought; choice; behavior; feel; drop: Item[] } }`, with `Item = { text: string; long: boolean }`.

**Tests:**
- `clean answer`: name "Independent Engineer", area "Coding", 3/3/3, the drop/feel split
- `messy answer` = clean
- `ignores chat text outside headings`
- `numbered list markers`
- `long lines flagged`
- `arrow variants`
- `unrelated text → all empty`

**Commit:** `feat(domain): AI answer parser ported from parse_check.py`

---

### Task 7: Copy prompt and Paste from AI

**Files:**
- Create: `src/domain/aiPrompt.ts`, `src/screens/identity/AiSheets.tsx`
- Modify: the edit and new identity sheets (two buttons each)
- Test: `src/domain/aiPrompt.test.ts`, `src/screens/identity/AiSheets.test.tsx`

**Interfaces:**
- Produces: `buildPrompt(area: string, identity: string, situation = ''): string`.

**Behaviour:**
- **Copy:** writes the prompt to the clipboard, then shows a toast.
- **Paste:** shows the lines grouped by list, all ticked.
  - A long line shows "Shorten this" and can be edited in place.
  - "Add {n} lines" appends the ticked lines (edit) or prefills the identity (new).
  - An unknown area shows the area chips, and Add needs one picked.

**Tests:**
- `prompt contains area, identity and the format block`
- `copy calls clipboard`
- `adds only ticked`
- `long line blocks Add`
- `unknown area`
- `nothing parsed`
- axe check

**Commit:** `feat: copy AI prompt and paste the answer into an identity`

---

### Task 8: e2e, review, release

**Files:**
- Create: `tests/e2e/slice-e.spec.ts`

**Tests (e2e):**
- `paste from AI`: appends n−1 lines after unticking one
- `new identity from AI` from the messy fixture
- `reminder settings persist` across a reload, checked against the web platform's schedule log

**Steps:**
- [ ] senior-dev-review on Slice E, then fix what it finds.
- [ ] Phone checks:
  - the probe still passes
  - a morning reminder set 2 minutes ahead shows today's card and opens Home
  - the night one opens Identity
  - denying permission shows the blocked line
- [ ] Ask, then push and release v0.8.0.

**Commit:** `test: slice E e2e`, then `chore: v0.8.0`
