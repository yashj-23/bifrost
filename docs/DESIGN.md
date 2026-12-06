# Design plan: ADHD Identity + Next-Step App (working name: "Becoming")

Version 2 · 2026-12-06 · status: waiting for your OK

## The one idea

One place that answers three questions, never all on the same screen:
1. **Who am I being?** (identities)
2. **What do I do next?** (areas, routines, next steps)
3. **What must I not forget?** (rules, lessons, knowledge)

Simple first. If a feature doesn't help you start work or remember who you're becoming, it isn't in v1.

## Decisions already made

| Topic | Decision |
|---|---|
| Device | **Android app (APK)**, built automatically on your GitHub account; you download it from GitHub Releases. |
| Data | Stays on the phone. No account, no internet needed. Backup = Export/Import one file. |
| AI | Not inside the app. Copy a ready prompt into any AI chat, paste the answer back, tick what to keep. |
| Views | **Ritual mode** (guided, one screen at a time) and **Dashboard mode** (sections). Switch with one button. |
| First screen | Morning ritual opens first until done for the day; then the app opens on the Dashboard. |
| Check-in | 4 ticks per pinned identity: Thought cue · Choice · Behavior · Feeling. Written as actions you can check ("Coded even though I didn't feel like it"). |
| Editable | Everything: add, rename, reorder, archive. Nothing is fixed. |
| Short text | Every step, rule and bullet is max **100 characters**. A counter shows when you're close. No walls of text. |

## Sections

### 1. Today: overview of your areas
- **One identity line** at the top (rotates through your pinned identities).
- Your area cards: Study · Coding · Gym · Friends to start; **add, rename, reorder, archive** any time.
- Each card shows only its **one next step**.

### 2. Area Focus screen (tap an area)
Everything for that area on one calm screen, so you never go hunting:
- **Top:** this area's identity: "I am…" + its 3 key behaviors.
- **Before you start:** the rules pinned to this area ("Phone in another room").
- **NEXT:** one big card with the next action.
- **Today:** max 3 steps. The rest sit folded in **Later**.
- **Buttons:** Done · **Leave a next step** (one line for future you, e.g. "Tomorrow: redo Q4") · Check in now.
- Done steps hide themselves.

### 3. Routines: daily non-negotiables
- "Study 1 h", "Code 1 h", "Gym 2 h", on the days you choose. One tick per day.
- Kept separate from next steps: finishing a step doesn't tick the routine.

### 4. Identities
- As many as you want, several per area.
- Each card: **I am…** · Thought cues · Choices · Behaviors · **Old emotions to drop** · optional "Today's evidence" line.
- **Paste from AI:** copy prompt → paste answer → tick which lines to keep.
- **Pin** = shows in the daily check-in. Unpinned identities are kept but stay out of the way.

### 5. Streaks and the month map (per identity)
- **🔥 Current streak:** days in a row you practiced this identity.
- **Best streak** and **days this month** (e.g. "18 / 30").
- **Month dot map**, shaded by how many of the 4 ticks you did:
  - 0 ticks: grey (a slipped day)
  - 1 tick: light green
  - 2–3 ticks: medium green
  - 4 ticks: bright green
- Tap a dot to see that day's ticks and evidence. Slipped days are easy to spot, but they are **grey, never red**.
- **Never miss twice:** after one slipped day the card says "Today matters: don't miss twice."
- **Streak rule:** 1 tick or more keeps the streak alive, so a weak day still counts.

### 6. Playbook
- **Rules:** environment rules and lessons from past mistakes. Pin each to one or more areas.
- **Knowledge:** short point notes from books, videos and the transcript. Pin one key line per note.
- **Daily 3:** the ritual shows 1 rule + 1 thought cue + 1 knowledge line per day, rotating, so over time you re-read everything.

### 7. Quick capture (one "+" button, everywhere)
- Dump any thought, task or idea in 2 seconds. It lands in an **Inbox**.
- In the evening, sort each item into a step, rule or note, or delete it. That way new ideas don't clutter your screens while you work.

## Ritual mode

**Morning (2–3 min):** Who I am (pinned "I am…" lines) → Today's 3 reminders → tap today's areas → pick ONE first move → Start.

**Evening (1–2 min):** tick routines → identity check-in (4 ticks each, optional evidence) → leave tomorrow's first step → sort the Inbox (if anything is in it).

You can also check in from the Area Focus screen right after a work block. It fills the same day's ticks.

## Reminders
Real phone notifications (works offline): morning ritual time + evening check-in time, set in Settings.

## Anti-overwhelm rules the app follows
- Max 3 "today" steps per area and 3 reminders per day, plus one NEXT card per area.
- 100-character limit on every line.
- Pre-filled on day one (your areas, routines, environment rules).
- Missed days are grey, never red. A weak day still keeps the streak.

## AI prompt (outside the app)
A **Copy prompt** button. Fill in area + identity, paste into any AI chat. It answers in a fixed format:
```
IDENTITY: ...
AREA: ...
I AM: ...
THOUGHT CUES:
- ...
CHOICES:
- ...
BEHAVIORS:
- ...
OLD EMOTIONS TO DROP:
- ...
```
It asks for 3–5 short items each (under 100 characters), written as checkable actions and offered as options, not rules.

## Tech
- React + TypeScript + Vite, wrapped as an Android app with **Capacitor**: native notifications, vibration, and on-device storage.
- APK built on **GitHub Actions** (nothing to install on your Mac), published to **GitHub Releases** on your account. Asks you before creating the repo or pushing.
- Updates keep your data: same app id, same signing key, same storage keys.

## Build order
1. **Slice 1, one full day:** Today → Area Focus (NEXT, 3 today, leave a next step, pinned rule) → one identity with check-in + streak → morning ritual. First APK. Use it for 2–3 days.
2. **Slice 2:** Routines, full month map, Playbook + Daily 3, Paste from AI, Quick capture/Inbox.
3. **Slice 3:** Dashboard/ritual switch, reminders, Export/Import, motion + sounds + vibration.

## Done check for v1
- Installed from GitHub Releases, opens offline.
- Morning ritual under 3 minutes, ends on one clear first move.
- You can add or rename an area, step, routine, identity, rule and note without help.
- Evening check-in for 2 identities under 2 minutes; streak and dot map update correctly.
- Updating to a new APK keeps all data. Export → Import restores everything.

## Parked (not v1)
Focus timer · laptop version · weekly review · home-screen widget · auto-sync.
