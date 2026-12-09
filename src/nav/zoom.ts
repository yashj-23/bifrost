// The zoom (TECH-DESIGN §6, motion-and-sound.md rules 1 and 3). v0.8 "calm zoom": the page grows out of the tapped
// card and fades in, as one layer; Home sinks to scale(.95) and dims. Going back, the page shrinks into its own card
// (from wherever a live pinch left it) and fades. Only transform and opacity animate.
// History: v0.2.1 was Yash's pick M2 "light bloom" (a colour bloom plus a full-screen ghost of the card); v0.8 drops
// both, as they cost the M13 about half its lost frame time (docs/perf/m13.md).
// v0.2.2 (Yash: "a bit too fast"): about 1.3x longer, and an ease that starts a little softer, so a dropped first
// frame on a slow phone does not show as a jump.
export const EASE = 'cubic-bezier(.3,.9,.3,1)'
export const PUSH_MS = 780
export const POP_MS = 680
const FADE_MS = 150
const BOUNCE_MS = 380
const UNDER_SCALE = 0.95
const UNDER_OPACITY = 0.25
const UNDER_COVERED = { transform: 'scale(.95)', opacity: UNDER_OPACITY }
const round = (n: number) => +n.toFixed(4)
/** "Invisible" that the phone still paints: at opacity 0 Chrome skips painting a layer, so all its tiles got painted
 * in the zoom's first frames (M13 trace, docs/perf/m13.md). At this opacity nothing shows, but the tiles are ready. */
export const NEAR0 = 0.004

function reducedMotion(): boolean {
  return typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches
}

/** Element.animate, or nothing where there is none (jsdom, very old WebViews): the change then just happens. */
function run(el: Element, keyframes: Keyframe[], options: KeyframeAnimationOptions): Animation[] {
  return typeof el.animate === 'function' ? [el.animate(keyframes, options)] : []
}

function viewOf(layer: HTMLElement): HTMLElement {
  return layer.querySelector<HTMLElement>(':scope > .view') ?? layer
}

/** The transform that puts a full-layer box over `r` (transform-origin 0 0). */
function boxAt(r: DOMRect, layer: HTMLElement): string {
  const l = layer.getBoundingClientRect()
  const sx = l.width ? r.width / l.width : 1
  const sy = l.height ? r.height / l.height : 1
  return `translate(${r.left - l.left}px, ${r.top - l.top}px) scale(${sx}, ${sy})`
}

/** Opens a layer out of the card at `from`: the page itself grows out of the card, at the card's width, and fades in.
 * v0.8 calm zoom (docs/perf/smooth-options.md option B): no bloom and no full-screen ghost. On the M13 those two
 * doubled the lost frame time; the page is already a layer, so growing it costs no painting. */
export function zoomIn(from: DOMRect, layer: HTMLElement, under: HTMLElement): Animation[] {
  const view = viewOf(layer)
  if (reducedMotion()) return run(view, [{ opacity: 0 }, { opacity: 1 }], { duration: FADE_MS, easing: 'linear' })
  const l = layer.getBoundingClientRect()
  const k = l.width ? round(from.width / l.width) : 1
  view.style.transformOrigin = '0px 0px'
  return [
    ...run(
      view,
      [
        { opacity: NEAR0, transform: `translate(${round(from.left - l.left)}px, ${round(from.top - l.top)}px) scale(${k})` },
        { opacity: 1, offset: 0.45 },
        { opacity: 1, transform: 'none' },
      ],
      { duration: PUSH_MS, easing: EASE },
    ),
    ...run(under, [{ transform: 'scale(1)', opacity: 1 }, UNDER_COVERED], { duration: PUSH_MS, easing: EASE, fill: 'forwards' }),
  ]
}

/** The layer underneath during a live pinch: q = 0 is fully covered, q = 1 is back to normal. Inline styles, so
 * the forwards-filling cover animation is cancelled first. zoomOut() picks these values up and clears them. */
export function underAt(under: HTMLElement, q: number): void {
  under.getAnimations?.().forEach((a) => a.cancel())
  under.style.transform = `scale(${round(UNDER_SCALE + (1 - UNDER_SCALE) * q)})`
  under.style.opacity = String(round(UNDER_OPACITY + (1 - UNDER_OPACITY) * q))
}

/** The page's current transform as one with origin 0 0: a live pinch leaves scale(s) about the card's centre. */
function startOf(view: HTMLElement): string {
  const s = /^scale\(([\d.]+)\)$/.exec(view.style.transform)?.[1]
  const o = /^([-\d.]+)px ([-\d.]+)px$/.exec(view.style.transformOrigin)
  if (!s) return view.style.transform || 'none'
  const k = Number(s)
  const [x, y] = o ? [Number(o[1]), Number(o[2])] : [0, 0]
  return `translate(${round(x * (1 - k))}px, ${round(y * (1 - k))}px) scale(${k})`
}

/** The reverse, back into `card`, starting from where a live pinch left the page and the layer underneath. The card
 * is measured only after the layer underneath is let go of its cover scale, so the page lands on the card's real,
 * unscaled box; the under keyframes below start in the same frame, so nothing flickers. */
export function zoomOut(card: Element, layer: HTMLElement, under: HTMLElement): Animation[] {
  const view = viewOf(layer)
  const live = under.style.transform ? { transform: under.style.transform, opacity: Number(under.style.opacity || 1) } : null
  under.getAnimations?.().forEach((a) => a.cancel())
  under.style.transform = ''
  under.style.opacity = ''
  const from = startOf(view)
  view.style.transformOrigin = '0px 0px'
  const target = card.getBoundingClientRect()
  if (reducedMotion()) return run(view, [{ opacity: 1 }, { opacity: 0 }], { duration: FADE_MS, easing: 'linear', fill: 'forwards' })
  const to = boxAt(target, layer)
  return [
    ...run(view, [{ transform: from, opacity: 1 }, { opacity: 0, offset: 0.55 }, { transform: to, opacity: 0 }], {
      duration: POP_MS,
      easing: EASE,
      fill: 'forwards',
    }),
    ...run(under, [live ?? UNDER_COVERED, { transform: 'scale(1)', opacity: 1 }], { duration: POP_MS, easing: EASE }),
  ]
}

/** The small bounce the card gets when the page has gone back into it. */
export function bounce(card: Element): Animation[] {
  if (reducedMotion()) return []
  return run(card, [{ transform: 'scale(.96)' }, { transform: 'scale(1.015)' }, { transform: 'none' }], {
    duration: BOUNCE_MS,
    easing: EASE,
  })
}

/** Resolves when every animation has finished or been cancelled. */
export async function settled(anims: Animation[]): Promise<void> {
  await Promise.all(anims.map((a) => a.finished.catch(() => undefined)))
}
