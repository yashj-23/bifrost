# Plan: bring back the glow, blur and bloom, and keep it smooth (2026-12-09)

## Goal
Yash wants the v0.7.1 look back (folder blur, glass blur, glows, the light bloom on open) with v0.7.2's smoothness
or better, on his Galaxy M13 (Mali-G52). Decide, with evidence, between staying web and going native.

**Done when:** a build on his phone has every effect he misses, and the phone probe shows each move within budget
(at most 2 frames over 25 ms, none over 50 ms), and Yash says it feels smooth.

## What the research says (2026-12-09)
- Live CSS blur (`backdrop-filter`) is a known GPU cost on phones; the standard fix is a **pre-blurred image** when
  what's behind the glass is static (zudo-css-wisdom, markodenic, uxpilot; shadcn-ui issue #327: "not JavaScript, a
  painting problem"). Our folder blur only blurs the folder's own papers, which never move: it can be baked.
- Our own M13 traces agree: the cost was repainting (blur and gradients redrawn on every class change and scale),
  not the effects existing. An effect drawn once as an image and then only moved/scaled/faded is nearly free.
- Native Android draws blur with `RenderEffect` (Android 12+, on the GPU's render thread). Haze (Chris Banes) gives
  frosted glass in Jetpack Compose, with a performance mode; on weak GPUs it is still a cost ("You cannot know what
  hardware Android devices have", r/androiddev). The Claude app is native Compose with a flat look.
- Capacitor apps are known to do worse than native on older Android phones (r/ionic, r/capacitor threads).

## Steps
1. **Pin the target look.** Phone screenshots of v0.7.1 vs v0.7.2 side by side for each missing effect (folder blur,
   glass rows, Home glows, bloom). Yash ticks which ones he wants back. Done: a short list with pictures.
2. **Web spike: effects as images** (1-2 days). On the Dev build: folder papers blurred into baked images (one per
   palette colour, or the papers drawn again under the front with `filter: blur` once, on their own layer); the
   bloom as a pre-made glow image scaled and faded (transform + opacity only); the ghost from the baked card face;
   glass rows over pre-blurred glow images. Measured with `npm run test:phone`. Done: look matches step 1, numbers
   no worse than v0.7.2.
3. **Native spike** (2-3 days, parallel-able). A separate test app (own app id, installs next to Bifrost) in Kotlin +
   Jetpack Compose: Home with the 5 glow cards, the Playbook folder grid with live Haze blur, and the zoom with the
   bloom (shared-element transition). Measured with `adb shell dumpsys gfxinfo` (janky frames, 90th/99th percentile).
   Done: Yash can open it; numbers recorded in docs/perf.
4. **Pick, with Yash.** Both builds on his phone, same three moves. He picks by feel; the numbers are the tie-breaker.
   Done: a decision written in docs/perf/smooth-options.md.
5. **Build the chosen path.**
   - Web won: finish the baked effects for every screen, keep the probe green, remove dead CSS. Days.
   - Native won: a written plan for the rewrite (screens, data move from the web database to Room once, the 515
     tests' behaviour re-pinned as Kotlin tests), then build slice by slice with TDD. Weeks.
6. **Review** the change. Done: no must-fix left.
7. **Phone check and release** (asks Yash before push and release).

## Risks
- Baked images can't follow content that changes (a folder's paper colour): need one image per palette colour, or a
  cached `filter` layer. Checked in step 2.
- The native spike could look smooth only because it is small; step 3 must include the heaviest screen (Home).
- A rewrite loses the web version's tests and finished features until rebuilt; only worth it if step 4 shows a
  big, felt difference.
