// The frosted look of a glass folder's front (v0.8.1, Yash: "I missed the blur on the folders"). The front used to be
// a live backdrop blur of the folder's own papers; on the M13 that blur was redrawn on every zoom (docs/perf/m13.md).
// The papers never move under the front, so the same picture is painted once per colour on a small canvas, blurred,
// and stretched as the front's background: a stretched blur looks the same, and drawing a picture costs nothing.

/** The folder body the CSS draws (GlassFolder.css), at a typical two-column width. */
const W = 170
const FRONT_TOP = 48 // body 132px tall, front 84px at its bottom
const FRONT_H = 84
const PAPER_H = 92
/** Painted at half size: a blur has no detail to lose. */
const S = 0.5
const BLUR = 10 // px, as the old backdrop-filter
const GLASS_BEHIND = '#060608' // the page under the folder (--bg)

interface Paper { x: number; y: number; w: number; deg: number; fill: (a: string) => string }
// The three sheets of .fd .pp a / c / b, in paint order (the coloured one on top).
const PAPERS: Paper[] = [
  { x: 0.12 * W, y: 0, w: 0.48 * W, deg: -7, fill: () => '#ECECEF' },
  { x: 0.3 * W, y: -6, w: 0.4 * W, deg: -1, fill: (a) => mix(a, '#ffffff', 0.5) },
  { x: 0.41 * W, y: 4, w: 0.48 * W, deg: 6, fill: (a) => a },
]

/** `a` mixed with `b` by `t` of b, for #rrggbb colours (anything else is returned as it is). */
function mix(a: string, b: string, t: number): string {
  const p = (c: string) => (/^#[0-9a-f]{6}$/i.test(c) ? [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16)) : null)
  const x = p(a)
  const y = p(b)
  if (!x || !y) return a
  return `#${x.map((v, i) => Math.round(v + (y[i]! - v) * t).toString(16).padStart(2, '0')).join('')}`
}

/** Paints the front's frosted papers (or, for identity folders, the round photos by their colours). */
export function paintFrost(ctx: CanvasRenderingContext2D, color: string, pics?: readonly string[]): void {
  ctx.scale(S, S)
  ctx.filter = 'none'
  ctx.fillStyle = GLASS_BEHIND
  ctx.fillRect(0, 0, W, FRONT_H)
  // A canvas filter is in canvas pixels, not the scaled units: half size needs half the radius (v0.7.3 had it twice
  // as strong, which washed the papers into the dark glass).
  ctx.filter = `blur(${BLUR * S}px)`
  if (pics) {
    pics.forEach((c, i) => {
      ctx.fillStyle = c
      ctx.beginPath()
      ctx.arc(((16 + i * 30) / 100) * W + 31, 41 - FRONT_TOP, 31, 0, Math.PI * 2)
      ctx.fill()
    })
    return
  }
  for (const p of PAPERS) {
    ctx.save()
    ctx.translate(p.x + p.w / 2, p.y - FRONT_TOP + PAPER_H / 2)
    ctx.rotate((p.deg * Math.PI) / 180)
    ctx.fillStyle = p.fill(color)
    ctx.beginPath()
    ctx.roundRect(-p.w / 2, -PAPER_H / 2, p.w, PAPER_H, 12)
    ctx.fill()
    ctx.restore()
  }
}

const cache = new Map<string, string | null>()

/** `url(...)` of the frosted front for this colour (and photo colours), made once; null where there is no 2D canvas. */
export function frostUrl(color: string, pics?: readonly string[]): string | null {
  const key = pics ? `${color}|${pics.join(',')}` : color
  const hit = cache.get(key)
  if (hit !== undefined) return hit
  let url: string | null = null
  // jsdom has no canvas (and complains when asked): skip it there.
  const canvas = typeof CanvasRenderingContext2D === 'undefined' ? null : document.createElement('canvas')
  const ctx = canvas?.getContext?.('2d') ?? null
  if (canvas && ctx) {
    canvas.width = Math.round(W * S)
    canvas.height = Math.round(FRONT_H * S)
    paintFrost(ctx, color, pics)
    url = `url(${canvas.toDataURL('image/png')})`
  }
  cache.set(key, url)
  return url
}

/** Tests only. */
export function resetFrost(): void {
  cache.clear()
}
