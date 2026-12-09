# Plan: Bifrost as a native Android app

**Goal:** Bifrost rebuilt as a native Android app (Kotlin + Jetpack Compose). It does everything web v0.7.3 does,
with the native look and zoom Yash approved in `native/` (test app v4, 2026-12-10). It is released as the app Yash
uses every day.

**Done when:**
- Every v0.7.3 feature in the inventory (step 1) is ported or was cut on purpose with Yash's OK.
- On the M13: every zoom closes in under 15 ms lost, and every open loses under 120 ms (probe in `native/`).
- Data survives an app update and a phone restart. Backup and restore work.
- Text stays readable at the OnePlus system font size.
- v1.0.0 is installed on Yash's phone, signed with the existing key, and released on GitHub after he says yes.

**Limits:**
- One person, offline, no account, no AI key.
- Keep the app simple: refine, don't add.
- Ask before every push and every release. The keystore is never committed.
- Test on the Galaxy M13. Use git/gh, never Composio.
- Moving data is low priority. Only Yash's test data exists now; his real goals and folders come after v1. An
  optional import of a web backup file is for testing only.

## Steps

1. **Feature inventory + native design** → `docs/native/DESIGN.md`
   - Contents:
     - every screen, sheet, gesture and rule in v0.7.3, each marked port / cut / later
     - the data model (same fields as the web schema)
     - storage, backups, nav stack and zoom, look tokens, sound/haptics, test approach
   - Done well: nothing in src/ is missing from the list; each open choice has one recommendation.
   - Yash confirms the cuts.
2. **Build plan** → `docs/plans/native-0X-*.md`
   - Slices of tasks, each with its tests named and its done check.
   - Done well: every inventory line maps to a task, and the plan is shorter than the code it describes.
3. **Foundation (slice N0)**
   - `native/` becomes the real app: id `com.yashj.bifrost.next` while building, so it installs next to the
     web app.
   - Contents:
     - data model and storage with atomic saves
     - daily auto-backup
     - domain rules ported with unit tests: dates in London time, streaks, routines, areas, identities, folders,
       playbook day plan, undo
     - nav stack and zoom (from the test app), look components, back gesture and pinch
     - Home with live data
   - Done well: domain tests match the web tests case for case, and Home opens on the phone with data.
4. **Slice N1: Identity + Streaks**
   - Identity: identities, the 4 hold ticks, photos, flower calendar, edit/new sheets, folders.
   - Streaks: grids, big streak page, check in, streak rule.
5. **Slice N2: To-do**
   - Areas grid and area page: NEXT, hold done, Today/Later, notes, edit/archive.
   - Also: routines, brain dump + Sort it, and the To-do card on Home.
6. **Slice N3: Overview + Playbook**
   - Overview: Priorities, Notes.
   - Playbook: folders inside folders, the cards page, Play cards, the 7-day card plan, today's card on Home.
7. **Slice N4: Settings and safety**
   - Settings: backup/restore and export.
   - Safety: the recovery screen, sounds + haptics, the app-open intro.
   - Optional: import a web backup file (test data only).
8. **Review the whole app**
   - One independent code review, with the findings fixed.
   - Done well: no must-fix left open.
9. **Phone QA + speed check on the M13**
   - Every screen opened. The probe numbers are written to docs/perf/m13.md.
   - Big system font checked on the OnePlus.
   - Done well: meets the "done when" speed numbers, and Yash's phone check passes.
10. **Release v1.0.0** (asks first)
    - Switch to the id `com.yashj.bifrost` and the existing signing key. It then installs as an update over the web
      app; the old web data stays behind unless imported.
    - GitHub release with the APK.
11. *(optional, later)* **Reminders + AI paste** (old Slice E Part B, never built). Only if Yash still wants them
    after v1.
