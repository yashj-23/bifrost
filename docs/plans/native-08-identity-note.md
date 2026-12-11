# N8: Identity note, hint fade, swipe sub-tabs — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each identity gets one saved free-text note, opened by a 4 s hold on the photo ring with the F1 eclipse animation; the identity hint line fades; To-do and Streaks sub-tabs switch by swipe.

**Architecture:** The note is a new `Identity.note` field (no schema bump; old files default to ""). The hold is a gesture modifier on the ring that drives a progress value 0..1; an AGSL `RuntimeShader` (ported from `design/boards/n8/note-4.html`, mode 11) draws the eclipse full-screen in an overlay on the identity screen, and the note card is a Compose card that blooms in over it. Feel gets a heartbeat haptic for the hold and a `NoteOpen` moment (thud + low chime). Sub-tabs reuse the Compass `HorizontalPager` pattern, synced both ways with the saved setting.

**Tech Stack:** Kotlin, Jetpack Compose (foundation pager, pointerInput), AGSL `RuntimeShader` (API 33+), kotlinx.serialization, JUnit (JVM `./test.sh`), Compose UI tests on device (`./atest.sh`).

**Spec:** `docs/superpowers/specs/2026-12-11-n8-identity-note-design.md` (approved 2026-12-11). Look: `STYLE-BIBLE.md` → "Native N8"; prototype `design/boards/n8/note-4.html` option F1.

## Global Constraints

- Hold to open: **4 s** (`NOTE_HOLD_MS = 4000L`); works only after the photo buttons have faded (`PHOTO_BUTTONS_MS = 4000L` after the page opens).
- Hold target: inside the ring circle (radius 105 dp from the 210 dp box centre), not the corner tick labels. Drift allowance **24 dp**; further, or a page scroll, cancels.
- Note opening ~**1500 ms** (blur → sharp, smoothstep); close ~**900 ms**; eclipse behind the open note at ~**40 %** with a ±6 % breathing pulse (`k = 0.42 + 0.06·sin(0.8·t)`).
- Card: ~2/3 screen height, 12 dp side margins, 30 dp corners, bg `#0D0D13`, faint fixed stars, rim light in identity colour, text ~16.5 sp line height ~1.55, Geist. Placeholder exactly: `Describe who you are as a {name}…`.
- Autosave debounce ~500 ms, and `important = true` save on close. Whitespace-only note stored as "".
- Feel B: heartbeat ticks during the hold (`PRIMITIVE_LOW_TICK` composition, waveform fallback), no hold sound; at open a thud (`PRIMITIVE_THUD`, fallback 25–30 ms pulse) and one deep marimba chime an octave lower. Obeys Sound/Vibration switches.
- Reduce motion (`ANIMATOR_DURATION_SCALE == 0`) or API < 33: no shader; ring progress light only; note fades in ≤ 200 ms.
- Perf on Galaxy M13: median frame ≤ 16.7 ms, worst ≤ 33 ms (`dumpsys gfxinfo`). If missed after lowering shader resolution, trim in order: film grain → dust → hex ghosts. Never trim corona, diamond ring + streak, bokeh, light wave.
- Hint line: visible ~3.5 s after the page opens / identity switches, fades over ~600 ms, keeps its space.
- Streaks swipe writes `settings.streakMode` (same as tapping); To-do swipe writes `settings.todoTab`.
- Phone rules (CLAUDE/memory): check Bifrost is in front before tap scripts; never open the photo picker; leave settings and data as found.

## Review Focus

1. **App killed or backgrounded mid-typing** → the latest text is saved (pause/stop flush), not lost. Test in Task 6.
2. **Identity archived, or switched via chips, while the note or hold is open** → overlay closes cleanly, no crash, note saved to the right identity. Test in Task 6.
3. **Vertical scroll starting on the ring** → page scrolls, no note opens. Test in Task 5.
4. **Restore of a backup made before N8** → loads, every note "". Test in Task 1.
5. **Very long note (paste of thousands of chars)** → clamped to `LIMITS.NOTE`, the card scrolls, typing stays responsive. Test in Task 1 (clamp) and Task 6 (scroll).

---

### Task 1: Note data

