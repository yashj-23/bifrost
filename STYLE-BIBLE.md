# Bifrost Style Bible
Status: Round 1 (8 skins) rejected as template-y + same layout. Round 1b sent 2026-12-06 (deliverables/Becoming-theme-round1b.pdf): 5 structures, E Jharokha Mirror suggested. Core feeling: "Becoming someone". Likes Tiimo/Structured + Apple-clean.
Starting guess from owner profile (Trippyyy): light, pastel interface, rounded, pill buttons, Baloo 2, ☰ menu instead of bottom bar, no dark, no glass.

## Inspiration round (2026-12-06), user's own references: ~/code/app ui (ui.pdf 19 pages, 13.mp4, 14.mp4)
- Home = video 13: pinch-out stack of rounded pages in different heights; tap to zoom in. MAIN SCREEN.
- Identity = video 14 dot ring (double-tap replays) + swipeable glowing identity cards, each can hold a photo (pdf p8).
- Streaks = pdf p2 colour habit grids + p1 picture-streak idea (our block-print flowers, from D).
- Liked now: dark ground, glowing gradient squircles, frosted blur over colour/image, rounded corners everywhere, chip that expands circle→pill (p19).
- Taste CHANGED vs Trippyyy profile: dark and glass are now wanted; childish/rounded fonts (Baloo 2, truck art) are not. No bottom bar.
- Prototype 1 (3 looks: Night Glow / Frost / Daylight): design/prototype/index.html → https://claude.ai/artifact/2LAqodEC7YfpY54vj3CHoB

## Direction (Round 1)   | Element | Decision | Reference | Keywords |
## NO list               | # | Never use | Why / note |
## Round 2 decisions     | Element | Decision | Reference | Keywords |

## Polish round v0.2.1 (2026-12-07), from Yash's v0.2.0 phone feedback (docs/feedback/2026-12-07-v0.2.0.md)
Lab: design/motion-lab/index.html → https://claude.ai/artifact/NkoZ3rcdNCwKB5unyMW5jM (pick by code; ★ = suggested)
- Motion: M1★ Depth blur (Home sinks and goes soft-blurred behind the growing card; blur is a pre-blurred copy whose opacity animates, never an animated filter) · M2 Light bloom (colour flash from the card) · M3 Clean spring (no blur, cheapest). Pinch-back is live in all: the page shrinks toward its own card, corners round, Home sharpens as you pinch, then it lands in the card.
- Title: T1★ aurora wordmark, centred · T2 white with halo + rainbow line · T3 rainbow bridge arc
- Card glow: G1★ aurora wash (two hues, soft stops) · G2 rim light · G3 light orb
- Overview: O1★ big centred title · O2 centred title + identity dots
- Decided (not a choice): no Sound/Vibration settings (sound full, vibration on); no top-right menu; hold + (650 ms ring) opens Settings: Daily backup, Back up now, Restore.

### Yash's picks (2026-12-07): M2 light bloom · T1 aurora title · G2 rim light · O1 big Overview + O2's 4 dots, small (5 px), below it
- Every card's text centred: titles centred; Identity gets a centred title, "Day N" centred under the rings; To-do title + "Today" under it; Streaks title on top, "N of last 35 days" centred under the grids; Playbook title + "N reminders today", "Today's reminder" small, reminder text 14.5 px centred.
- G2 + blended ground (lab B1): faint aurora on the Home ground, each card's light spills onto it, card fill tinted 7 % with its colour, so cards and background read as one surface. Waiting on Yash's OK in lab v2.

## v0.2.2: speed on old phones + app-open intro (2026-12-08)

| element | decision | reference | keywords |
|---|---|---|---|
| Light pools | Same B1 look, drawn with two soft radial gradients, no `filter:blur` | src/ui/PageCard.css | cheap on Mali GPUs |
| Zoom speed | ~1.3× slower: open 780 ms, close 680 ms, bloom 980 ms, softer ease | src/nav/zoom.ts | "slow and smooth" |
| App-open intro | "Bifrost" big at screen centre under a 3-line rainbow arc, sheen sweeps, then it flies into the title spot and the cards rise one by one. Once per app start; a tap skips it | src/screens/home/opening.ts | bridge, calm start |
| Sound start-up | AudioContext made 2.6 s after start (after the intro) or at the first touch, never on a tap's animation | src/App.tsx | no first-tap hang |


