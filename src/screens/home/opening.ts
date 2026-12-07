// How Home comes on screen (v0.2.2). The first time after the app starts: the intro. The "Bifrost" title appears
// big in the middle of the screen under a rainbow arc (the bridge the app is named after) while its colour sheen
// sweeps, then it flies up into its place and the cards rise one after another. A tap skips it. Later visits: the
// short entrance from v0.2.0. Only transform and opacity animate (motion-and-sound.md rule 1), and the intro adds
// no full-screen layer: the arc and the title are the only things moving until the cards come.

const E = 'cubic-bezier(.22,1,.36,1)'
const SOFT = 'cubic-bezier(.3,.9,.3,1)'
/** Title fades in at the centre and holds while the sheen sweeps (ms). */
const HOLD_MS = 900
/** Then flies to its place. */
const FLY_MS = 800
const TOTAL_MS = HOLD_MS + FLY_MS
const CARD_MS = 720

const ARC_W = 280
const ARC = `<svg class="arc" viewBox="0 0 280 140" width="280" height="140">
<defs><linearGradient id="bf-arc" x1="0" x2="1"><stop offset="0" stop-color="#C4B5FD"/><stop offset=".3" stop-color="#93C5FD"/>
<stop offset=".55" stop-color="#5EEAD4"/><stop offset=".8" stop-color="#FDE68A"/><stop offset="1" stop-color="#F9A8D4"/></linearGradient></defs>
<path d="M12 136 A128 128 0 0 1 268 136" stroke="url(#bf-arc)" stroke-width="3" fill="none" stroke-linecap="round"/>
<path d="M28 136 A112 112 0 0 1 252 136" stroke="url(#bf-arc)" stroke-width="2" fill="none" stroke-linecap="round" opacity=".55"/>
<path d="M44 136 A96 96 0 0 1 236 136" stroke="url(#bf-arc)" stroke-width="1.5" fill="none" stroke-linecap="round" opacity=".3"/>
</svg>`

function rise(cards: Element[], start: number, step: number, duration: number): Animation[] {
  return cards.map((c, i) =>
    c.animate([{ transform: 'translateY(40px) scale(.96)', opacity: 0 }, { transform: 'none', opacity: 1 }], {
      duration,
      delay: start + i * step,
      easing: E,
      fill: 'backwards',
    }),
  )
}

/** What rises: each card with its light pool (.cw), so the pool does not show before its card. */
const cardsOf = (home: HTMLElement) => [...home.querySelectorAll('.cw')]

/** Later visits: the screen settles from slightly too big, the cards rise one after another. */
export function entrance(home: HTMLElement): Animation[] {
  return [
    home.animate([{ transform: 'scale(1.04)', opacity: 0 }, { transform: 'none', opacity: 1 }], { duration: 700, easing: E }),
    ...rise(cardsOf(home), 80, 60, 650),
  ]
}

/** The first time after the app starts. Returns every animation; they all finish on a tap. */
export function intro(home: HTMLElement): Animation[] {
  const brand = home.querySelector('.brand')
  const date = home.querySelector('.top small')
  const cards = cardsOf(home)
  if (!brand) return entrance(home)

  const r = brand.getBoundingClientRect()
  const h = home.getBoundingClientRect()
  const cy = (window.innerHeight || 800) * 0.45
  const cx = (window.innerWidth || 390) / 2
  const dx = Math.round(cx - (r.left + r.width / 2))
  const dy = Math.round(cy - (r.top + r.height / 2))
  const centred = `translate(${dx}px, ${dy}px) scale(1.5)`
  const hold = HOLD_MS / TOTAL_MS

  const veil = document.createElement('div')
  veil.className = 'intro'
  veil.setAttribute('aria-hidden', 'true')
  veil.innerHTML = ARC
  const arc = veil.firstElementChild as SVGElement
  arc.style.left = `${cx - h.left - ARC_W / 2}px`
  arc.style.top = `${cy - h.top - 118}px`
  home.prepend(veil)

  const anims = [
    brand.animate(
      [
        { transform: `translate(${dx}px, ${dy + 14}px) scale(1.42)`, opacity: 0 },
        { transform: centred, opacity: 1, offset: hold * 0.45 },
        { transform: centred, opacity: 1, offset: hold, easing: SOFT },
        { transform: 'none', opacity: 1 },
      ],
      { duration: TOTAL_MS, easing: E },
    ),
    arc.animate(
      [
        { transform: 'translateY(18px) scale(.82)', opacity: 0 },
        { transform: 'none', opacity: 1, offset: hold * 0.6 },
        { transform: 'none', opacity: 1, offset: hold, easing: SOFT },
        { transform: 'translateY(-70px) scale(1.25)', opacity: 0 },
      ],
      { duration: TOTAL_MS, easing: E },
    ),
    ...(date ? [date.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 500, delay: TOTAL_MS - 250, easing: 'ease-out', fill: 'backwards' })] : []),
    ...rise(cards, HOLD_MS + 220, 80, CARD_MS),
  ]

  veil.addEventListener('click', () => anims.forEach((a) => a.finish()), { once: true })
  const gone = () => veil.remove()
  void anims[0]!.finished.then(gone, gone)
  return anims
}
