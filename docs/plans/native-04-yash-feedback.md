# Yash's feedback after trying N3 (2026-12-10)

Overall: the app is good and the animations don't lag. These are refinements for N4. Theme: simple, clean, symmetric,
less text on screen.

## Everywhere: less text
1. Remove the description line under every section title (Identity, To-do, Playbook, …).
2. Remove the small line under each folder's name (e.g. "Independent engineer" under Coding, "Strong body" under Gym,
   "Fix the login bug" under an area, the first card under a Playbook folder).
3. Remove the description line under the To-do tabs (Areas / Brain dump).

## Animations: everything can overlap
4. Back already overlaps a running zoom. Do the same for every move: tapping a folder while a section is still opening
   must register, and so must back. No waiting for an animation to finish.

## Archived things
5. Archived areas, identities and routines are kept but can't be reached anywhere. Add a way to see them and bring them
   back (e.g. an "Archived" list in Settings).

## Compass → Priorities
6. Rows look dull and dark. The rectangular glow shows past the rounded edge: clip it to the row's shape.
7. Make the colours brighter and fuller, and the look more distinct.
8. The rank number font is decent but could be better.

## Folders (cards pages: Notes, own folders, Playbook folders)
9. "+ New folder inside" and the card box look thrown together. Give them a refined, professional layout where
   "new folder" and "add cards" are two clearly separate, small, clean choices. Choosing "add cards" then opens the
   card writing.
10. The bottom hint ("No cards yet…", "Tap a card…") shows for 4–5 s when the folder opens, then fades out.
11. Remove Play cards entirely (the ▶ button, the menu item and the Player). Keep the app simple.

## Streaks
12. Today's flower has a white/yellow rectangle border. Remove it; no other marker needed.
13. Check-in can't be undone. Allow un-checking on the same day only; past days stay fixed.
14. Dots view: squares are too sharp. Use the small squares with well-rounded corners from Home's Streaks card.
15. Closing Streaks: the white line fading on the 30-day map looks off. Replace it with something nicer (e.g. the whole
    box shines softly).

## To-do
16. Routines: ticking is a tap. Make it a hold (bar fills left to right), and when it completes play a subtle glowing
    line around the row's border, like the glow around a closing folder.
17. Brain dump: remove its description line.
18. Brain dump input ("What's on my mind" + Task / Idea / Worry / Question / Note + the list + Sort) looks thrown
    together. Refine it: the five type chips stay hidden until the field is tapped, then appear with a subtle animation,
    clearly separated from the list below.

## Playbook
19. Same as above: no description lines, refined folder/card layout, no Play cards.

## Seen by Claude (from the N3 review, deferred)
- A scroll that starts on Home's To-do card builds To-do early (270–420 ms lost while scrolling).
- Deleted folder page changes shape mid zoom-out; pen/▶ there can open an invisible sheet.
- Typing in a folder's card box recomposes the whole page.
- Home falls back to the first Playbook card when every planned card is deleted (untested).