**Files:**
- Modify: `native/app/src/main/java/com/yashj/bifrost/domain/Model.kt` (Identity), `domain/Limits.kt`, `domain/Identities.kt`, `domain/Repair.kt:123-129`
- Test: `native/app/src/test/java/com/yashj/bifrost/domain/IdentitiesTest.kt`, `data/BackupTest.kt`

**Interfaces:**
- Produces: `Identity.note: String = ""` (JSON `note`); `LIMITS.NOTE = 5000` (my call: generous, keeps the editor fast); `fun setNote(s: AppState, id: Id, text: String): AppState` — stores `clampText(text, LIMITS.NOTE).text`, and "" if it is blank; unknown id → state unchanged.

- [ ] **Step 1: Write the failing tests**

```kotlin
// IdentitiesTest
@Test fun setNoteStoresTextKeepsLineBreaks() { val s = setNote(seed, idA, "I build.\n\nI ship.") ; assertEquals("I build.\n\nI ship.", s.identities.first { it.id == idA }.note) }
@Test fun setNoteBlankStoresEmpty() { assertEquals("", setNote(seed, idA, "  \n ").identities.first { it.id == idA }.note) }
@Test fun setNoteClampsToLimit() { assertEquals(LIMITS.NOTE, setNote(seed, idA, "x".repeat(6000)).identities.first { it.id == idA }.note.length) }
@Test fun repairClampsLongNote() { /* identity with note of 6000 chars → repair → length == LIMITS.NOTE */ }
// BackupTest
@Test fun preN8BackupLoadsWithEmptyNotes() { /* JSON fixture of a schema-2 document with identities lacking "note" → decode/restore → every identity.note == "" and other fields unchanged */ }
@Test fun noteSurvivesBackupRoundTrip() { /* setNote → encode backup → decode → note equal */ }
```

- [ ] **Step 2: Run, expect FAIL** — Run: `cd native && ./test.sh` · Expected: compile error `Unresolved reference: setNote` / `note`.
- [ ] **Step 3: Implement** the field (default ""), `LIMITS.NOTE`, `setNote` (via existing `mapIdentity`), and `note = clamp(it.note, LIMITS.NOTE)` in Repair. Note text is not trimmed inside (line breaks kept); only an all-blank note becomes "".
- [ ] **Step 4: Run, expect PASS** — `./test.sh` · Expected: all green (289 + new).
- [ ] **Step 5: Commit** — `git commit -m "feat(n8): identity note field, setNote, backup compat"`

### Task 2: Hint line fades

**Files:**
- Modify: `screens/identity/IdentityPage.kt` (hint BasicText ~line 172)
- Test: `native/app/src/androidTest/.../screens/identity/IdentityPageTest.kt`

**Interfaces:** Produces `private const val HINT_MS = 3500L`, fade `tween(600)`.

- [ ] **Step 1: Failing test** `hintFadesAfter3_5sAndKeepsSpace`: open page; hint text displayed; `mainClock.advanceTimeBy(4200)`; hint node alpha 0 (assert via `SemanticsMatcher` on a test tag `identityHint` with a `hintShown` semantics bool = false) and the tile row's top position unchanged (compare `getBoundsInRoot` before/after).
- [ ] **Step 2: Run** `./atest.sh` (filter class) · Expected: FAIL (hint still shown).
- [ ] **Step 3: Implement**: `var hint by remember(id) { mutableStateOf(true) }`, `LaunchedEffect(id) { delay(HINT_MS); hint = false }`, `Modifier.graphicsLayer { alpha = animated }` (animateFloatAsState, tween 600). Space kept (no AnimatedVisibility).
- [ ] **Step 4: Run** · Expected: PASS. **Step 5: Commit** `feat(n8): identity hint fades after 3.5 s`.

### Task 3: Swipe sub-tabs in To-do and Streaks

**Files:**
- Create: `ui/SwipeTabs.kt`
- Modify: `screens/todo/TodoSection.kt`, `screens/streaks/StreaksSection.kt`
- Test: androidTest `screens/todo/TodoSectionTest.kt`, `screens/streaks/StreaksSectionTest.kt`

