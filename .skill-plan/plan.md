# Build plan: Becoming (real Android app)

## Goal
Turn the signed-off prototype (design/prototype2/index.html) into a real Android app that Yash installs from his GitHub Releases. The spec is docs/APP-BRIEF.md and docs/APP-GUIDE.md. Built like a software engineer would build it: a written design, a task plan, tests first, reviews and QA. No vibe coding.

## Limits
- Stack: React + TypeScript + Vite + Capacitor (Android). No backend, no account, no AI key.
- Data stays on the phone. Updates must keep data: same app id, same signing key, versioned storage with migrations.
- No Android SDK on this Mac (no gradle or adb), so the APK is built by GitHub Actions. Day-to-day testing runs in the browser at phone size (Playwright) plus unit tests.
- Ask before creating the GitHub repo, before pushing, and before making a release.
- ADHD rules for every report: short, the next action first, one question at the end.

## Done check (whole project)
- The APK installs on Yash's phone and every Built item in APP-GUIDE works.
- Data survives closing the app and installing an update.
- Unit and component tests pass, the e2e suite passes in CI, and the APK builds in CI.
- The final audit has no open high-severity findings.

## Steps
1. **Tech design**: docs/TECH-DESIGN.md.
   - Covers: the data model and schema version, storage (IndexedDB with migrations; photos as files), module layout, navigation (zoom layer stack), the sound and haptics service, Capacitor plugins (Haptics, Local Notifications, Filesystem, Share), the test strategy and the CI design.
   - Done well: every APP-GUIDE feature maps to a module and data; reviewed, with no open questions.
2. **Implementation plan**: docs/plans/*.md, with bite-sized tasks for each slice, each with tests named.
   - Done well: every Built and Planned item in APP-GUIDE has a task, or is listed as later.
3. **Scaffold, tooling and walking skeleton** (changed after eng review, approved 2026-12-06):
   - Vite, React, strict TS, ESLint, Vitest with Testing Library, Playwright with the phone viewport, a Capacitor android project, and the CI workflows.
   - **Asks first:** create the private GitHub repo (`gh`, not Composio), make the release signing key (openssl PKCS12), add the secrets, push.
   - A walking-skeleton APK, release-signed, installed on Yash's phone. It checks plugins under the final CSP, the swipe-away save, the Documents backup write, and update-over-install.
   - Done well: `npm test`, `lint`, `build` and `cap sync` pass; CI is green; the skeleton passes on the phone.
4. **Slice A, shell + data safety**: storage (load, repair, snapshots, single-flight save), daily auto-backup, export/import, the Home stack, zoom layers, pinch out, sheet, toast, the sound kit, haptics, the colour palette and the design tokens.
   - Done well: matches the prototype screenshots side by side; tests cover the navigation stack.
5. **Slice B, To-do**:
   - areas, NEXT, hold to mark done, Too big?, Today max 3, Later, leaving a next step, Routines
   - the Brain dump with types, Sort it, quick capture
   - Done well: unit-tested domain logic plus component tests.
6. **Slice C, Identity and Streaks**:
   - identities, photo, 4 ticks, the flower calendar, editing, a new identity
   - the streak grids, Dots/Flowers, the big streak page
   - real streak maths (current, best, blooms) from stored ticks
   - Done well: streak maths has edge-case tests (gaps, today, month change).
7. **Slice D, Overview and Playbook**:
   - priorities ordering, notes, own folders, playbook cards, pins
   - "Before you start" pulled from pins; today's 3 (least recently seen first)
   - Done well: rotation logic tested.
8. **Slice E, outside-the-screen features**:
   - reminders (local notifications for the night check-in and today's 3)
   - backup export/import (a JSON file), settings (sound, vibration, reminder time)
   - the AI prompt copy and paste for a new identity
   - Done well: a backup round-trip test, and a migration test with old data.
9. **Polish**: motion, sound, haptics, tap areas, text wrap, accessibility (labels, contrast, target size, reduced motion).
   - Done well: the checklists pass; no layout jank in the phone viewport.
10. **Reviews**: a plain-English review after each slice, plus a whole-repo audit before release.
    - Done well: high and medium findings fixed or written down.
11. **QA**: test the running app at phone size, find and fix bugs; an e2e suite of the main flows runs in CI.
    - Done well: a QA report, the e2e suite green.
12. **APK release**: tag v1.0.0 → CI release with a fingerprint check → GitHub Release (asks first). Check Android developer verification for Yash's country.
    - Done well: the APK installs over the skeleton/main builds and keeps data.
13. **Handoff**: update APP-GUIDE marks (Built/Planned), a README with how to build and release, and log lessons.
