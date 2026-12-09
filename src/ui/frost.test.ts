// v0.8.1 (Yash: "I missed the blur on the folders"): the folder front shows its papers frosted again, from a small
// picture painted once per colour, never a live blur (docs/perf/m13.md).
import { afterEach, expect, test, vi } from 'vitest'
import { frostUrl, paintFrost, resetFrost } from './frost'

function fakeCtx() {
  const ops: string[] = []
  const ctx = {
    filter: 'none',
    fillStyle: '',
    fillRect: () => ops.push(`rect ${ctx.fillStyle}`),
    save: () => {},
    restore: () => {},
    translate: () => {},
    rotate: () => {},
    beginPath: () => {},
    roundRect: () => ops.push(`paper ${ctx.fillStyle} ${ctx.filter}`),
    arc: () => ops.push(`dot ${ctx.fillStyle} ${ctx.filter}`),
    fill: () => {},
    scale: () => {},
  }
  return { ctx, ops }
}

afterEach(() => {
  resetFrost()
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

test('paints the dark glass, then the three papers blurred, the coloured one on top', () => {
  const { ctx, ops } = fakeCtx()
  paintFrost(ctx as unknown as CanvasRenderingContext2D, '#3B82F6')
  expect(ops[0]).toMatch(/^rect #/)
  const papers = ops.filter((o) => o.startsWith('paper'))
  expect(papers).toHaveLength(3)
  // 10px like the old backdrop blur, at the picture's half size.
  for (const p of papers) expect(p).toMatch(/blur\(5px\)$/)
  expect(papers.at(-1)).toContain('#3B82F6')
})

test('an identity folder frosts its round photos by their colours', () => {
  const { ctx, ops } = fakeCtx()
  paintFrost(ctx as unknown as CanvasRenderingContext2D, '#3B82F6', ['#22C55E', '#F43F5E'])
  expect(ops.filter((o) => o.startsWith('dot')).map((o) => o.split(' ')[1])).toEqual(['#22C55E', '#F43F5E'])
  expect(ops.some((o) => o.startsWith('paper'))).toBe(false)
})

test('one small picture per colour, made once and reused', () => {
  const { ctx } = fakeCtx()
  vi.stubGlobal('CanvasRenderingContext2D', class {})
  const toDataURL = vi.fn(() => 'data:image/png;base64,AAAA')
  const make = vi.spyOn(document, 'createElement')
  make.mockImplementation(((tag: string) =>
    tag === 'canvas' ? ({ width: 0, height: 0, getContext: () => ctx, toDataURL } as unknown as HTMLCanvasElement) : document.createElementNS('http://www.w3.org/1999/xhtml', tag)) as typeof document.createElement)
  expect(frostUrl('#3B82F6')).toBe('url(data:image/png;base64,AAAA)')
  expect(frostUrl('#3B82F6')).toBe('url(data:image/png;base64,AAAA)')
  frostUrl('#22C55E')
  expect(toDataURL).toHaveBeenCalledTimes(2)
})

test('without a 2D canvas (tests, old WebViews) there is no picture and the tint shows', () => {
  vi.stubGlobal('CanvasRenderingContext2D', class {})
  vi.spyOn(document, 'createElement').mockImplementation((() =>
    ({ getContext: () => null }) as unknown as HTMLElement) as typeof document.createElement)
  expect(frostUrl('#3B82F6')).toBeNull()
})