## N4a picks (2026-12-10), board design/boards/n4a/Bifrost-N4a-options.pdf
| Element | Decision | Reference | Keywords |
|---|---|---|---|
| Priorities rows | P2: tinted row + glowing number badge, but much brighter, "poppy" colours (blue, purple, orange were dull) | n4a-P.png | vivid, neon on dark |
| Folder page | F2: Folders / Cards switch, but less common: a unique switch style, an animated change, swipe between the two sides | n4a-F.png | unique, professional |
| Brain dump | B1: chips hidden until the field is tapped, then rise in; add small subtle animations, professional | n4a-B.png | subtle, interactive |
- Rule from Yash: dark theme stays, but colours must never look dull: bright, saturated accents.
| Priorities colour | PB neon: almost solid colour fill, glowing outline, white number badge with the number in the area's colour | n4a2 live.html PB | bright, poppy |
| Brain dump motion | M3 glow (pink field glow on tap, chips rise, new item lands with a fading glow), needs more refinement | n4a2 live.html M3 | glow, subtle |
| Folder switch | S1–S3 rejected: too big and too common. Wants small, subtle, unique; liked S3's vibrant teal→sky gradient. The folder tiles there looked dull | n4a2 live.html | small, vibrant gradient |
| Folder switch (round 3) | T1's sliding knob + T2's small size, centred under the title (not left/right); subtle animation. Folder/card tiles stay as elsewhere in the app | round3.html | small, centred, glide |
| Brain dump | M3+ approved (turning gradient ring on the field, colour sweep on a new item, count hop); refine how the type chip shows it's selected | round3.html | refined glow |
| Folder switch (final) | Small centred bar under the title, teal→sky knob; A2 stretch move (front edge first, back catches up) + A3's fading glow behind it; swipe follows the finger (drag left = Cards) | round4.html A2+A3 | stretch, glow trail |
| Brain dump type chips (final) | C1: chosen chip fills with its colour, a small tick pops in | round4.html C1 | fill, tick |
| Brain dump field | Smaller and more refined than the 52 px field (not "immature"); keeps M3+'s turning gradient ring | round4.html | refined, compact |

## Native N4: app-open intro (2026-12-11)
| element | decision | reference | keywords |
|---|---|---|---|
| App-open intro | Yash picked **I1 Bridge** (board design/boards/n4/intro.html), asked for a more finished rainbow. Built: 5 soft pastel bands drawn one after another (45 ms apart) with a faint wide glow stroke under each (no blur) and a small light at the tip of the outer band; "Bifrost" rises in under it with a light sweep, flies up into Home's own title (Home's title stays hidden until it lands), then the dark lifts and the cards rise one by one. 1.5 s, once per app start, tap skips, off with reduced motion | native screens/home/Intro.kt | bridge, calm start |

## Native N5 picks (2026-12-11, board design/boards/n5/colors.html)
| element | decision | reference | keywords |
|---|---|---|---|
| Folder switch knob + new-card + | **A1 ruby red** #E11D48: knob ruby with white text and a soft red glow; the + is a soft red ring (#E11D48 at ~12% fill, #FB7185 sign, #E11D48 at ~33% border) | FolderSwitch.kt, CardsPage.kt | refined, not blue |
| Brain-dump ring | **R2 red comet**: a short red light (#FB7185 → #E11D48) travelling round a dark track, 3.5 s a round; the + stays dark with a red sign | DumpPane.kt | minimal, clean |
| Streak check | **G2**: bright square with a light core, a fuller halo of its colour, today's checked square breathes slowly | DotGrid.kt, ref design/boards/n5/streak-glow-ref.jpg | glow, alive |

## Native N6 (2026-12-11, board design/boards/n6/folders.html: none of F1–F3 / E1–E3 picked)
| Element | Decision | Reference | Keywords |
|---|---|---|---|
| Folder | Keep N5's look exactly (papers 92 dp, photo balls 62 dp, rounded corners, frost, row spacing); only the folder gets smaller: inset 12 dp each side, front 88 dp tall | Yash 2026-12-11 | same look, smaller |
| Folder close ring | Sits 10 dp outside the folder (like F3), never touching it | Yash | even gap |
| Home rows (Identity, To-do) | No black edge fade, no dots or peek; everything else unchanged | Yash | clear edges |

NO: bigger papers or balls in folders (F1, F2), a different frost, page dots or peeking items on Home rows.

## Native N8: identity note (2026-12-11, boards design/boards/n8/note.html → note-4.html)
| Element | Decision | Reference | Keywords |
|---|---|---|---|
| Hold animation | **F1** = round 3's E6 "Cinematic" eclipse + bokeh + light wave: photo goes dark, colour-fringed corona (stronger top-right), diamond ring top-right with a long horizontal film streak and hexagon lens ghosts, darker screen edges; soft bokeh discs drifting up; one light wave rolls out at the flare; fine film grain | note-4.html F1 (mode 11 shader) | eclipse, cinematic, subtle extras |
| Note opening | **N1 bloom**: a soft glowing shape grows out of the diamond-ring point and becomes the note, blur → sharp, ~1.5 s; the eclipse stays alive behind it at ~40 %, slowly breathing | note.html N1, note-4.html | bloom, alive behind |
| Note look | **L2 starlit**: deep dark card #0D0D13, a few faint still stars, thin rim light in the identity colour, deep shadow; photo + name + ✕ header, big text | note.html L2 | starlit, calm |
| Rejected | Round 1 H1–H4 (too simple), round 2 R1/R2/R4, eclipse E0–E10 except E6 as base | Yash | — |