**Interfaces:**
- Produces: `@Composable fun <T> SwipeTabs(options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit, label: String, testTag: String, page: @Composable (T) -> Unit)` — draws `Segmented` then a `HorizontalPager` (min height = screen − 190 dp, `pageSpacing = 16.dp`, `verticalAlignment = Top`, as CardsPage). Tap on the switch animates the pager; when the pager settles on another page it calls `onChange` (which plays `Moment.Tap` and writes the setting); an outside change of `value` scrolls the pager.

- [ ] **Step 1: Failing tests**: `swipeLeftOpensBrainDumpAndSavesTab` (swipe left on tag `todoSides` → `app.s.settings.todoTab == TodoTab.Dump`, Dump pane text shown); `swipeRightBackToAreas`; `streaksSwipeSavesStreakMode` (tag `streakSides`, Dots → Flowers, `settings.streakMode == Flowers`, flower legend shown); `tapSwitchStillWorks` (existing tests stay green); `verticalScrollDoesNotTurnPage` (swipeUp on the page → tab unchanged).
- [ ] **Step 2: Run** · Expected: FAIL (no tag / setting unchanged).
- [ ] **Step 3: Implement** `SwipeTabs`; use it in both sections (pages = `AreasGrid`/`DumpPane`, and the streak list body with `flowers` per page). Sync with `snapshotFlow { pager.settledPage }`.
- [ ] **Step 4: Run** all To-do, Dump, Streaks androidTests · Expected: PASS. **Step 5: Commit** `feat(n8): swipe between To-do and Streaks sub-tabs`.

### Task 4: Note feel (heartbeat, thud, low chime)

**Files:**
- Modify: `feel/Feel.kt`, `feel/Synth.kt`, `feel/AndroidFeel.kt`
- Test: `native/app/src/test/.../feel/FeelTest.kt`, `SynthTest.kt`

**Interfaces:**
- Produces: `Moment.NoteOpen`, `SoundName.NoteOpen` (marimba notes one octave below `Open`: 261.63 Hz then 392.0 Hz at +0.08 s, longer decay ~0.9 s); `HAPTICS[Moment.NoteOpen] = longArrayOf(28)` (fallback); `fun heartbeat(totalMs: Long = NOTE_HOLD_MS): List<Beat>` with `data class Beat(val atMs: Long, val strength: Float)`; `Haptics.beats(b: List<Beat>): () -> Unit` and `Haptics.thud(): Unit` (default impls fall back to `pattern`); `Feel.noteHold(): () -> Unit` (heartbeat only, no sound; respects vibration pref) and `FakeFeel.noteHolds` counter.
- Algorithm for `heartbeat`: start interval 700 ms, each next interval ×0.82, floor 180 ms; strength rises linearly 0.35 → 0.8 over the hold; only beats with `atMs < totalMs`.

- [ ] **Step 1: Failing tests**: `heartbeatSpeedsUpAndGetsStronger` (intervals strictly decreasing until floor, strengths non-decreasing, first at 0, all < 4000); `noteHoldRespectsVibrationOff` (FeelCore with fake haptics + prefs vibration=false → no beats); `noteHoldPlaysNoSound` (fake player records nothing); `noteOpenPlaysChimeAndThud`; `synthRendersNoteOpen` (non-empty, peak below clip, lower dominant pitch than Open).
- [ ] **Step 2: Run** `./test.sh` · Expected: FAIL (unresolved).
- [ ] **Step 3: Implement**; in `VibratorHaptics`: `beats` uses `VibrationEffect.startComposition().addPrimitive(PRIMITIVE_LOW_TICK, strength, delay)` when `vibrator.areAllPrimitivesSupported(PRIMITIVE_LOW_TICK)`, else a waveform of 8 ms pulses with amplitudes; `thud` uses `PRIMITIVE_THUD` when supported else the 28 ms pattern. `NoteOpen` plays thud instead of the pattern.
- [ ] **Step 4: Run** · Expected: PASS. **Step 5: Commit** `feat(n8): heartbeat hold haptic, NoteOpen thud and low chime`.

### Task 5: Ring hold gesture

**Files:**
- Create: `screens/identity/RingHold.kt`
- Modify: `screens/identity/IdentityPage.kt` (ring Box)
- Test: androidTest `screens/identity/NoteHoldTest.kt`

