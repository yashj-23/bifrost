// The zoom (TECH-DESIGN §6, motion-and-sound.md rules 1 and 3): a ghost of the card (its glow and rounded
// rectangle) grows with translate()+scale() from the card's rect to full screen, the page fades and rises in over
// the second half, the layer underneath goes to scale(.92) and opacity .3. Only transform and opacity animate.
export const EASE = 'cubic-bezier(.22,1,.36,1)'
export const PUSH_MS = 560
export const POP_MS = 460
const FADE_MS = 150
const BOUNCE_MS = 380
const UNDER_SCALE = 'scale(.92)'
const UNDER_OPACITY = 0.3
/** Where the page content starts from (and goes back to): a little lower and smaller. */
const PAGE_FROM = 'translateY(24px) scale(.96)'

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

export function zoomIn(ghostFrom: DOMRect, layer: HTMLElement, under: HTMLElement): Animation[] {
  const view = viewOf(layer)
  if (reducedMotion()) return run(view, [{ opacity: 0 }, { opacity: 1 }], { duration: FADE_MS, easing: 'linear' })
  return [
    ...ghost(layer, [{ transform: boxAt(ghostFrom, layer) }, { transform: 'none' }], PUSH_MS),
    ...run(
      view,
      [
        { transform: PAGE_FROM, opacity: 0 },
        { transform: PAGE_FROM, opacity: 0, offset: 0.5 },
        { transform: 'none', opacity: 1 },
      ],
      { duration: PUSH_MS, easing: EASE },
    ),
    ...run(under, [{ transform: 'scale(1)', opacity: 1 }, { transform: UNDER_SCALE, opacity: UNDER_OPACITY }], {
      duration: PUSH_MS,
      easing: EASE,
      fill: 'forwards',
    }),
  ]
}

/** The reverse, back into `card`. The page keeps any pinch scale it had as its start. The card is measured only
 * after the layer underneath is let go of its scale(.92), so the ghost lands on the card's real, unscaled box; the
 * .92 → 1 keyframes below start in the same frame, so nothing flickers. */
export function zoomOut(card: Element, layer: HTMLElement, under: HTMLElement): Animation[] {
  const view = viewOf(layer)
  under.getAnimations?.().forEach((a) => a.cancel())
  const ghostTo = card.getBoundingClientRect()
  if (reducedMotion()) return run(view, [{ opacity: 1 }, { opacity: 0 }], { duration: FADE_MS, easing: 'linear', fill: 'forwards' })
  return [
    ...ghost(layer, [{ transform: 'none' }, { transform: boxAt(ghostTo, layer) }], POP_MS),
    ...run(
      view,
      [
        { transform: view.style.transform || 'none', opacity: 1 },
        { opacity: 0, offset: 0.6 },
        { transform: PAGE_FROM, opacity: 0 },
      ],
      { duration: POP_MS, easing: EASE, fill: 'forwards' },
    ),
    ...run(under, [{ transform: UNDER_SCALE, opacity: UNDER_OPACITY }, { transform: 'scale(1)', opacity: 1 }], {
      duration: POP_MS,
      easing: EASE,
    }),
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
