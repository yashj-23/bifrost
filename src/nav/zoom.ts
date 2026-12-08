// The zoom (TECH-DESIGN §6, motion-and-sound.md rules 1 and 3), v0.2.1 = Yash's pick M2 "light bloom"
// (design/motion-lab): a flash of the card's colour blooms out of it while a ghost of the card grows to full
// screen; the page fades in and rises a little as one piece (v0.8); Home sinks to scale(.95) and
// dims. Going back, the page shrinks into its own card (from wherever a live pinch left it) and the ghost lands
// on the card. Only transform and opacity animate.
// v0.2.2 (Yash: "a bit too fast"): about 1.3x longer, and an ease that starts a little softer, so a dropped first
// frame on a slow phone does not show as a jump.
// v0.5.2 (Yash: opening still lags on the M13): the bloom stops at 5.5× (was 9×, a full-screen blend on every frame).
export const EASE = 'cubic-bezier(.3,.9,.3,1)'
export const PUSH_MS = 780
export const POP_MS = 680
const FADE_MS = 150
const BOUNCE_MS = 380
const BLOOM_MS = 980
const BLOOM_SIZE = 140
const RISE_FROM = 'translateY(18px)'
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

/** A ghost copy of the card's glow, the size of the layer, behind the page content. Removed when it lands. */
function ghost(layer: HTMLElement, keyframes: Keyframe[], duration: number): Animation[] {
  const g = document.createElement('div')
  g.className = 'ghost glow'
  g.setAttribute('aria-hidden', 'true')
  layer.prepend(g)
  const anims = run(g, keyframes, { duration, easing: EASE, fill: 'forwards' })
  const done = anims[0]?.finished
  if (done) void done.then(() => g.remove(), () => g.remove())
  else g.remove()
  return anims
}

/** A soft disc of the card's colours, centred on the card, that swells and fades. Removed when done. */
function bloom(layer: HTMLElement, r: DOMRect): Animation[] {
  const l = layer.getBoundingClientRect()
  const b = document.createElement('div')
  b.className = 'bloom'
  b.setAttribute('aria-hidden', 'true')
  b.style.left = `${r.left - l.left + r.width / 2 - BLOOM_SIZE / 2}px`
  b.style.top = `${r.top - l.top + r.height / 2 - BLOOM_SIZE / 2}px`
  layer.prepend(b)
  const anims = run(
    b,
    [
      { transform: 'scale(.4)', opacity: 0 },
      { transform: 'scale(3)', opacity: 0.95, offset: 0.35 },
      { transform: 'scale(5.5)', opacity: 0 },
    ],
    { duration: BLOOM_MS, easing: 'cubic-bezier(.2,.8,.3,1)' },
  )
  const done = anims[0]?.finished
  if (done) void done.then(() => b.remove(), () => b.remove())
  else b.remove()
  return anims
}

/** Opens a layer out of the card at `ghostFrom`. Returns the animations the stack waits for (the bloom finishes
 * on its own, so taps are not held up by decoration). */
export function zoomIn(ghostFrom: DOMRect, layer: HTMLElement, under: HTMLElement): Animation[] {
  const view = viewOf(layer)
  if (reducedMotion()) return run(view, [{ opacity: 0 }, { opacity: 1 }], { duration: FADE_MS, easing: 'linear' })
  bloom(layer, ghostFrom)
  // v0.8: the page rises in as one piece. Its first blocks used to rise one by one, each its own new layer, which
  // the M13 had to paint again mid-zoom (a 100-180 ms stall, docs/perf/m13.md); the page is already a layer.
  return [
    ...ghost(layer, [{ transform: boxAt(ghostFrom, layer) }, { transform: 'none' }], PUSH_MS),
    ...run(
      view,
      [
        { opacity: NEAR0, transform: RISE_FROM },
        { opacity: NEAR0, transform: RISE_FROM, offset: 0.35 },
        { opacity: 1, transform: 'none' },
      ],
      { duration: PUSH_MS, easing: 'ease-out' },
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
 * is measured only after the layer underneath is let go of its cover scale, so the ghost lands on the card's real,
 * unscaled box; the under keyframes below start in the same frame, so nothing flickers. */
export function zoomOut(card: Element, layer: HTMLElement, under: HTMLElement): Animation[] {
  const view = viewOf(layer)
  const live = under.style.transform ? { transform: under.style.transform, opacity: Number(under.style.opacity || 1) } : null
  under.getAnimations?.().forEach((a) => a.cancel())
  under.style.transform = ''
  under.style.opacity = ''
  const from = startOf(view)
  view.style.transformOrigin = '0px 0px'
  const ghostTo = card.getBoundingClientRect()
  if (reducedMotion()) return run(view, [{ opacity: 1 }, { opacity: 0 }], { duration: FADE_MS, easing: 'linear', fill: 'forwards' })
  const to = boxAt(ghostTo, layer)
  return [
    ...ghost(layer, [{ transform: from }, { transform: to }], POP_MS),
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
