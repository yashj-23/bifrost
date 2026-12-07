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