**Interfaces:**
- Produces: `class RingHoldState { val progress: Float /* 0..1 */; val holding: Boolean }` and `fun Modifier.ringHold(state: RingHoldState, enabled: Boolean, radius: Dp = 105.dp, slop: Dp = 24.dp, onStart: () -> Unit, onCancel: () -> Unit, onOpen: () -> Unit): Modifier` — down inside the circle starts the hold (onStart → `store.feel.noteHold()`), progress animates linearly to 1 over `NOTE_HOLD_MS`, reaching 1 calls `onOpen`; up early, moving > slop, or the gesture being consumed by scroll cancels (progress eases back to 0 over 400 ms, onCancel stops the heartbeat). `enabled = !buttons` (false while photo buttons show). Ring semantics gain `CustomAccessibilityAction("Open note")`, working any time.
- `const val NOTE_HOLD_MS = 4000L` lives here.

- [ ] **Step 1: Failing tests**: `hold4sAfterButtonsFadeOpensNote` (advance 4100 ms, then down at ring centre, advance 4050, up → node with text "Your note" shown, `app.feel.noteHolds == 1`); `holdBeforeButtonsFadeDoesNothing` (hold at 1 s after open for 4.1 s → no note); `release at 3 s doesNothing`; `drift40dpCancels`; `holdOnTickLabelDoesNothing` (down at the "Thought" label); `verticalScrollFromRingDoesNotOpen`; `talkBackOpenNoteAction` (perform custom action → note shown).
- [ ] **Step 2: Run** · Expected: FAIL.
- [ ] **Step 3: Implement** with `pointerInput` + `awaitEachGesture` (check distance from centre ≤ radius; track drift; `withTimeoutOrNull`-style loop on the frame clock to advance progress); for now `onOpen` sets `noteOpen = true` and shows a minimal placeholder card ("Your note") that Task 6 replaces.
- [ ] **Step 4: Run** · Expected: PASS. **Step 5: Commit** `feat(n8): 4 s ring hold opens the note`.

### Task 6: The note card

**Files:**
- Create: `screens/identity/NoteCard.kt`
- Modify: `IdentityPage.kt` (overlay host)
- Test: androidTest `screens/identity/NoteCardTest.kt`

**Interfaces:**
- Consumes: `setNote` (Task 1), `Moment.NoteOpen` (Task 4), `RingHoldState`/`onOpen` (Task 5).
- Produces: `@Composable fun NoteOverlay(store: AppStore, identity: Identity, morph: Float /* 0..1 open */, onClose: () -> Unit)` — the dimmed, slightly blurred backdrop plus the card (spec "The note card"); `BackHandler` and tap outside the card close; header photo ball/colour, name, "Your note", ✕ (contentDescription "Close note"); body `BasicTextField` (read look until tapped; empty → focused with placeholder); `imePadding` so the card stays above the keyboard; text scrolls.
- Saving: `snapshotFlow { text }.debounce(500)` → `store.act { setNote(it, id, text) }`; on close and on `ON_STOP` → `store.act(important = true) { setNote(...) }`. Close plays `Moment.Close`; opening plays `Moment.NoteOpen`.

- [ ] **Step 1: Failing tests**: `openShowsSavedNote`; `emptyNoteOpensEditingWithPlaceholder` ("Describe who you are as a Independent Engineer…" shown, field focused); `typingAutosavesAfter500ms` (type, advance 600 → `app.s` note updated); `closeSavesImmediately` (type, ✕ at once → saved); `backClosesNote`; `stopFlushesNote` (move lifecycle to STOPPED via `ActivityScenario`/`TestLifecycleOwner` → saved); `switchingIdentityChipClosesOverlay` (open, tap sibling chip → overlay gone, note on the first identity); `longNoteScrolls` (5000-char note → last line reachable by `performScrollTo`).
- [ ] **Step 2: Run** · Expected: FAIL.
- [ ] **Step 3: Implement**; morph timing: open animates `morph` 0→1 over 1500 ms (card alpha/blur/scale per prototype: `k = clamp((m−.6)/.4)`, smoothstep, blur 8 px→0, scale .96→1); close 1→0 over 750–900 ms. The card's transform origin is the diamond-ring bead (upper right of the ring, angle −0.95 rad), so it blooms out of it; the shader's `note()` glow covers M 0→0.7 and the Compose card takes over from 0.6.
- [ ] **Step 4: Run** all identity androidTests · Expected: PASS. **Step 5: Commit** `feat(n8): the note card (starlit look, autosave)`.

