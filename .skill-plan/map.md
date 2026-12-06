SKILL MAP: Build the Becoming Android app        backbone: superpowers (inline) — a disciplined, test-first build for any stack; the cheap inline mode, not subagent-per-task

| # | Step | Skill(s) | Which part | Why this one | Rough tokens |
|---|------|----------|-----------|--------------|--------------|
| 1 | Tech design | Claude directly, then plan-eng-review | review of the written design | plan-eng-review locks in architecture, data flow, edge cases and the test plan, with a checklist (a quality gate I wouldn't run on my own) | ~120k |
| 2 | Implementation plan | superpowers:writing-plans | whole | turns the design into small tasks with named tests; checks spec coverage | ~80k |
| 3–8 | Scaffold + slices A–E | superpowers:executing-plans + superpowers:test-driven-development; lends: react-patterns, react-testing (+ axe "Accessibility Assertions"), security-review "2. Input Validation" (backup import); superpowers:systematic-debugging for stubborn failures | whole loop; sections | the red-green-refactor loop with a completion check per task; React and Testing Library rules on query priority and userEvent | ~1.5–2.5M over all slices |
| 9 | Polish | make-interfaces-feel-better + app-design-studio → references/motion-and-sound.md + frontend-a11y | whole; section; focus sections | your own motion/sound rules (learned on a real Android phone), the polish checklist, focus handling for sheets and layers (the app is a web view, so web ARIA rules apply, not native Android ones) | ~150k |
| 10 | Reviews | senior-dev-review (after each slice), senior-dev-audit (before release) | whole | plain-English review that reads the code around each change; one whole-repo audit at the end | ~250k |
| 11 | QA | qa (gstack) + e2e-testing | whole; whole | qa = find, fix and re-check with a regression test per bug; e2e-testing = Playwright patterns for the CI suite | ~300k |
| 12 | APK release | Claude directly + app-design-studio → "Step 6 — Release" + github-ops → "CI/CD Operations" + superpowers:systematic-debugging | sections; whole when CI fails | your release rules (same id, key, storage, old-data test); exact `gh` commands to read failed CI logs; root cause first, because every Android fix costs a CI run | ~250k |
| 13 | Handoff + lessons | Claude directly | — | updating docs is quick; skill-plan Stage 5 logs the lessons | ~30k |

Slash-only (you start these): none
Asks you first: step 3 (create the private GitHub repo with gh, make the signing key, add secrets, push) and step 12 (make the release)
Done directly: the storage and migration layer (versioned IndexedDB upgrades, fake-indexeddb in tests, old-data fixtures per version: no installed skill covers IndexedDB), step 13, the writing part of step 1, and the Capacitor/Android setup inside steps 3 and 12 (no installed skill covers Capacitor or Android signing for web apps)
Total: ~2.5–3.5M tokens over several sessions. Most expensive: steps 3–8, the build. A cheaper option isn't recommended (it would skip tests).
Runners-up:
- Backbone gstack (office-hours → plan reviews → ship): stronger product reviews, but heavier and built for web apps going to production.
- Backbone ECC (tdd-workflow + /react-review): similar; superpowers' plan → execute hand-off is tighter.
- superpowers:subagent-driven-development: about 6–10× the tokens for little gain on a one-person app.

Coverage gap: no installed skill for Capacitor, Android signing or local notifications; these are done directly.

## Blend recipes
- **Steps 3–8 (build).** Owner: superpowers:executing-plans, which requires TDD and verification-before-completion.
  - Borrows react-patterns (whole, small) for component and state rules.
  - Borrows react-testing → "Query Priority", "User Interaction with userEvent" and "Async Patterns" for component tests.
  - Conflict rule: the plan's task steps win; React rules apply inside them.
- **Step 9 (polish).** Owner: make-interfaces-feel-better (checklist).
  - Borrows app-design-studio references/motion-and-sound.md for performance rules and the sound kit.
  - Borrows frontend-a11y focus sections (focus trap and return for sheets and layers).
  - Conflict rule: if motion clashes with smoothness on the phone, motion-and-sound.md wins.
- **Step 11 (QA).** Owner: qa (gstack) on the running dev server at 390×844. e2e-testing shapes the Playwright suite that runs in CI.

Second opinion: 4 suggestions, 4 accepted.
- Debugging plan and CI log commands added to the build and release steps.
- Input-validation check added for backup import.
- Accessibility switched to web rules (frontend-a11y + axe in tests).
- Storage layer marked as direct, with its method named.
