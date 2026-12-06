# Becoming: the app brief (read this before every design or build step)

This is the north star for the app. It is written from Yash's own messages,
not from my guesses. If a screen, feature or design goes against this file,
the file wins. Change this file only when Yash decides something new, and
add the date.

Last updated: 2026-12-06.

---

## 1. Why the app exists (in Yash's words, shortened)

> "I only do work when I have a clear overview about everything, when I know
> what my next steps would be, clearly, in short sentences."

> "When I gather too much knowledge I forget it, and it makes me overwhelmed,
> so I don't visit that knowledge again, even when it's important to revise."

> "If I don't know my next clear step, I procrastinate and get overwhelmed."

> "I want a system that stops me from being overwhelmed with information, so
> I can arrange it properly and see it in different sections."

> "I need to keep track of my thoughts, behaviors and choices, and act like
> the person I want to become."

**The app solves two problems:**
1. **Overwhelm.** Too much information in one place makes him freeze. So
   everything gets its own section, and each screen shows little.
2. **Becoming someone.** He practises a new identity every day: thoughts,
   choices, behaviors and feelings (Psycho-Cybernetics, self-image,
   identity-based change, self-efficacy, and the Joe Dispenza transcript:
   thoughts → choices → behaviors → experiences → emotions →
   personality → personal reality).

**The 3 questions the app answers, never all on one screen:**
- What do I do next?
- Who am I becoming?
- What must I not forget?

## 2. Everything he asked for (the checklist)

Tick each item against every design and every build.

### To-do side
- [ ] **Overview areas**: the main parts of the day (Study, Coding, Gym,
  Friends). Editable: add, rename, archive, add more.
- [ ] **Routines**: repeat every day, not tied to progress ("1 h study",
  "1 h coding", "2 h gym").