### Task 7: The eclipse shader (F1)

**Files:**
- Create: `ui/eclipse/EclipseShader.kt` (AGSL source string + uniform setter), `ui/eclipse/EclipseLayer.kt`
- Modify: `IdentityPage.kt` (layer drawn under the note card, over the page)
- Test: `native/app/src/test/.../ui/EclipseTimingTest.kt`; androidTest `ui/EclipseShaderTest.kt`

**Interfaces:**
- Consumes: `RingHoldState.progress` (T), `morph` (M) from Task 6.
- Produces: `object EclipseTiming { fun backdrop(m: Float, timeS: Float): Float /* 1 → 0.42+0.06·sin(0.8t) as m goes .5→1 (smoothstep) */; fun dim(t: Float, m: Float): Float = max(t*.45f, m*.6f) }`; `@Composable fun EclipseLayer(t: Float, m: Float, ringCenter: Offset, photoRadiusPx: Float, color: Color, modifier: Modifier)` — `RuntimeShader(ECLIPSE_AGSL)` in a `Canvas` via `ShaderBrush`, uniforms `R` (size), `T`, `M`, `TM` (seconds, from `withFrameNanos` only while `t > 0 || m > 0`), `C`, `PR`, `C1/C2/C3` (C2 = hue +42°, C3 = hue −28° mixed 25 % toward dark), `NB` (note box rect); drawn into a `graphicsLayer` at `scale = RES` (start ½) and scaled up. `const val RES` and per-effect switches `GRAIN`, `DUST`, `GHOSTS` (uniform ints) for the trim order.
- Port mode 11 of `note-4.html`: base + chroma corona + rim + bead(.58) + optics(.62, streak + 5 hex ghosts) + dust + vignette + bokeh + shock(.6) + grain, then the backdrop factor. GLSL→AGSL: `vec`→`float2/3/4` aliases are allowed (AGSL accepts `vec3`), `gl_FragCoord` → `main(float2 p)`, loops need constant bounds, no `mod` on negative surprises (use `p - y*floor(p/y)`), return `half4`.
- Reduce motion / API < 33: `EclipseLayer` draws nothing; the ring's progress light (a white arc on the ring stroke, sweep = 360°·t) is drawn by `RingHold`'s owner in all modes.

- [ ] **Step 1: Failing tests**: JVM `backdropIs1WhenClosedAndAbout0_42WhenOpen`, `dimFollowsHoldThenMorph`; device `eclipseShaderCompiles` (`RuntimeShader(ECLIPSE_AGSL)` constructs, `setFloatUniform` for every uniform name succeeds — catches AGSL errors and typos); `reducedMotionDrawsNoShader` (TestApp with nav.reduced = true → hold → note fades in, no `eclipse` tag).
- [ ] **Step 2: Run** both · Expected: FAIL.
- [ ] **Step 3: Implement** and wire into the overlay.
- [ ] **Step 4: Run** `./test.sh` and the androidTests · Expected: PASS. **Step 5: Commit** `feat(n8): F1 eclipse hold animation (AGSL)`.

### Task 8: Phone check and tuning

**Files:** constants in `EclipseShader.kt`/`EclipseLayer.kt` only.

- [ ] **Step 1:** `./install.sh`; with Bifrost in front, open an identity, wait 5 s, hold the ring 4 s by `adb shell input swipe x y x y 4200`, then close with back. Run `adb shell dumpsys gfxinfo com.yashj.bifrost.next reset` before and `… framestats`/summary after.
- [ ] **Step 2:** Expected: median ≤ 16.7 ms, 99th ≤ 33 ms. If not: `RES` ½ → ⅓; then switch off GRAIN, then DUST, then GHOSTS, re-measuring each time. Record numbers in the ledger.
- [ ] **Step 3:** Screenshots at ~1, 2.5, 4 s and open; compare with `note-4.html` F1 at the same seconds; tune strengths to match. Undo any note text typed on the phone; leave Yash's data and settings as found.
- [ ] **Step 4:** Full `./test.sh` and `./atest.sh` green, then `./install.sh` again (atest uninstalls). **Commit** `perf(n8): tune eclipse for M13`.
