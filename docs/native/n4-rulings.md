# Rulings and deferred minors (N4a + N4)

## native-04a-refine
- Ruling: N4a (Yash feedback) runs before N4 Tasks 1-6; branch native-n4 from main 16e72c2 — cost none
- Task 1: Ruling: the small label above each title ("Who I'm becoming") stays; only the line under the title goes — Yash named the line below the heading — cost: one more removal if he meant both
- Task 1: Ruling: GlassFolder loses its `line` param everywhere (Identity, areas, cards folders, Priorities tile) and NewFolder("Add") loses its sub-line — cost none
- Task 1: Ruling: removed the N3 test longNoteLineClampedOnTile (no tile line any more) and the intro asserts in older tests — cost none
- Task 2: Ruling: a tap mid-open snaps the opening page to fully open (no blend) and zooms the new page from its card — cost: a small jump if tapped very early
- Task 2: Ruling: back during a close removes that closing page at once and closes the next level — cost: the first close's last frames are skipped
- Task 2: Ruling: NavTest pushWhileOpeningOpens lets real time pass (Thread.sleep) because settle() waits on SystemClock — cost: ~0.6 s test time
- Ruling: design picks (P/F/B) sent to Yash as Bifrost-N4a-options.pdf; Tasks 5 and 6 (decided items) run before Tasks 3-4 and the brain-dump half of 6 while he picks — cost none
- Task 5: Ruling: today keeps a faint colour tint on the big streak page (no border anywhere) — still shows which day is today — cost: Yash may want no mark at all
- Task 5: Ruling: dot corners scale with cell size (30% of the cell) instead of a fixed 2.5 dp — matches Home's look on the bigger Streaks cards — cost: none on Home (same size there)
- Task 5: Ruling: the close "shine" fills the tracked card area (title + map) for streak cards only; other cards keep the edge glow — Yash asked for it on Streaks — cost: two landing styles
- Task 5: Ruling: TodayNoBorderTest compares edge pixels against the empty far-right pixel on a black box (captured images are opaque) — cost: none
- Task 6: Ruling: routine rows — hold 650 ms ticks/unticks (fill + glowing edge), a plain tap toasts "Hold to tick", the menu moves from long press to double tap (long press is now the tick) — cost: Yash has to learn double tap for the routine menu; TalkBack keeps a plain "Tick" action and a "Routine menu" action
- Task 6: Ruling: committed in two parts (routines now, brain dump after Yash's B pick) — the brain-dump look is one of the three open picks — cost: none
- Task 3: Ruling: Yash picked PB neon (design rounds 1-2): colour gradient fill clipped to the row, 1.5 dp colour outline, white rank badge with the number in a deep shade of the colour (Geist extra-bold, tabular) instead of Doto digits; no outer glow, so nothing draws past the row — cost: less glow than the mock's outer halo
- Task 3: Ruling: priorityRowsClipGlow samples the four corners of the row frame against the page colour at the far right (first version sampled above the row and passed on the old code) — cost: none
- Task 4: Ruling: the plan's "two small buttons" layout was replaced by Yash's design-round pick: a small centred Folders | Cards switch (A2 stretch + A3 glow, teal→sky) over a HorizontalPager; a folder holding folders opens on Folders, else on Cards; "+ New folder inside" / "+ New card here" are gone (New folder tile on the Folders side, card box always on the Cards side) — cost: one more tap to reach cards in a folder that has both
- Task 4: Ruling: tests became onlyFoldersOpensOnFolders, swipeLeftShowsCards, hintFadesAfterOpen (plan named twoSmallChoices/addCardsOpensBox for the old layout) — cost: none
- Task 4: Ruling: the pager is at least screen height − 190 dp, so a swipe anywhere below the switch turns the page (found on the phone: a short Folders side ignored swipes lower down) — cost: some empty scroll space on short sides
- Task 6: Ruling: brain dump = Yash's M3+ and C1 picks: compact field (48 dp, 15 sp, 36 dp gradient + button with a 0.92 press, concentric 22/18 dp corners), a pink→violet→blue ring turning while focused (rememberInfiniteTransition, so tests idle), chips rise in one by one on focus and hide when the field is left empty; the chosen chip fills with its colour and shows a tick; a new item drops in with a one-off sweep of its type colour; the Sort it count hops — cost: the field's accent stays the type colour for the cursor only
- Task 6: Ruling: the quick-dump sheet (+ button) shares DumpInput, so it gets the same field and chips — cost: none

## native-04-settings-safety
- Task 1: Ruling: sound/volume/vibration switches kept (DESIGN §1.8 lists them) though web v0.2.1 dropped them — FeelCore gets prefs(FeelPrefs) fed from Root on change — cost: 3 more switches if Yash still wants none
- Task 1: Ruling: Archived list (areas, identities, routines + Restore) added to Settings per Yash N3 feedback 5; a restored area comes back unranked, an identity brings its archived area back — cost: none
- Task 1: Ruling: the "Settings come in the next build" test (fabHoldSaysSettingsComeNext) removed; holdOpensSettings replaces it
- Task 2: Ruling: replaceAll(store, ok, now) takes the files from store.daily (DailyJobs) instead of separate snaps/photos params — one source for the app's files — cost: none
- Task 2: Ruling: readBackup now decodes a sound file in one go and runs only repair steps 4–5 (new shared tidy()) — the full per-entry repair took ~1.3 s warm on the M13; fixtures and RepairTest unchanged and green — cost: a file that decodes but has a subtle structural issue the zod-equivalent checks miss would skip per-entry repair (same as load())
- Task 2: Ruling: the 3-year "preview under 2 s" timing moves to Task 6 (speed-compiled build); the debug test APK runs interpreted (2.2 s warm, 6 s cold). RestoreTest checks the read runs off the main thread and "Reading the backup…" shows meanwhile — cost: if Task 6 misses 2 s, it is listed for Yash
- Task 2: Ruling: the core restore tests are JVM (app/RestoreTest.kt: snapshot first, photos kept, photos written); UI tests in androidTest RestoreTest with a fake picker (LocalFilePicker) — cost: the real system picker is only checked by hand
- Task 2: Ruling: Back up now / Restore stacked full width ("Restore from backup" wrapped in a half-width button)
- Task 3: Ruling: Boot.Broken carries adopt(id)/fresh() that write the chosen state and return a Ready store (BifrostApp.adopted keeps it for a recreated activity); boot() takes a files dir so tests boot real files — cost: none
- Task 3: Ruling: newer screen's Export backup = buildNewerBackup (the raw document untouched, under its own schema version, no photos) — this app can't tell which photos a newer schema uses — cost: photos missing from that one export
- Task 3: Ruling: "We fixed N small problems" is a sheet (Fixed) opened at boot over Home — cost: none
- Task 4: Ruling: SKIPPED for now — Yash's memory note "intro polish later": show intro options in the motion lab first and ask what he wants changed; brought to him as a design pick after Task 6 — cost: no app-open intro until he picks
- Task 5: Ruling: hints already done — the web has one Hint (Cards page "Tap a card to edit or delete it."), native CardsPage already fades it (N4a T4); ui/Hint.kt exists — cost: none
- Task 5: Ruling: FontScaleTest split in two (cap = 1.15 via ProvideFontCap; Home's 5 cards disjoint at 1.3 via TestApp fontScale) — cost: none
- Task 5: Ruling: fixed in passing — Compass rename had missed the page titles (Compass page, Priorities, notes/folder small titles said "Overview"); NestedFoldersTest now expects "Compass · Health" — cost: none
- Task 6: Ruling: misses listed for Yash, not fixed here — Home scroll (glow cards; fixing changes the look, his call), Streaks-page scroll, closes 1–2 ms over, 3-year save 77–153 ms (JSON encode cost, background) and late-run loads up to 438 ms — cost: Home scroll stays below 60 fps until he picks a fix
- Task 6: Ruling: probe demo move lists per section not added; measured with finger-like adb presses instead (as N3 did) and a new `--es bench data` for load/save/restore — cost: none
- Task 4: Ruling: built after Yash picked I1 Bridge with a refined rainbow (5 staggered bands, glow stroke, tip light, sheen); timeline 1.5 s; starts after 3 frames + 120 ms so app-start jank doesn't eat the drawing; Home title hidden until the word lands; skipped when reduced motion is on — cost if wrong: Yash may want a different pace, easy to retune in Intro.kt
- Final: Ruling: keyboard-close tested as a JVM rule plus a phone check, not a device test — the test activity never reports the keyboard's insets (tried edge-to-edge and real-time waits) — cost if wrong: a later change to the wiring is caught only on the phone
- Final: Ruling: "Check in" on an identity with some ticks, tapped twice, clears all ticks (reviewer Minor #3) kept Minor — the user can re-tick on the identity page; nothing else is lost — cost if wrong: a few lost ticks after an accidental double check-in

## Deferred minors
- Replace/Cancel stay active during restore (double tap takes two snapshots)
- after Replace, closeSheet can close a different sheet opened meanwhile
- backup photo ids used as file names unchecked (odd ids can fail a restore)
- unknown-size file read whole; huge one shows "damaged" not "too big"
- rotating during recovery "Yes, use it" can need a second tap
- hold then quick tap on a routine opens its menu
- "Hold to tick" toast waits out the double-tap timeout (~300 ms)
- brain-dump ring angle snaps to 0 while fading out
- every dump row builds a ring shader it never draws