- [ ] **Next steps per area**: progress tasks in subsections (Study: "finish
  Chapter 1", "Chapter 1 exercises", "solve PYQ papers").
- [ ] **One clear next step** always visible, in a short sentence.
- [ ] **Leave a next step** for future me when I stop halfway.

### Identity side
- [ ] **Many identities**, several per area (Gym: 1, Study: 2, Coding: 1).
  As many as I want.
- [ ] Each identity has: **I am…**, thought cues, choices, behaviors, and old
  emotions to drop.
- [ ] **Daily tick for each identity**: did my Thought, Choice, Behavior and
  Feeling match today?
- [ ] **Month view of the ticks** (green dots on good days). Shows how many
  days in a row I've carried the identity ("same identity for 15 days").
- [ ] **Streaks**: current streak, best streak, slipped days (grey, never red).
- [ ] **Re-read who I am every day**, so it sinks in (neuroplasticity).
- [ ] **AI research happens outside the app**: copy a prompt, paste the answer
  back in. No API key, ever.

### Knowledge side
- [ ] **Rules** from past mistakes and environment ("don't work on the bed",
  "phone away", "sit on the chair").
- [ ] **Knowledge** notes to revisit, point by point, so I don't forget them.
- [ ] Rules and knowledge **come back to me** (3 rotating reminders a day)
  instead of me having to go and find them.

### Whole app
- [ ] **Everything in one place**, but in **separate sections**, so I'm never
  hunting and never overwhelmed.
- [ ] **Editable everywhere.**
- [ ] **Sections organize themselves** (see section 4).
- [ ] **Simple**: no useless features.
- [ ] Android APK from my GitHub, data stays on the phone, backup file.

## 3. Navigation: the simple model (decided 2026-12-06)

Prototype 1 was too cluttered and hard to navigate. The fix is **always 3
levels deep, never more**, and every level shows only a few things.

```
LEVEL 1  Home (zoomed out)   4 big tiles only:
                             Identity · To-do · Streaks · Playbook
   ↓ tap a tile (zoom in)
LEVEL 2  Section overview    the categories in that section
                             To-do → Study · Coding · Gym · Friends · Routines
                             Identity → my identities, grouped by area
                             Playbook → Rules · Knowledge (+ my own folders)
                             Streaks → one row per identity
   ↓ tap a category
LEVEL 3  Category page       the items: NEXT step, max 3 for today, the rest
                             folded away. One item opens as a sheet, never a
                             4th level.
   ↑ pinch out or back       goes one level up, to the stack you came from
```

Rules:
- Home never shows tasks or text walls, only the 4 tiles and one line each
  ("Study: open Chapter 1").
- **Max 5–6 things visible per level.** More than that folds into "More".
- No bottom bar. Pinch out or back always goes up one level.
- Morning ritual (guided) stays: it walks through Identity → reminders →
  first move, then lands on Home.

## 4. Sections organize themselves (his request, my proposal)

He will keep adding lots of items. They must sort themselves so he never
files by hand. All on the phone, no AI:

1. **Every item belongs to an area** (Study, Coding…). New items go into the
   area you're in. Items from Quick capture land in **Inbox**.
2. **Keyword matching:** each area/folder has a few keywords ("chapter, PYQ,
   exam" → Study). Inbox items that match get a one-tap suggestion: "Move to
   Study?".
3. **Order inside a list is automatic:**
   - Today's NEXT step first
   - then today's other steps (max 3)
   - then Later
   - Done items hide themselves; Archive keeps them
4. **The Playbook sorts by when you need it:** the rules pinned to the area
   you open appear there. Least-recently-seen knowledge comes up first in the
   daily 3.
5. **Busy sections float up, empty ones hide:** the most-used categories go
   to the top, and empty categories don't show.

`[TO CONFIRM with Yash]`: is this what "arrange themselves on the basis of
knowledge" means?

## 5. Look and feel (decided so far)

- **Look:** Night Glow. A deep black base. Each area has one glowing colour
  (Study blue, Coding violet, Gym orange, Friends pink). Rounded squircle
  corners everywhere.
- **He liked:**
  - the zoom in/out stack (video 13)
  - the tap animation
  - hold to mark done
  - the flower and dot streaks (wants more of these)
  - the glowing gradient squircles and the bright shiny blue (video 14)
  - frosted blur on small pop-ups
  - photos per identity (pdf p8)
  - circle → pill expand (pdf p19)
  - double-tap gestures
- **He disliked:**
  - prototype 1's clutter
  - the "Who I'm becoming" card and its top dot animation
  - the identity sliding
  - the "Last 31 days" ring
  - kids-app colours and rounded fonts (Baloo 2, truck art)
  - plain white minimalism
  - timelines
  - one-card-only screens
- **Still wants:** premium, smooth, fun to use, "not too simple, not
  cluttered".

### 5b. KEEP LIST: never drop these from any later design (added 2026-12-06)

1. **Home = the video-13 stack**: rounded rectangles one after another, one
   per section (Identity, To-do, Streaks, Playbook). Pinch out to see it,
   tap to zoom in.
2. **Inside a section = frosted glass folders** (board E home): one folder per
   category, with coloured papers peeking out.
3. **Identity page = board A identity + board E photo circle**: your photo in
   a circle ringed by today's 4 ticks, the flower month calendar, and 4 tick
   buttons.
4. **Colourful streak grids** (prototype 1 Streaks page, pdf p2), with the
   Dots / Flowers switch.
5. **The prototype 1 area (to-do) page** is the base for the to-do category
   page. Improve it, don't replace it.
6. **Hold to mark done**, the zoom/tap animation, and the flower and dot
   streaks.
- **Rejected:** board B, C and D screens; board A home and to-do; board E
  to-do.
- Reference material: `~/code/app ui/` (ui.pdf, 13.mp4, 14.mp4) and
  [STYLE-BIBLE.md](../STYLE-BIBLE.md).

## 6. How we work (process rules)

1. One step at a time. Show, then he picks, then build. Never jump ahead.
2. Options come as **pictures first** (static boards), and prototypes only
   after a pick.
3. Use the skills: app-design-studio (owner), ui-design,
   make-interfaces-feel-better, frontend-design-direction, plus research
   on good UI.
4. Before each step: re-read sections 2–5 of this file and check the step
   against the checklist.
5. Answers stay short and plain (ADHD mode).

## 7. Decision log

| Date | Decision |
|---|---|
| 2026-12-06 | Android APK via GitHub Actions, local data, no AI API |
| 2026-12-06 | 4 ticks per identity: Thought, Choice, Behavior, Feeling |
| 2026-12-06 | Ritual mode + Dashboard mode; morning ritual opens first |
| 2026-12-06 | Night Glow look picked from prototype 1 |
| 2026-12-06 | 3-level navigation, Home = 4 tiles (Identity, To-do, Streaks, Playbook) |
| 2026-12-06 | 5 option boards (A Glow Tiles, B Page Deck, C Spotlight, D Night Bento, E Glass Folders): design/boards/index.html → https://claude.ai/artifact/WqJmEBk96QQDsSLh2gyAh7 |
| 2026-12-06 | Picks: home = video-13 stack; sections = glass folders; identity = A + E photo circle; keep colourful streak grids; to-do = improved prototype 1 page |
| 2026-12-06 | Prototype 2 built from the keep list: design/prototype2/index.html → https://claude.ai/artifact/5X7ZcDKVc84HBx2ijjgGxs |
| 2026-12-06 | Prototype 2 refined: calm marimba sounds + vibration, 5-stage growth (slip→sprout→leaves→bud→bloom), big streak page, write/edit Playbook cards, edit identity lists, lighter identity folders. Guide: docs/APP-GUIDE.md |
| 2026-12-06 | Added: Overview (top Home card → Priorities + Notes; priority order sorts To-do), To-do switch Areas | Brain dump (typed items + one-at-a-time Sort it), "Too big? Make it smaller" on NEXT, Playbook cards show main line only. Kept 3 levels. |
| 2026-12-06 | Home: Overview card = big word only; Identity card = 4 photo rings + "Day 12". Overview: Add (own folders with colour, or a note). New area / New identity work, 20-colour glowing palette with no repeats. Big streak page restyled (same content). Design signed off: next is the real build. |
