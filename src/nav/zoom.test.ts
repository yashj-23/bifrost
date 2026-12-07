// The v0.2.1 zoom (Yash's pick M2 "light bloom"): see zoom.ts.
import { underAt, zoomIn, zoomOut } from './zoom'

let calls: { el: Element; kf: Keyframe[]; opts?: KeyframeAnimationOptions }[]
let finish: (() => void)[]

beforeEach(() => {
  calls = []
  finish = []
  Element.prototype.animate = function (this: Element, kf: Keyframe[], opts?: KeyframeAnimationOptions) {
    calls.push({ el: this, kf, opts })
    let done!: () => void
    const finished = new Promise<void>((r) => (done = r))
    finish.push(done)
    return { finished, cancel() {} } as unknown as Animation
  } as Element['animate']
  Element.prototype.getAnimations = () => []
})

afterEach(() => {
  delete (Element.prototype as Partial<Element>).animate
  delete (Element.prototype as Partial<Element>).getAnimations
})

function setup() {
  document.body.innerHTML = '<div id="under"></div><div class="layer" id="layer"><div class="view"><div><p>a</p><p>b</p></div></div></div>'
  const layer = document.getElementById('layer')!
  const under = document.getElementById('under')!
  const view = layer.querySelector<HTMLElement>('.view')!
  return { layer, under, view }
}

const rect = (x: number, y: number, w: number, h: number) => ({ left: x, top: y, width: w, height: h, right: x + w, bottom: y + h, x, y, toJSON() {} }) as DOMRect

test('zoomIn: a light bloom and the ghost grow out of the card, both removed when they land', async () => {
  const { layer, under } = setup()
  zoomIn(rect(12, 300, 366, 200), layer, under)
  const bloom = layer.querySelector<HTMLElement>('.bloom')!
  expect(bloom).not.toBeNull()
  expect(bloom.style.left).toBe(`${12 + 183 - 70}px`)
  expect(layer.querySelector('.ghost')).not.toBeNull()
  expect(calls.find((c) => c.el === under)?.kf.at(-1)).toEqual({ transform: 'scale(.95)', opacity: 0.25 })
  for (const c of calls) for (const k of c.kf) for (const p of Object.keys(k)) expect(['transform', 'opacity', 'offset']).toContain(p)
  finish.forEach((f) => f())
  await new Promise((r) => setTimeout(r))
  expect(layer.querySelector('.bloom')).toBeNull()
  expect(layer.querySelector('.ghost')).toBeNull()
})

test('zoomOut starts from where the pinch left the page, as a 0 0-origin transform', () => {
  const { layer, under, view } = setup()
  view.style.transform = 'scale(0.8)'
  view.style.transformOrigin = '100px 200px'
  const card = document.createElement('button')
  document.body.append(card)
  zoomOut(card, layer, under)
  const first = calls.find((c) => c.el === view)!.kf[0]
  expect(first).toMatchObject({ transform: 'translate(20px, 40px) scale(0.8)', opacity: 1 })
  expect(view.style.transformOrigin).toBe('0px 0px')
  expect(calls.find((c) => c.el.classList.contains('ghost'))!.kf[0]).toEqual({ transform: 'translate(20px, 40px) scale(0.8)' })
})

test('zoomOut takes the layer underneath from its live pinch state and lets go of the inline style', () => {
  const { layer, under } = setup()
  underAt(under, 0.5)
  zoomOut(document.body, layer, under)
  expect(calls.find((c) => c.el === under)!.kf).toEqual([
    { transform: 'scale(0.975)', opacity: 0.625 },
    { transform: 'scale(1)', opacity: 1 },
  ])
  expect(under.style.transform).toBe('')
  expect(under.style.opacity).toBe('')
})

test('underAt maps pinch progress 0..1 to the covered and the uncovered state', () => {
  const { under } = setup()
  underAt(under, 0)
  expect(under.style.transform).toBe('scale(0.95)')
  expect(under.style.opacity).toBe('0.25')
  underAt(under, 1)
  expect(under.style.transform).toBe('scale(1)')
  expect(under.style.opacity).toBe('1')
})

test('v0.2.2: the zoom is slower and calmer (Yash: "a bit too fast"), open ~0.8 s and close ~0.7 s', () => {
  const { layer, under, view } = setup()
  zoomIn(rect(12, 300, 366, 200), layer, under)
  const ms = (el: Element) => Number(calls.find((c) => c.el === el)!.opts!.duration)
  expect(ms(view)).toBeGreaterThanOrEqual(760)
  expect(ms(under)).toBe(ms(view))
  calls = []
  zoomOut(document.createElement('div'), layer, under)
  expect(ms(view)).toBeGreaterThanOrEqual(640)
  expect(ms(view)).toBeLessThan(ms(under) + 1)
})
