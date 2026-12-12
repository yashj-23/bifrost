# N9 design: reminders, the W1 widget, and 4 N8 leftovers

Status: draft for Yash's approval (2026-12-12). Feedback list: `docs/plans/native-09-yash-feedback.md`.

## Why
Yash's past apps failed because he forgot to open them. His first brief also wanted his Playbook rules to "come back
to me" through the day instead of waiting inside the app. N9 adds both, and is the last work before 1.0.

## Goals
1. **Three reminders a day (R2)**, offline:
   - Morning, then afternoon, then night.
   - Each one carries one of today's 3 Playbook cards (`todaysCards`).
2. **A 2×2 home-screen widget (W1)** that shows how many days he has been going, and nudges him to check in.
3. **Fix 4 leftovers** from the N8 review.

## Non-goals
- No laptop version and no sync.
- No AI paste, no custom sounds, no intro changes.
- No TalkBack work.
- No other widget sizes. The widget doesn't animate.

## Anti-goals (a failure even if it works)
- Reminders that nag:
  - more than 3 a day;
  - a check-in reminder after he has already checked in;
  - reminders that can't be turned off.
- A widget that shows a wrong or stale day count.
- Anything that slows the app on the M13.

## 1. Reminders

### When they fire
| Reminder | Default time | Title | Text |
|---|---|---|---|
| Morning | 08:00 | Today's first step, e.g. "Next: Open Chapter 1, solve question 1". With no step: "Day 12 · open Bifrost" | Playbook card 1 |
| Afternoon | 14:00 | "From your Playbook" | Playbook card 2 |
| Night | 21:30 | If not every Home identity has counted today: "Tonight's check-in · 1 of 4 done". Else: "From your Playbook" | Playbook card 3 |

- **Short Playbook:** with fewer than 3 cards, reminders use the cards that exist. With no cards, the afternoon reminder is skipped, and morning and night show only their titles.
- **Tapping** a reminder opens Bifrost on Home. The text expands to show a long card in full.
- **Counted today** uses the app's own streak rule: today has at least `streakMinTicks` ticks.

### Settings
- A new "Reminders" group in Settings has three rows: Morning, Afternoon and Night.
- Each row has an on/off toggle and its time. Tapping the time opens the phone's time picker. (My call: the app has no picker of its own, and building one adds UI.)
- **Saved data:**
  - Uses the existing `settings.reminders` (`morning`, `night`: "HH:MM" or null = off).
  - Adds `afternoon` with the same rules.
  - A missing `afternoon` reads as "14:00". It isn't written to the file until it changes, so the saved file stays the same as the web app's (as the N8 note did).
  - Old backups still load.

### Permission
- Android 13+ asks "Allow notifications?" once, on the first app start after this update.
- If he says no, the Reminders group shows "Notifications are off for Bifrost" with a button that opens the phone's notification settings for the app.

### How it's built (my call)
- **Scheduling:** `AlarmManager.setWindow`, with a 10-minute window per reminder.
  - Needs no special permission, works offline, and adds no new library.
  - Exact-to-the-minute alarms would need a phone setting that Android 14 turns off by default.
- **Rescheduling:** the next run of each reminder is set again:
  - after it fires;
  - after a phone restart (`RECEIVE_BOOT_COMPLETED`);
  - after a time or timezone change;
  - whenever the reminder settings change.
- **Message text** is worked out when the reminder fires, from the saved data, so it's never stale.
- **Notification look:**
  - One channel, "Reminders", using the phone's normal notification sound. He can change it in phone settings.
  - Small monochrome Bifrost icon (the rainbow arc).
- **Samsung caveat:** if Samsung puts Bifrost in "Sleeping apps", reminders can arrive late. The Reminders group shows a one-line hint about this.

## 2. The W1 widget (2×2)
- **What it shows** (board: `design/boards/n9/widget.dc.html`):
  - a big Doto day count with a soft glow;
  - "days going";
  - one dot per Home identity (up to 4), in its colour: hollow until that identity counts today, then filled with a glow;
  - a line: red "Check in tonight" before, green "Done today ✓" after.
- **Day count** = `homeDayN`, the same number as Home's "Day N".
- **No Home identities:** the widget shows 0 and "Open Bifrost".
- **Tapping** the widget opens Bifrost on Home.
- **How it's built (my call):**
  - The app draws the widget as a picture with its own Canvas code and fonts.
  - The widget shows that picture with plain `RemoteViews` (one `ImageView`).
  - This gives the exact board look, with no new library. Glance can't use the app's fonts or glow.
- **When it updates:**
  - after each save (at most once every 2 s);
  - when the day changes (an alarm at the day start, 4 am);
  - after a phone restart;
  - when it's added.
  - The system's own refresh is not used.
- **Size and preview:**
  - Fixed 2×2.
  - In the phone's widget picker it's listed as "Bifrost · days going", with a preview picture.

## 3. N8 leftovers
1. **Closing the note twice:** tapping ✕ (or Back) again during the 0.9 s close does nothing: no second sound, no restart.
2. **TopLayer:** a page's cleanup clears the layer only if it still owns it, and the slot is keyed by its owner.
3. **SwipeTabs:** tapping a tab and then dragging back mid-slide always ends with the tab and the page in agreement.
4. **Test gap:** `verticalScrollFromRingDoesNotOpen` also checks that the page really scrolled.

## Testing
Each piece gets a test that fails first.
- **JVM tests:**
  - the next time for each reminder (day start, midnight, time changes);
  - the reminder text, including the "1 of 4" and no-cards cases;
  - the widget's model (day count, dots, line);
  - settings JSON round-trips, staying the same as the web app's when `afternoon` is unchanged.
- **Device tests:**
  - the Settings rows;
  - alarms are set and set again;
  - the widget picture is drawn and updates after a tick;
  - each leftover's scenario.
- **On the M13:**
  - add the widget and tick, and see it change;
  - set a reminder 2 minutes ahead, and see it arrive;
  - the app stays as smooth as N8.

## Process
1. This doc, approved by Yash.
2. Plan in `docs/plans/native-09-reminders-widget.md`.
3. Built myself in order with TDD.
4. One final review on the most capable model, then fixes.
5. PR into `main`. Yash merges it.
