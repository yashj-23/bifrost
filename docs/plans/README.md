# Becoming: implementation plans

These plans build [TECH-DESIGN.md](../TECH-DESIGN.md) v2, one plan per stage. Each stage ends with working, tested software. Do them in order, because each one uses the interfaces of the ones before it.

| # | Plan | Ends with | Build-plan step |
|---|---|---|---|
| 00 | [Scaffold and walking skeleton](00-scaffold.md) | a release-signed test APK on Yash's phone, CI green | 3 |
| 01 | [Slice A: shell and data safety](01-slice-a.md) | Home + zoom stack, saving, repair, snapshots, daily backup, export/import | 4 |
| 02 | [Slice B: To-do](02-slice-b.md) | areas, NEXT, hold to mark done, Too big?, routines, brain dump | 5 |
| 03 | [Slice C: Identity and Streaks](03-slice-c.md) | identities, 4 ticks, photo ring, flower calendar, streak maths, big streak page | 6 |
| 04 | [Slice D: Overview, Playbook, ritual](04-slice-d.md) | priorities, notes, folders, cards, Before you start, daily plan, morning ritual | 7 |
| 05 | [Slice E: reminders and AI prompt](05-slice-e.md) | notifications, reminder settings, copy prompt, paste from AI | 8 |

How the work is run: the backbone is superpowers:executing-plans, done inline in this chat with superpowers:test-driven-development. After each slice, senior-dev-review checks it (see [.skill-plan/map.md](../../.skill-plan/map.md)).

## Rules every plan shares

**Each task follows the TDD cycle:**
1. Write the tests listed under **Tests** (the names and assertions are given).
2. Run them and watch them **fail** for the expected reason.
3. Write the code under **Build** (the signatures are given; the body is yours).
4. Run them and watch them **pass**.
5. Run the whole `npm test`, then commit with the given message.

**Other rules:**
- When a task shows no test command, it is `npx vitest run <test file>`.
- A task isn't done until `npm run lint`, `npm run typecheck` and `npm test` all pass.
- Domain functions take `today: DayKey` (or `now: Date`) as an argument, never `new Date()` inside.
- Screens use `getByRole` first and `userEvent`, and each screen test file ends with an `axe` check (`expect(await axe(container)).toHaveNoViolations()`).
- Text lengths are counted in characters as the user sees them: `[...s].length`, so an emoji counts as 1.
- Copy (button labels, toasts, hints) comes word for word from `design/prototype2/index.html` unless a plan gives new copy.
- Never touch these values: `appId` `com.yashj.becoming`, `server.hostname` `localhost`, `server.androidScheme` `https`, DB name `becoming`.
