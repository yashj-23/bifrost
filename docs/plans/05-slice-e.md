# Slice E: Reminders and AI Prompt Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:**
- **Reminders:** a morning notification with that day's planned card (7 days scheduled ahead) and a night "4 ticks tonight?" notification, plus reminder settings, permission-denied handling and tap routing
- **AI prompt:** "Copy prompt" and "Paste from AI" for identities

**Architecture:** `domain/reminders.ts` builds the notification list purely from the state. `platform.notify` schedules it. `domain/aiParse.ts` ports `prompts/parse_check.py`.

**Tech Stack:** as in plan 01.

**Spec:** [TECH-DESIGN.md](../TECH-DESIGN.md) §8.2 (AI prompt), §8.5, §8.6. [prompts/identity-prompt.md](../../prompts/identity-prompt.md).

## Global Constraints

- **Notification ids:** morning = `1000 + dayOffset`, where `dayOffset` runs 1–7 (day 0 is today); it is scheduled only if today's time hasn't passed, using id `1000`. Night = `2000`, repeating daily.
- **Morning:** title "Becoming", body = the main line of the first card in `dailyPlan` for that day. If there's no planned card or no plan yet, the body is "Who are you being today?". `extra: { open: 'ritual' }`.
- **Night:** title "Becoming", body "4 ticks tonight?", `extra: { open: 'identity' }`.
- **Rescheduling** happens on boot, on resume, after any change to Playbook cards or the daily plan, and after a reminder setting changes. Each time: cancel `1000..1007`, then schedule again. The night notification is cancelled and scheduled again only when its time changes.
- **Permission** is asked only when a reminder is switched on. If it is denied, the switch is set back to off, and Settings shows "Notifications are blocked for Becoming" with **Open Android settings**.
- **AI parse headings** (case-insensitive, with or without a colon, `**` stripped, code fences ignored): IDENTITY, AREA, I AM, THOUGHT CUES, CHOICES, BEHAVIORS / BEHAVIOURS, OLD EMOTIONS TO DROP. List markers `-`, `*`, `•` and `1.` are stripped.
- **AI mapping:**
  - THOUGHT CUES → `thought`; CHOICES → `choice`; BEHAVIORS → `behavior`.
  - OLD EMOTIONS "old -> new" (also `→`): "old" goes to `drop` and "new" goes to `feel`. A line with no arrow goes only to `drop`.
  - Lines over 100 characters are flagged, not cut.
- **Copy:** "Copy prompt", "Prompt copied. Paste it into any AI chat.", "Paste from AI", "Paste the AI's answer here", "Add {n} lines", "Nothing to read. Paste the whole answer.".

## Review Focus

1. **The phone reboots, or the app isn't opened for 9 days:** the scheduled days run out, and later mornings get no notification until the next open (accepted: see TECH-DESIGN §8.5). The test checks that the fallback text is used for an unplanned day. Test in Task 1, `unplanned day fallback`.
2. **The reminder time is changed to a time already passed today:** nothing fires today, and it starts tomorrow. Test in Task 1, `time passed today`.
3. **An AI answer wrapped in chat text ("Sure! Here you go:") with bold headings and "Behaviours":** it parses into the same items as the clean answer. Test in Task 3, `messy answer`.
4. **An AI answer whose AREA doesn't exist:** the paste sheet offers the area chips and doesn't make a new area silently. Test in Task 4, `unknown area`.
5. **Permission is denied, then turned on later in Android settings:** on resume the app sees `granted` and schedules again. Test in Task 2, `granted after resume`.

---

### Task 1: Reminder list builder

**Files:**
- Create: `src/domain/reminders.ts`
- Test: `src/domain/reminders.test.ts`

**Interfaces:**
- Produces: `buildReminders(s, now: Date, today): { morning: ScheduleItem[]; night: ScheduleItem | null }`. `ScheduleItem` is the `Platform.notify.schedule` item type.

**Tests:**
- `7 future mornings with planned card text`.
- `today included only if time not passed`.
- `time passed today` → the first item is tomorrow.
- `unplanned day fallback` text.
- `morning off → none`.
- `night daily at 21:30 with extra open identity`.
- `ids are 1000+offset and 2000`.
- `dayStartHour does not shift clock times`: 08:00 means 08:00 on the calendar date.

**Commit:** `feat(domain): build reminder notifications from the daily plan`

---

### Task 2: Scheduling, permission and tap routing

**Files:**
- Create: `src/store/reminders.ts`
- Modify: `src/App.tsx` (boot, resume, `onTap`), `src/screens/settings/Settings.tsx` (Reminders block)
- Test: `src/store/reminders.test.ts`, `src/screens/settings/Reminders.test.tsx`

**Interfaces:**
- Produces: `syncReminders(p: Platform, s: AppState, now, today): Promise<'ok' | 'denied' | 'off'>` and `routeNotificationTap(extra, now, s): Route action`. Tapping the morning one opens the ritual if `shouldAutoOpen(...,'notification-morning')`, else Home. Tapping the night one pushes `{s:'identity'}`.

