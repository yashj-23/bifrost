# N8 design: identity note, fading hint, swipe sub-tabs

Date 2026-12-11 · Owner Yash · App Bifrost Next (native, `native/`) · Feedback list `docs/plans/native-08-yash-feedback.md`
Look decisions: `STYLE-BIBLE.md` → "Native N8"; working prototype `design/boards/n8/note-4.html` option **F1** (WebGL shader, mode 11).

## Why
Yash wants each identity to carry a long, personal description he can reread every day ("what Software engineer really
means to me"). Opening it should feel like a small ceremony, not a menu tap: a deliberate 4 s hold with a cinematic
animation. He also wants the identity page cleaner (hint line fades) and To-do / Streaks sub-tabs switchable by swipe,
like Compass folders.

## Goals
1. **Identity note** — one free-text note per identity, opened by holding the photo ring 4 s.
2. **Hint fade** — the "Tonight's check-in · hold to tick · double-tap to read all" line fades out after a few seconds.
3. **Swipe sub-tabs** — To-do: Areas ⇄ Brain dump; Streaks: Dots ⇄ Flowers, by horizontal swipe as in Compass folders.

## Non-goals
No dates, history, prompts, formatting, images or search in the note. No new sound kit (sound customisation is shelved;
reuse the existing marimba engine). No change to how the ring's 4 arcs, ticks or photos work.

## Anti-goals (a failure even if it "works")
- Opening the note by accident (a normal tap, a scroll, a tick-tile hold, the photo buttons).
- Lost text (killed app, back press, restore, update).
- Lag or dropped frames on the Galaxy M13 during the hold; a cheap, flashy, "AI glow" look.
- The background animation snapping away when the note appears.

## 1. Identity note

### Data (decided)
- `Identity` gets `note: String = ""` (JSON name `note`). No schema bump: `AppJson` ignores unknown keys and fills
  defaults, so documents and backups from before N8 load with an empty note. The note is in backups, share/export and
  restores like any other field.
- Saving: autosave as he types (debounced ~500 ms) and on close / app pause, through the normal store action
  (`important = true` on close so it is flushed). No Save button; the card footer says "Saved".
- Empty or whitespace-only note is stored as "".
- Web app: backups only travel web → native (the 1.0 move restores a web backup once); native backups are never read by
  the retired web app, so its schema needs no `note` field.

### Opening rule (decided by Yash)
- The hold works only **after the photo buttons (camera / remove) have faded** — they show for the first 4 s after the
  page opens (`PHOTO_BUTTONS_MS`). Before that, holding the ring does nothing.
- **Hold the ring 4 s** → the note opens. Releasing earlier makes everything settle back smoothly (no note).
- Hold target (my call): anywhere inside the ring's circle (photo disk + the 4 arcs), not the corner tick labels.
- Finger drift (my call): a hold survives drift up to ~24 dp (a 4 s hold drifts); moving further, or the page starting to
  scroll, cancels it. A hold that starts on a tick tile, chip or elsewhere is unaffected.
- TalkBack: the ring gets a custom action **"Open note"** (alongside the photo actions) that opens it directly.

### The hold animation (F1, decided)
Timeline over the 4 s (fractions of the hold, as in the prototype):
- 0–35 %: the photo darkens to an eclipse disk; a thin bright rim appears; the page dims gradually (to ~45 %).
- 5–85 %: the corona grows — noise-based rays, colour-fringed (R/G/B sampled at slightly different radii), stronger toward
  the top-right; identity colour and two hue-shifted companions (+42°, −28° toward dark).
- From ~12 %: soft bokeh discs (14, varying size/depth) drift slowly upward over the whole screen.
- 58 %+: the "diamond ring" bead flares on the top-right edge of the circle with a soft cross flare; 62 %+: a long
  horizontal anamorphic streak through it and 5 hexagonal lens ghosts along the line to screen centre; screen edges
  darken (vignette).
- 60–100 %: one light wave (slightly chromatic) rolls out from the bead across the screen and fades.
- Throughout: twinkling dust specks around the circle, fine film grain.
- A thin white progress light runs once around the ring (as on the board) so the 4 s is readable.
- 80–100 %: a soft, wobbling glowing shape grows out of the bead (start of the note).

### The opening (N1, decided) and open state
- At 4 s the shape grows into the note card over ~1.5 s, blur → sharp (smoothstep), from the bead's position.
- **The eclipse does not disappear**: behind the open note it eases to ~40 % strength and keeps slowly breathing
  (a gentle ±6 % pulse), page behind dimmed and slightly blurred. (Yash's complaint about the quick fade.)
- Close (✕, back, or tap outside the card): reverse — note fades/shrinks toward the bead, the eclipse eases out, ~0.9 s.

### The note card (L2, decided)
- Covers ~2/3 of the screen height, 12 dp side margins, 30 dp corners, centred a little below the top bar.
- Deep dark #0D0D13 with a few faint fixed stars, 1 dp white-ish hairline, thin rim light in the identity colour along
  the top, soft outer glow, deep shadow.
- Header: small photo ball (or the colour gradient), identity name, "Your note" under it, round ✕.
- Body: the note in large type (~16.5 sp, line height ~1.55), app font (Geist). Opens ready to read; tapping the text
  places the cursor and brings the keyboard. Empty note → opens straight into editing with placeholder
  "Describe who you are as a {name}…". The card stays fully visible above the keyboard (shrinks/scrolls), text scrolls.

### Feel (decided by Yash: option B)
- Haptic during the hold: soft low ticks, slow at first and getting closer and a little stronger (heartbeat speeding up),
  using `VibrationEffect.Composition` PRIMITIVE_LOW_TICK where `areAllPrimitivesSupported`, else short faint pulses.
  Release early: the ticks stop, nothing more.
- No sound during the hold (no swell).
- At open: one soft deep thud (PRIMITIVE_THUD, else a 25–30 ms medium pulse) and one soft deep chime from the existing
  marimba engine, an octave lower. Both follow the Sound / Vibration switches and volume.

### Reduce motion
With the system "remove animations" setting: no corona/bokeh/wave; the ring's progress light still runs for the 4 s,
the note simply fades in (≤ 200 ms) and out.

### Performance (constraint)
- Galaxy M13 (Android 14, Mali-G52, weak GPU). Target during hold and open: median frame ≤ 16.7 ms, worst ≤ 33 ms
  (`gfxinfo`), as for earlier N-rounds. The animation runs only while holding/open; nothing runs when idle.
- If still too slow after lowering resolution, trim in this order (decided by Yash): 1. film grain, 2. dust specks,
  3. hexagon lens ghosts. Never trimmed: corona, diamond ring + streak, bokeh discs, light wave.
- Built as an AGSL `RuntimeShader` (API 33+). The shader may render at reduced resolution (e.g. ½ or ⅓, scaled up — it
  is all soft light) and with fewer octaves/particles if needed to hit the target. Below API 33 (minSdk 31): the
  reduce-motion version.

## 2. Hint fade (decided)
The hint line under the month shows when the identity page opens, stays ~3.5 s, fades out over ~600 ms, and comes
back next time the page opens (or when switching identity via the chips). Its space stays, so nothing below jumps.

## 3. Swipe sub-tabs (decided)
- To-do (Areas | Brain dump) and Streaks (Dots | Flowers) use the same horizontal page swipe as Compass folders
  (`HorizontalPager`, the switch above stays and follows the swipe both ways).
- Streaks: the swiped-to mode is saved to `settings.streakMode` exactly like tapping the switch (so Settings agrees).
- A swipe anywhere below the switch turns the page (pages at least the rest of the screen tall, as in Compass).
- Must not fight vertical scrolling, the brain-dump's own gestures, or tile holds.

## Approaches considered
- **Pop-up note (chosen):** a ~2/3-screen card over the dimmed page, opened from the ring — feels special, lets the
  animation flow into it. Costs its own back/keyboard handling.
- Full page via the app's zoom navigation: cheaper and reuses tested code, but looks like every other page.
- Bottom sheet like Edit/read-all: cheapest, but not special. Dropped.
- Hold animations: 4 rounds of boards (simple glows; orbs/liquid/eclipse/galaxy; 10 eclipse variants; 4 refinements).
  Yash chose the cinematic eclipse with bokeh + light wave.

## Left to the builder
How the shader is wired in Compose (Canvas + `ShaderBrush`, uniforms per frame), resolution scaling, how the open state
is hosted (overlay in the identity screen vs. the app's sheet host), the exact debounce, test strategy. Tune timings and
strengths to match `design/boards/n8/note-4.html` F1 on the phone.
