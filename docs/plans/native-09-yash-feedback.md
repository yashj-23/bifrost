# Native N9: Yash's feedback (2026-12-12, after merging N8 / PR #9)

Everything here comes before the 1.0 release.

## 1. Reminders (new)
Real phone notifications, working offline. Past apps failed because Yash forgot to open them, and the brief wants
Playbook knowledge to come back to him ("3 rotating reminders a day", APP-BRIEF §2).

**Picked: R2, three a day** (morning, afternoon, night). Each brings one of today's 3 Playbook cards. The morning one
also shows today's first step; the night one also reminds him to check in, only if he hasn't yet. Times are set in
Settings, and each reminder can be turned off.

## 2. Home-screen widget (new)
Shows the streaks of each day and how many days he has been going, and reminds him to open the app every day.

**Picked: W1, small (2×2)** (board design/boards/n9/widget.dc.html): a big day count, "days going", four dots
for tonight's check-in (hollow before, filled after), and "Check in tonight" / "Done today ✓".

## 3. N8 leftovers to fix (from the final N8 review)
- Closing the note twice during its 0.9 s close plays the close sound twice.
- TopLayer: the cleanup doesn't check which page set the layer; the slot isn't keyed.
- SwipeTabs: tap a tab, then drag back before the slide ends, and the tab and page can disagree.
- `verticalScrollFromRingDoesNotOpen` doesn't check that the page actually scrolled.

Skipped: the TalkBack leftover (focus and labels on the open note).

## Dropped for good
- App-open intro polish: it's good now.
- In-app "paste from AI": Yash copies AI answers in by hand.
- Custom sounds: the app keeps the marimba.

## After N9
The native Android CI check, then the 1.0 release (`com.yashj.bifrost`, installs over the old Bifrost).

**Scope:** mobile only. Once 1.0 is released and set up on Yash's phone, the project's goal is complete for now.