**Build:**
- [ ] **The Settings Reminders block:** Morning (switch + time input) and Night (switch + time input), and the denied line + button when the permission is denied.
- [ ] **The Settings "Your day" block** (TECH-DESIGN §8.6):
  - "Day starts at" (0–6 h, default 4)
  - "Morning ritual until" (9–15 h, default 12)
  - "Playbook cards per day" (1–5, default 3); changing it re-plans only the days not planned yet

**Tests:**
- `cancels 1000–1007 then schedules` (fake platform call order).
- `switching on asks permission once`.
- `denied flips switch off and shows the line`.
- `granted after resume`: denied, then the fake permission becomes granted, then resume → it schedules.
- `night tap opens Identity`.
- `morning tap after noon goes Home`.
- `card edit reschedules` (an `act` on cards triggers `syncReminders`).
- `your day settings persist and clamp to range`.
- axe check.

**Commit:** `feat: schedule reminders with permission handling and tap routing`

---

### Task 3: AI answer parser

**Files:**
- Create: `src/domain/aiParse.ts`, `tests/fixtures/ai-clean.txt` (the example answer from `prompts/identity-prompt.md`), `tests/fixtures/ai-messy.txt` (made the way `parse_check.py` makes it)
- Test: `src/domain/aiParse.test.ts`

**Interfaces:**
- Produces: `parseAiAnswer(text: string): { name: string | null; area: string | null; iam: string | null; lists: { thought: Item[]; choice: Item[]; behavior: Item[]; feel: Item[]; drop: Item[] } }` with `Item = { text: string; long: boolean }`.

**Tests:**
- `clean answer`: name "Independent Engineer", area "Coding", the I AM sentence, 3/3/3 thought/choice/behavior, `drop` = ["Fear of looking stupid", "\"I'm not a tech person\""], and `feel` = ["curiosity about how it works", "I'm someone who is learning tech daily"].
- `messy answer` gives the same lists as clean.
- `ignores chat text outside headings`.
- `numbered list markers`.
- `long lines flagged`.
- `arrow variants -> and →`.
- `empty or unrelated text` → every list empty and every field null.

**Commit:** `feat(domain): AI answer parser ported from parse_check.py`

---

### Task 4: Copy prompt and Paste from AI

**Files:**
- Create: `src/domain/aiPrompt.ts` (the prompt template copied from `prompts/identity-prompt.md`'s box, with `[e.g. …]` placeholders filled), `src/screens/identity/AiSheets.tsx`
- Modify: `src/screens/identity/EditIdentitySheet.tsx` (buttons "Copy prompt" and "Paste from AI"), `src/screens/identity/NewIdentitySheet.tsx` (the same buttons)
- Test: `src/domain/aiPrompt.test.ts`, `src/screens/identity/AiSheets.test.tsx`

**Interfaces:**
- Produces: `buildPrompt(area: string, identity: string, situation = ''): string`.

**Build:**
- [ ] **Copy:** `clipboard.write(buildPrompt(...))`, then the toast.
- [ ] **Paste:** a textarea → `parseAiAnswer` → the lines grouped by list, each with a tick box (all ticked), long lines marked "Shorten this" and editable inline → "Add {n} lines".
  - In edit mode, the ticked lines are **appended** to the existing lists.
  - In new mode, the name, I am and lists are prefilled, and the area is matched by name, case-insensitive.

**Tests:**
- `prompt contains area and identity and the format block`.
- `copy calls clipboard with the prompt`.
- `paste shows ticked lines and adds only ticked`.
- `long line must be shortened before add` (the Add button stays disabled while a ticked line is over 100).
- `unknown area`: the area chips are shown and none is selected; Add requires one.
- `nothing parsed` → the message.
- axe check.

**Commit:** `feat: copy AI prompt and paste the answer into an identity`

---

### Task 5: Slice E e2e and release readiness

**Files:**
- Create: `tests/e2e/slice-e.spec.ts`

**Tests:**
- e2e `paste from AI`: Identity → Coding → Edit → Paste from AI → paste the clean fixture → untick 1 line → Add → the lists grew by n−1 → the first behaviour tile unchanged (appended).
- e2e `new identity from AI`: New identity → Paste → paste the messy fixture → prefilled → Create → it shows in the Coding folder.
- e2e `reminder settings persist`: switch Night off → reload → it is off (the web platform logs the schedule calls; assert the log).
- On the phone (CI APK; push asks first):
  - a morning reminder set 2 minutes ahead shows today's card
  - tapping it opens the ritual (or Home after noon)
  - the night one opens Identity
  - denying the permission shows the blocked line

**Done when:**
- Everything is green.
- The phone checks pass.
- senior-dev-review is done on Slice E.

Then build-plan step 9 (polish) starts.

**Commit:** `test: slice E e2e`
