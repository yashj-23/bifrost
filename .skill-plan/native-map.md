SKILL MAP: Bifrost native app        backbone: superpowers (inline: writing-plans → executing-plans + TDD → review), the chain that built v0.1–v0.7 (rated 4 here)

| # | Step | Skill(s) | Which part | Why this one | Rough tokens |
|---|------|----------|-----------|--------------|--------------|
| 1 | Feature inventory + native design | Claude directly + android-clean-architecture | sections "Domain Layer", "Data Layer: Repository Implementation", "Error Handling" | inventory is reading our own src/; the sections give plain repositories + error handling (skip multi-module, DI, use-cases: too much for a one-person app) | ~110k |
| 2 | Build plan | superpowers:writing-plans | whole | the planner that wrote plans 00–05; names every test per task | ~100k |
| 3 | Foundation N0 | superpowers:executing-plans + superpowers:test-driven-development; lend: kotlin-testing, kotlin-coroutines-flows, compose-multiplatform-patterns, /gradle-build | whole; Compose: sections "Stable Types" + "Avoid Allocations" only; /gradle-build when a build breaks | executing-plans + TDD kept slices A–D on track; kotlin-testing for test setup and coroutine tests; /gradle-build fixes Gradle/AGP errors fast | ~500k |
| 4 | Slice N1 Identity + Streaks | same as 3 | whole | same loop per slice | ~400k |
| 5 | Slice N2 To-do | same as 3 | whole | same | ~400k |
| 6 | Slice N3 Overview + Playbook | same as 3 | whole | same | ~400k |
| 7 | Slice N4 Settings + safety | same as 3 | whole | same | ~250k |
| 8 | Review the whole app | kotlin-reviewer (agent) | whole | one main review (guide: one per change); it knows Kotlin, coroutine and Compose pitfalls and decides must-fix | ~150k |
| 9 | Phone QA + speed on the M13 | Claude directly + superpowers:verification-before-completion | whole (gate) | our own M13 probe is the right tool; the gate makes every "passed" quote the probe's numbers | ~120k |
| 10 | Release v1.0.0 | Claude directly + app-design-studio | section "Step 6 — Release" | Yash's own release checklist: same id + key, seed data and check it survives the update, verify the signed APK | ~50k |
| 11 | (optional) Reminders + AI paste | same as 3 | whole | only if Yash still wants them | ~250k |

Asks you first: step 1 (confirm cuts), step 10 (push + release), every push in between.
Done directly: steps 9 and 10 (no installed skill for an Android phone probe or for our release flow). Step 1's
inventory is direct too.
Total: ~2.5M tokens for steps 1–10, across several sessions. Most expensive: the four build slices (~1.45M).
Cheaper option: build each slice in one pass with a single review at the end, saving ~20%. That carries more risk
of rework.
Runners-up: step 8 could use /orch-review (several reviewers) for more depth at ~3× the cost. Steps 3–7 could use
superpowers:subagent-driven-development (fresh helper per task, about 6–10× the tokens) instead of inline.

Coverage gap: no installed skill for Android device QA or the Play/APK release flow, so those are done directly.

Blend recipe, steps 3–7: owner superpowers:executing-plans (+ test-driven-development). Lent whole: kotlin-testing
(test setup, coroutine tests), compose-multiplatform-patterns (state, performance), kotlin-coroutines-flows
(storage and timers). Conflict rule: the plan and TDD win. Performance rules from docs/perf/m13.md win over generic
Compose advice (cached layers, no live page blur, no moving cards inside cached layers).

Second opinion: 5 suggestions, 5 accepted (part of android-clean-architecture only; /gradle-build as build fixer; app-design-studio release checklist; verification gate on phone QA; one main review, kotlin-reviewer; Compose patterns trimmed to 2 sections).
