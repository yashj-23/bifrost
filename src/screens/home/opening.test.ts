// The app-open intro (v0.2.2, Yash: "add an animation before showing all the 5 panels"): see opening.ts.
import { entrance, intro } from './opening'

let calls: { el: Element; kf: Keyframe[]; opts: KeyframeAnimationOptions; anim: { finish: () => void; cancel: () => void } }[]
let finishers: (() => void)[]

beforeEach(() => {
  calls = []
  finishers = []
  Element.prototype.animate = function (this: Element, kf: Keyframe[], opts?: KeyframeAnimationOptions) {
    let done!: () => void
    const finished = new Promise<void>((r) => (done = r))
    const anim = { finished, finish: vi.fn(() => done()), cancel: vi.fn() }
    finishers.push(done)
    calls.push({ el: this, kf, opts: opts ?? {}, anim })
    return anim as unknown as Animation
  } as Element['animate']
})

afterEach(() => {
  delete (Element.prototype as Partial<Element>).animate
})

function setup() {
  document.body.innerHTML = `<div class="home"><div class="top"><small>date</small><h2 class="brand"><span>Bifrost</span></h2></div>
    <div class="stack"><div class="cw"><button class="pgc">a</button></div><div class="cw"><button class="pgc">b</button></div></div></div>`
  const home = document.querySelector<HTMLElement>('.home')!
  return { home, brand: home.querySelector('.brand')!, cards: [...home.querySelectorAll('.cw')], date: home.querySelector('small')! }
}

const of = (el: Element) => calls.find((c) => c.el === el)!

test('intro: the title starts big in the middle of the screen under a rainbow arc, then flies to its place', () => {
  const { home, brand } = setup()
  intro(home)
  const veil = home.querySelector('.intro')!
  expect(veil.getAttribute('aria-hidden')).toBe('true')
  expect(veil.querySelector('svg.arc')).not.toBeNull()
  const kf = of(brand).kf
  expect(kf[0]!.transform).toMatch(/^translate\(.+\) scale\(1\.\d+\)$/)
  expect(kf[0]!.opacity).toBe(0)
  expect(kf.at(-1)!.transform).toBe('none')
})

test('intro: the date and the cards wait for the title, then rise one after another, each with its light pool', () => {
  const { home, cards, date } = setup()
  intro(home)
  const total = Number(of(home.querySelector('.brand')!).opts.duration)
  const d = cards.map((c) => Number(of(c).opts.delay))
  expect(d[0]).toBeGreaterThanOrEqual(total * 0.5)
  expect(d[1]).toBeGreaterThan(d[0]!)
  expect(of(cards[0]!).opts.fill).toBe('backwards')
  expect(Number(of(date).opts.delay)).toBeGreaterThanOrEqual(total * 0.5)
})

test('intro: only transform and opacity animate', () => {
  const { home } = setup()
  intro(home)
  for (const c of calls) for (const k of c.kf) for (const p of Object.keys(k)) expect(['transform', 'opacity', 'offset', 'easing']).toContain(p)
})

test('intro: a tap skips it, and the veil goes when the title lands', async () => {
  const { home } = setup()
  const anims = intro(home)
  const veil = home.querySelector<HTMLElement>('.intro')!
  veil.click()
  for (const c of calls) expect(c.anim.finish).toHaveBeenCalled()
  await Promise.all(anims.map((a) => a.finished))
  await Promise.resolve()
  expect(home.querySelector('.intro')).toBeNull()
})

test('entrance (later visits): no veil, the screen settles and the cards rise', () => {
  const { home, cards } = setup()
  entrance(home)
  expect(home.querySelector('.intro')).toBeNull()
  expect(of(cards[1]!).opts.fill).toBe('backwards')
})
