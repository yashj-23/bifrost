SKILL MAP: glow, blur and bloom back, smooth on the M13     backbone: superpowers (TDD), as for the whole app

| # | Step | Skill(s) | Which part | Why this one | Rough tokens |
|---|------|----------|-----------|--------------|--------------|
| 1 | Pin the target look (v0.7.1 vs v0.7.2 screenshots) | app-design-studio | Ground rules (show, codes, ★ suggested) | Yash's own way of choosing a look | ~20k |
| 2 | Web spike: effects as images | Claude directly + app-design-studio | references/motion-and-sound.md (perf rules) | our phone probe and bake script already exist; the reference has the lag rules learned on a real Android phone | ~150k |
| 3 | Native spike: Compose + Haze test app | Claude directly + compose-multiplatform-patterns | whole (small) | no installed skill for Haze, RenderEffect or gfxinfo; the patterns skill covers state and Compose performance | ~250k |
| 4 | Pick with Yash on the phone | app-design-studio | Step 3 (preview build he can touch) | separate app id side by side, ask how it feels | ~15k |
| 5 | Build the chosen path | superpowers:writing-plans → superpowers:executing-plans + test-driven-development; if native, + android-clean-architecture, kotlin-testing | whole chain | the app's agreed backbone (build with skills, TDD) | web ~300k / native ~2M+ |
| 6 | Review | senior-dev-review | whole | plain-English review, used on every slice so far | ~80k |
| 7 | Phone check + release | Claude directly (phone probe) | — | our probe measures on the M13; release asks first | ~60k |

Asks you first: step 7 (push and release); step 3 installs a second test app on your phone.
Done directly: steps 2, 3, 7 (no installed skill for WebView GPU tuning, Haze/RenderEffect or Android frame stats).
Coverage gap: nothing installed for Android graphics performance (gfxinfo, Perfetto, RenderEffect).
Total: ~0.9M tokens if web wins; ~2.5M+ if native wins (the rewrite is the big part).
Runners-up: benchmark-methodology for step 7 (dropped: our probe already does stable before/after runs on the
phone); make-interfaces-feel-better for polish in step 5 (add if the look needs finishing).
Second opinion: skipped (you asked for speed; the map's only real choices are steps 2-3, both direct).
