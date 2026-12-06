# Becoming: how the app works

A plain walkthrough of the whole app: what you see when you open it, what each section is for, what you can do there, and what happens when you tap, hold or pinch.

It describes **prototype 2** (https://claude.ai/artifact/5X7ZcDKVc84HBx2ijjgGxs).

Every part is marked so you know where it stands:
- **[Built]**: it works in the prototype today.
- **[Planned]**: it's agreed in the [app brief](APP-BRIEF.md) but not built yet.
- **[Idea]**: a suggestion to discuss. Nothing is decided.

Last updated: 2026-12-06 (added Overview, Brain dump, Too big?).

---

## 1. The app in one minute

Becoming is a personal Android app for one person with ADHD. It answers three questions, **never all on the same screen**:

| Question | Where the answer lives |
|---|---|
| What matters most right now? | **Overview** (your ranked priorities and notes) |
| What do I do next? | **To-do** |
| Who am I becoming? | **Identity** (and its proof, **Streaks**) |
| What must I not forget? | **Playbook** |

There are two ideas behind it:

1. **No overwhelm.** Everything has its own place. Each screen shows only a few things. You always see one clear next step, written in a short sentence.
2. **Becoming someone.** You choose the person you want to be (for example "Independent Engineer"). Every day you check four things: did my **thought**, **choice**, **behavior** and **feeling** match that person? Each yes is a small "vote" for the new identity. Over the weeks the votes grow into a garden of flowers you can see.

Other basics:
- Everything stays on your phone. There is no account and no AI key.
- When you want AI help, the app gives you a prompt to copy. You paste it into any AI chat, then paste the answer back. **[Planned]**

---

## 2. How you move around: 3 levels, never more

The app is built like a stack of cards you zoom into and out of, like the video 13 reference.

```
LEVEL 1  HOME          5 big page-cards: Overview · Identity · To-do · Streaks · Playbook
            │  tap a card → it zooms open to fill the screen
            ▼
LEVEL 2  SECTION       glass folders, one per category
                       (To-do: Study, Coding, Gym, Friends, Routines)
            │  tap a folder → it zooms open
            ▼
LEVEL 3  PAGE          the actual content: your next step, one identity,
                       one big streak, one folder of rules
            │  one thing opens as a pop-up sheet, never a 4th level
            ▲
         pinch out, or tap the round back button = go up one level
```

The rules that keep it simple:
- **You can never get lost.** You are always at most 2 steps from Home.
- **Going back always means going up one level.** Pinch out, or tap the back arrow in the top-left corner.
- **There is no bottom menu bar.** Home is the menu.
- **About 5 or 6 things per screen at most.** Anything extra is folded away behind a "Later" or "More" row.

### What the movement feels like **[Built]**

- **Zoom in.** When you tap a card, the card itself grows to fill the screen. The screen behind it shrinks back a little and fades, so you can tell you went "inside".
- **Zoom out.** When you go back, the page shrinks back into the exact card you tapped, and that card gives a small bounce.
- **Pinch out** with two fingers, the way you would zoom out of a photo, and the page shrinks with your fingers. Let go past a certain point and it closes. On a laptop trackpad, pinching does the same.

---

## 3. Names for the things on screen

Use these words when you discuss changes.

| Name | What it looks like | Where you see it |
|---|---|---|
| **Page-card** | A big rounded rectangle with a soft coloured glow at its bottom edge. It shows a small preview of a section. | Home |
| **Glass folder** | A folder with coloured "papers" peeking out of the top and a frosted, blurry glass front. It shows an icon, a count, a name and one line of preview. | Every section (level 2) |
| **Hero** | The top part of a page, with a big title and a coloured glow coming from above. | To-do area page |
| **NEXT card** | A large card with the one step to do now, plus a big **Hold to mark done** button. | To-do area page |
| **Hold button** | A button you press and keep pressing for about half a second. A lighter colour fills it from left to right. Let go too early and nothing happens. It prevents accidental taps. | NEXT card, identity ticks |
| **Step row** | A row with a round tick-circle and a task. Tap it to tick it. | To-do lists, Routines |
| **Photo ring** | Your photo in a circle. The circle is ringed by 4 curved bars, one for each daily tick, and a bar lights up in colour when you tick it. | Identity page, Home |
| **Flower calendar** | A month grid where each day is a plant. The more ticks you kept that day, the more it has grown (see section 8). | Identity page, Streaks |
| **Dot grid** | The same month, but as coloured squares. A brighter square means more ticks. | Streaks (Dots mode) |
| **Segmented switch** | Two options in one pill (Dots / Flowers). The chosen one turns white. | Streaks |
| **Chip** | A small rounded pill with a photo and a short name, used to switch between items. | Identity page with 2 identities |
| **Sheet** | A frosted glass panel that slides up from the bottom, used for editing or quick input. Tap the dark area above it to close it. | Edit identity, edit card, quick capture |
| **Toast** | A small message that pops up near the bottom for a moment ("Saved", "Card added"). | Everywhere |
| **Burst** | Little coloured confetti pieces that fly out when you complete something. | Ticks, done steps |
| **FAB** | The round white **+** button in the bottom-right corner of Home. | Home only |

---

## 4. Home (level 1) **[Built]**

**Purpose:** the overview. In one glance you see who you're practising today, what to do next, how your streaks look, and today's reminder. Nothing is done here: you only look, then tap to go in.

**On opening:** the app does a short "zoom out" entrance. The screen settles from slightly too big to normal, and the 4 cards slide up one after another.

**What's on it, top to bottom:**

1. **Date and title** ("Sunday, 6 December · Becoming") and a menu button **[Planned: settings, backup, sound]**.
2. **Overview card** (soft silver glow): just the word **Overview** in big, silver-white letters. Nothing else, so it stays calm. Tap it to see your priorities, notes and your own folders (section 4b).
3. **Identity card** (violet glow): no text, only pictures. It shows your **4 identity photo rings** side by side. Each ring lights up its 4 tick bars as you tick them today, in that identity's own colour. Under them is one small line: **Day 12**.
4. **To-do card** (blue glow):
   - the single **Next** step in big text
   - 4 small boxes, one per area, each showing progress such as "1/3" with a thin bar
5. **Streaks card** (amber glow): 4 tiny coloured grids, one per area, showing the last 4 weeks.
6. **Playbook card** (teal glow): today's reminder ("Work at the desk, never on the bed").
7. **+ button (FAB)**: opens the **Dump it** sheet. Type anything that's on your mind ("buy notebook"), tap its type (Task, Idea, Worry, Note or Question), and it goes to the **Brain dump** in To-do (section 5d). This empties your head without breaking your focus. **[Built]**

Note: the To-do card shows the next step of your **number 1 priority**, and its area boxes follow your priority order.

**What you can do:** tap any card to zoom into its section. Tap + to capture a thought.

---

## 4b. Overview section **[Built]**

**Purpose:** the big picture in short: which parts of life matter most right now, in what order, and the notes you want to keep. Areas you don't list (for example Friends) still exist; they just aren't top priority.

### Level 2: folders
- **Priorities** (amber): shows your ranked areas, such as "Study · Coding · Gym".
- **Notes** (lavender): shows how many notes you have and your newest one.
- **Your own folders**: anything you want to keep, such as Goals, Ideas or People.
- **Add** (dashed folder): opens a sheet with 2 big choices:
  - **New folder**: give it a name and pick a colour.
  - **New note**: write it and it goes straight into Notes.

### Level 3: your own folder
Inside works the same way as Notes: write a card at the top, tap a card to edit it, link it to an identity, or delete it. The **pen button** in the top-right corner renames the folder, changes its colour, or deletes it.

### Level 3: Priorities
- A ranked list. Each row has a big number, the area's colour on its left edge, the area name, and one short line about why it matters right now.
- **Move a row up** with the ↑ button on its right.
- **Tap a row** to edit its line, or **Remove** it from priorities.
- **Add to priorities**: chips for the areas not in the list yet ("+ Friends").
- **This order is used everywhere:** the To-do area folders are sorted by it and show "#1", "#2" and so on, and the Home To-do card shows the next step of number 1.

### Level 3: Notes
- **Write a note…** at the top, then tap **+**.
- Each note shows **only its main line**, with a thin colour line on its left edge. The colour is the identity it belongs to; grey means General.
- **Tap a note** to edit it, link it to an identity (or General), or delete it.

---

## 5. To-do section

### 5a. Level 2: Areas | Brain dump **[Built]**

At the top of the To-do page is a **switch with 2 options**:
- **Areas**: tasks that belong to a part of your life (below).
- **Brain dump · 4**: anything that popped into your head (section 5d). The number is how many items are waiting.

The switch keeps the two kinds of task apart without adding an extra page, so you're still never more than 3 levels deep. It remembers which side you used last.

**Areas side:** a one-line hint, then a 2-column grid of glass folders, **sorted by your priorities** (each shows "#1 · 1/3"):
- **Study** (blue), **Coding** (violet), **Gym** (orange), **Friends** (pink). Each shows its icon, "1/3 done", and its next step under the name.
- **Routines** (green): daily habits, "2/5".
- **New area** (empty dashed folder): add an area such as "Reading". Give it a name and pick a colour. It starts empty with "Write your first step below"; the box at the bottom of the area page adds steps. **[Built]**

Touching a folder makes its papers fan out a little, like opening a real folder.

### 5b. Level 3: an area page, for example Study **[Built]**

**Purpose:** do the work. You see one clear thing to do now, with everything else quietly below.

**Top to bottom:**

1. **Hero.** The big title "Study", with a blue glow from above.
   - A thin progress bar in the top-right corner shows how many of today's steps are done (one segment per step).
   - Under the title: the photo and "I am" line of the identity linked to this area ("I am a student who starts before I feel ready"). This reminds you who you're being while you work. Tap it to jump to that identity.
2. **Before you start** chip. One rule from your Playbook that belongs to this area ("Phone goes in the other room before I study"), with a small yellow lightning icon.
3. **NEXT card.** The one step to do now (the first step that isn't done yet), in big text.
   - **Hold to mark done**: press and keep pressing. The button fills, a soft rising tone plays, and the phone gives light ticks of vibration.
   - When it completes, the step is ticked, the next step slides into the NEXT card, the progress bar moves, confetti bursts, a warm 5-note chime plays, and a toast says "Done. One more vote for who you are becoming."
   - **Too big? Make it smaller**: a quiet button under the hold button, for when you're stuck and can't start. It asks "What's a 2-minute version?" and offers quick ideas ("Just open it", "Do the first line only", "Set a 5-minute timer", "Read it once, slowly"), or you can type your own. Tap **Use this** and the small step becomes your NEXT; the big step waits right after it.
4. **Today · max 3.** The steps already done today, plus up to 3 that aren't done yet. Each is a step row you tap to tick or untick. Only 3 open steps show, because planning 10 tasks led to doing none.
5. **Later · 4 more.** A folded row holding everything else. Tap it to unfold the rest of the steps (they slide in one by one). Tap again to fold them away.
6. **Leave a next step for future you.** A text box. When you stop halfway, write where to pick up ("Tomorrow: redo question 4"), so you never come back to a blank. **[Built: saving shows a toast. Planned: the note becomes tomorrow's NEXT.]**

### 5c. Level 3: Routines **[Built]**

**Purpose:** daily habits that repeat every day and aren't "progress" (water, sunlight, reading, walking, no reels before noon).

**What's on it:** a simple list of step rows, each in its own colour. Tap to tick. They reset every day. **[Planned: the daily reset.]**

### 5d. Brain dump (the right side of the switch) **[Built]**

**Purpose:** a place for tasks and thoughts that just pop into your head, so they stop circling in your mind. You don't have to decide where they belong right away.

**What's on it:**
1. **What's on your mind?**: type it and tap **+**.
2. **Type chips** under it: **Task** (blue), **Idea** (yellow), **Worry** (pink), **Note** (lavender), **Question** (green). Pick one before adding; the + button takes that colour.
3. **Sort it** button (blue to violet), showing how many items are waiting and roughly how long sorting takes ("4 items · about 2 min").
4. **The list**: each item has a small coloured type label and its text.

**Sort it, step by step:** a sheet shows one item at a time ("1 of 4 · where does this go?") with big text and one-tap choices:
- **Study / Coding / Gym / Friends · later**: the item moves into that area's Later list.
- **Notes**: it becomes a note in Overview.
- **Bin it**: it's gone (useful for worries that don't need action).
- **Keep for now**: it stays in the brain dump.

When you've been through everything, a chime plays and a toast says "Sorted. The rest can wait."

Items also arrive here from the **+** button on Home.

---

## 6. Identity section

### 6a. Level 2: identity folders **[Built]**

**Purpose:** see all the people you're becoming, grouped by area.

**What's on it:** one glass folder per area, with your identity photos peeking out of the top next to white and coloured papers.
- **Study** has 2 identities: Focused Student and Calm Learner.
- **Coding**: Independent Engineer.
- **Gym**: Strong Body.
- **Friends**: Good Friend.

The last folder is **New identity**. Give it a name, an "I am" sentence, the area it belongs to, and a colour. It starts with an empty month and empty lists you fill in with Edit. **[Built]**
Later you'll also be able to copy a prompt, ask any AI to research the identity, and paste the answer back to fill the lists. **[Planned]**

### 6b. Level 3: one identity page **[Built]**

**Purpose:** remember who you are becoming, and check in on it every night.

**Top to bottom:**

1. **Header** with the identity's name and area ("Coding · identity").
2. **Chips** (only when the area has 2 or more identities). Tap "Focused" or "Calm" to switch; the whole page changes colour and content.
3. **Photo ring.**
   - Your photo sits in the middle. Tap the camera button to pick a real photo of yourself, or any picture that represents this person.
   - Around it are 4 curved bars: **Thought** (top-right), **Choice** (bottom-right), **Behavior** (bottom-left), **Feeling** (top-left). A bar lights up in the identity's colour when you tick it.
   - When the page opens, the bars draw themselves in one by one.
4. **The "I am" sentence** under the photo ("I am a software engineer who solves problems on my own"). You read it every day so it sinks in.
5. **Flower calendar for this month.** Every day is a plant (see section 8). Today has a white ring around it, and the plants pop in one after another when the page opens. The header shows "Day 12 · best 18".
6. **Tonight's check-in: 4 tick tiles, hold to confirm.**
   - **Thought**: "What do I know so far?"
   - **Choice**: "My guess before AI"
   - **Behavior**: "Code 25 min, mood or not"
   - **Feeling**: "Curious, not scared"

   Hold a tile to confirm it. Its bar in the ring lights up, today's plant in the calendar grows one stage with a little spin, confetti bursts, and a soft chime plays. Ticking all 4 plays the bigger chord, and a toast says "All 4 ticks. Today is a full flower." Holding a ticked tile again unticks it.
7. **Thoughts, choices, behaviors · Edit.** This opens the **edit sheet** (below).

### 6c. The identity edit sheet **[Built]**

**Purpose:** this is where you **write and change** everything about an identity.

**What's in it:**
- **Name**: for example "Independent Engineer".
- **I am…**: the sentence you read every day.
- **Thought cues**: what to think when it gets hard ("Bugs are puzzles, not proof I'm bad").
- **Choices**: the decisions this person makes ("Read the error message fully").
- **Behaviors**: what this person actually does ("Push one commit a day").
- **Feel instead**: the feeling to aim for ("Curious, not scared").
- **Old emotions to drop**: what you're leaving behind ("Fear of looking stupid").

Every line is a text box you can change. To remove a line, tap **×** next to it. To add one, tap **+ Add a line**. Tap **Save** to keep your changes, or **Cancel** to throw them away.

**Important link:** the **first line** of Thought cues, Choices, Behaviors and Feel instead is what appears on the 4 tick tiles. So the order of your lines decides what you check yourself against tonight.

---

## 7. Streaks section

### 7a. Level 2: all streak grids **[Built]**

**Purpose:** see proof that you're becoming these people. This page is about motivation: lots of colour and growth.

**What's on it:**
- **Header**: "Day 12 · best 18 · 27 of last 35".
- **Dots / Flowers switch** at the top. When you change it, every cell pops in again with a little ripple.
- **A grid card for each identity**, plus one per routine (such as "Water 2 L"), 2 per row. Each card is tinted with its own colour and shows the last 31 days. Today has a white ring.
- **Check in** button on each card: a quick way to mark today fully done. Today's cell blooms with a spin and confetti.
- **Legend** at the bottom, explaining the 5 growth stages.

**What you can do:** switch Dots or Flowers, check in, or **tap any card to open its big view**.

### 7b. Level 3: one big streak **[Built]**

**Purpose:** look closely at one identity's month, and see which of the 4 ticks you keep and which you skip.

**Top to bottom:**
1. **Glowing header** in the identity's colour, with its name and the **day streak** as one huge glowing dot-matrix number. Under it is a glass strip with 3 numbers: **best** streak, how many **of 31 days** you showed up, and how many **full blooms** (days with all 4 ticks).
2. **The big calendar** (7 Nov to 6 Dec). The plants are big and line up with real weekdays, and every day shows its date number. **Tap a day** to see what happened, for example "Thu 26 Nov · 3 · bud".
3. **Which ticks you kept.** 4 bars for Thought, Choice, Behavior and Feeling, each showing how many days out of 31. This tells you your weak spot, such as "I think the right thoughts but my Feeling tick is low."
4. **How a day grows.** The 5 stages, each in a small dark circle, joined by a line that fades into the identity's colour; the full bloom glows.

The calendar card has a soft tint of the identity's colour, today glows, and the tick bars fill with a glowing gradient.

---

## 8. The growth stages (flower streaks) **[Built]**

Each day becomes a plant that grows one stage for every tick you keep:

| Ticks that day | What it looks like | Name |
|---|---|---|
| 0 | a faint dashed circle | **Slipped** (grey, never red: no shame) |
| 1 | a tiny green sprout with one leaf | **Sprout** |
| 2 | a taller stem with two leaves | **Leaves** |
| 3 | a closed bud in the identity's colour | **Bud** |
| 4 | a full open flower with a soft glow behind it | **Bloom** |

Over a month this turns into a garden. A good week looks like a row of flowers; a hard week looks like sprouts, which still count.

In **Dots** mode the same 5 stages are 5 shades of the colour, from empty to glowing.

---

## 9. Playbook section

### 9a. Level 2: playbook folders **[Built]**

**Purpose:** a place for the things you must not forget. It holds rules learned from past mistakes, how to set up your space, and knowledge worth re-reading.

**What's on it:** glass folders:
- **Environment** (teal): how your space should be ("Work at the desk, never on the bed").
- **Past mistakes** (amber): lessons ("I planned 10 tasks and did none. Max 3.").
- **Knowledge** (blue): ideas to remember ("Never miss twice").
- **Rules** (pink): if-then rules ("If I open my phone in study time, it goes in the other room").
- **New folder**: make your own folder. **[Planned]**

### 9b. Level 3: inside a folder **[Built]**

**Purpose:** read, write and organise your cards.

**What's on it:**
1. **Write a new card…**: type a rule or idea and tap **+**. It appears at the top with a small slide-in and a toast says "Card added".
2. **Your cards**, each showing **only its main line**, so the list stays calm and easy to scan.
3. **Tap a card** to open the edit sheet, which is where you see where it's pinned. There you can:
   - change the text
   - choose **Show it inside**: All areas, Study, Coding, Gym or Friends
   - **Delete** the card, or **Save**

### 9c. How the Playbook comes back to you **[Planned]**

You shouldn't have to go looking for your rules; they come to you:
- **Pinned cards appear in their area.** A card pinned to Study shows up as the "Before you start" chip on the Study page.
- **Today's 3.** Every day 3 cards are picked and shown on Home (and as phone reminders), with the cards you haven't seen for the longest time first. This is how knowledge gets revised instead of forgotten.

---

## 10. Sound, vibration and animation **[Built]**

The aim is a calm, rich and satisfying feel, never noisy.

**Sounds.** Every sound is a soft, warm note, like a small wooden marimba, with a gentle echo. All notes come from one calm 5-note scale, so tapping around the app sounds like a little tune rather than random beeps.

| Moment | Sound | Vibration |
|---|---|---|
| Open a page | 2 rising notes | 1 very short tap |
| Go back | 2 falling notes | 1 very short tap |
| Tick something | a bright note with a soft sparkle | a small double pulse |
| Untick | a low, muffled note | 1 soft tap |
| Holding a hold button | a soft tone rising in pitch while it fills (it fades if you let go early) | light ticks while you hold |
| Finish a step, all 4 ticks, check in | a warm 5-note chime going up | a gentle triple pulse |
| Small taps (switches, chips) | a quiet soft note | a tiny tap |

There's an on/off switch for sound and vibration. **[Built: on the prototype's side panel. Planned: in the app's settings.]**

Vibration works on Android phones. Laptops and iPhones (in a browser) ignore it.

**Animation rules:**
- Movement is smooth and quick (about half a second), and slows down gently at the end.
- Things zoom out of what you tapped and back into it, so you always know where you came from.
- If your phone's "reduce motion" setting is on, the animations switch off.

---

## 10b. Colours **[Built]**

There are 20 glowing, high-contrast colours: blue, violet, orange, pink, cyan, green, yellow, rose, lime, indigo, fuchsia, teal, tangerine, sky, lavender, emerald, coral pink, lemon, ice blue and ruby. Every new area, identity or folder automatically gets the **first colour nobody is using yet**, so colours don't repeat. You can pick a different one from the colour dots when you create or edit it.

## 11. A day with the app (example)

1. **Morning.** Open the app. Home shows "Independent Engineer", Next: "Open Chapter 1, solve question 1", and today's reminder. **[Planned: a short guided morning ritual: read your I am → read today's 3 cards → see your first step → land on Home.]**
2. **Start studying.** Tap To-do, then Study. Read "Before you start: phone in the other room". Do the NEXT step and hold the button. Chime, confetti, and the next step moves up.
3. **A random thought** ("buy a notebook"). Tap + on Home, type it, pick "Task", and it's out of your head. In the evening, open To-do → Brain dump → **Sort it** and send each item where it belongs in about 2 minutes.
4. **Stuck on a step.** "Make 5 flash cards" feels heavy. Tap **Too big?**, choose "Just open it", and do only that.
5. **You stop halfway.** In "Leave a next step for future you", type "Tomorrow: redo question 4".
6. **Night.** Tap Identity, then Coding. Read the I am sentence. Hold the 4 ticks that were true today, and watch today's plant grow.
7. **Sunday.** Open Overview → Priorities and check the order still fits your week. Then open Streaks and tap a grid. See that "Feeling" is your weakest tick. Open the edit sheet and change "Feel instead" to something more realistic.

---

## 12. Things that sort themselves **[Planned, to confirm]**

You'll add a lot over time. To stop the app getting messy, it sorts itself, on the phone and without AI:

1. **Every item belongs to an area.** What you add inside Study stays in Study. Quick captures land in the **Brain dump** **[Built]**.
2. **Keyword suggestions.** Each area has a few keywords ("chapter, exam, PYQ" for Study). A brain-dump item that matches gets a one-tap "Move to Study?" during Sort it.
3. **Automatic order in lists.** NEXT first, then today (max 3), then Later. Done items hide themselves and go to an archive.
4. **Your priorities set the order** **[Built]**. Areas follow your Overview ranking; areas you didn't rank come last. Empty folders hide.
5. **The Playbook sorts by when you need it** (see 9c).

---

## 13. Your data **[Planned]**

- Everything is saved on the phone. Nothing is uploaded.
- **Backup**: export everything as one file and import it back, for a new phone or for safety.
- App updates keep your data (same app, same storage).
- The app is installed as an APK built from your GitHub. You download it from GitHub Releases.

---

## 14. Not built yet (short list)

1. New Playbook folders, renaming areas, and the AI paste for identities.
2. Keyword suggestions while sorting the brain dump.
3. Today's 3 reminders and phone notifications.
4. The morning ritual.
5. The AI copy/paste prompt for new identities.
6. Saving between app restarts (the prototype forgets your changes on reload).
7. Settings: sound, vibration, backup.

## 15. Questions to discuss next

1. **Auto-sorting (section 12):** is this what you meant by "arrange themselves on the basis of knowledge"?
2. **Home:** should the Identity card rotate through your identities day by day, or always show the one you choose?
3. **Night check-in:** should the app remind you at a set time ("9:30 pm, 4 ticks")?
4. **Streak rule:** does a day count for the streak with 1 tick, or only with 3 or more?
5. **Routines:** should they also get flower streaks, or stay simple ticks?
6. **Playbook:** how many reminders a day: 3, or your choice?
