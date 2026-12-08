# Why Bifrost lags on the M13, why the Claude app doesn't, and what we can do

Written 2026-12-08, after the phone traces in [m13.md](m13.md).

## 1. Why the Claude app is smooth on a cheap phone

- **It is a native app.** Anthropic hires its Android engineers for Kotlin and Jetpack Compose (their job posts say
  so). The Claude app on Play is about 70 MB and ships native-code splits per CPU type. To confirm it from the APK on
  Yash's own phone: `adb shell pm path com.anthropic.claude`, pull it, and look for `androidx.compose` classes. This
  is a 2-minute check; it is not needed to make a decision.
- **Native Android draws each frame straight to the GPU.** Compose turns the screen into a list of drawing commands
  once. A separate render thread replays that list every frame. Moving or fading something only changes a number in
  the list; nothing is drawn again from scratch.
- **Native shadows are cheap by design.** Android "elevation" shadows are worked out mathematically by the system,
  not blurred pixel by pixel.
- **The look is flat.** Plain backgrounds, few big glows, no live blur behind content. Motion is mostly sliding and
  fading small things.

## 2. Why Bifrost lags (measured, not guessed)

Bifrost runs inside a WebView, which is Chrome. Chrome has an extra step native apps don't have: before anything
can move, it **paints the page into tiles** (picture squares). On the M13 that painting happens on the same GPU
thread that also shows every frame. So while it paints, frames freeze.

What made it paint a lot, from the traces:

1. **Soft light:** big radial gradients (Home's background, the card glows, the light pools) and blurred shadows.
   With all of them switched off as a test, the lost time per move fell from 465-1,297 ms to 33-349 ms.
2. **Repainting when a move lands:** the folder glass switched from a tint to a live blur and faded for 0.5 s,
   so every folder was painted again, frame by frame.
3. **Small things becoming their own layers mid-move** (the page's blocks rising one by one), which Chrome then had to
   paint again.
4. **The tap itself:** 60-150 ms of JavaScript and layout to build the new page.

At 2.8 device pixels per CSS pixel, the M13 paints about 2.6 million pixels per screen, so every soft effect costs a lot.

## 3. The options

| # | Option | What it means | Smoothness | Effort |
|---|---|---|---|---|
| A | **Keep the web app, make painting cheap** (in progress) | Bake soft light into images; one fixed look per element (no repaint on landing); no live blur; fewer layers | Measured so far: lost time about 3x lower (open Overview 1,231 → ~400 ms; folders 580 → ~180-250 ms). Target: under 2 slow frames per move | Days |
| B | A, **plus a calmer zoom** | Shorter zoom, no full-screen ghost and bloom; the page grows out of the card as one layer. The same feel, with less to draw | Likely near the target | Hours, after A |
| C | **Native glow layer behind the WebView** | Android draws Home's glows and background natively; the web page on top is see-through and flat | Good for Home only; the hardest to keep in sync | 1-2 weeks |
| D | **Rewrite the screens natively** (Kotlin + Compose, like Claude) | Same design, same data (moved from the web database once) | The best possible: like Claude | Many weeks; everything is rebuilt and re-tested |

Not worth it: a bigger APK by itself (a WebView can't use another engine), Crosswalk/GeckoView (huge and outdated),
or forcing software painting (Android doesn't let a normal app choose that).

## 4. Recommendation

Finish **A**, then **B**, measured on the phone after every change, until each move has at most 2 slow frames.
Only if that still feels laggy should we consider **D**, as its own project.

## 5. The workflow for the next phone session (about 30 minutes)

1. Yash: plug in, USB debugging on, Stay awake on.
2. Baseline: `npm run test:phone` on the current code (A so far). One run, 5 repeats per move, about 2.5 minutes.
3. Change one thing at a time. Run again. Keep a change only if its lost time drops:
   - the calmer zoom (B): no bloom, no full-screen ghost
   - the rest of the soft light in images: section page headers, identity, streaks, the folder papers' shadows
   - a lighter tap: build less of the new page on tap
4. Visual check: a screenshot from the phone of Home, Overview and Playbook, sent to Yash to compare the look.
5. Commit what passed, update [m13.md](m13.md), then a test release for the real app.
