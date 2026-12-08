// Bakes Home's soft light into images (docs/perf/m13.md): on the Galaxy M13's GPU, painting these gradients and
// blurred shadows live cost 200-400 ms stalls on every zoom; a ready image is cheap to draw. Run after changing a
// card's colours or the look:  node scripts/bake-glow.mjs   (writes public/glow/*.png; sizes measured on the M13)
import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'

const OUT = 'public/glow'
const DPR = 2.8125 // the M13's devicePixelRatio
const W = 360 // card width on a 384 px wide phone; wider or narrower phones stretch it a little
const CARDS = [
  ['overview', '#CBD5E1', '#8B9CFF', 128],
  ['identity', '#7C5CFF', '#E05CFF', 184],
  ['todo', '#3B82F6', '#22D3EE', 176],
  ['streaks', '#F59E0B', '#F43F5E', 176],
  ['playbook', '#14B8A6', '#84CC16', 150],
]

// Copied from PageCard.css (.pgc.glow and .cw::before) and base.css (.home); keep in step when the look changes.
const FACE = `border:1px solid transparent;border-radius:30px;background:
 radial-gradient(90% 55% at 50% 105%,color-mix(in srgb,var(--a) 26%,transparent),transparent 75%) padding-box,
 linear-gradient(180deg,color-mix(in srgb,var(--a) 7%,#111116),#0e0e13) padding-box,
 linear-gradient(0deg,var(--a),color-mix(in srgb,var(--b) 45%,transparent) 30%,#ffffff12 62%,#ffffff1c) border-box`
const POOL = `opacity:.55;background:radial-gradient(36% 46% at 33% 52%,var(--a),color-mix(in srgb,var(--a) 40%,transparent) 45%,transparent),
 radial-gradient(36% 46% at 67% 52%,var(--b),color-mix(in srgb,var(--b) 40%,transparent) 45%,transparent)`
const SHADOW = 'box-shadow:0 16px 44px -26px var(--a)'
const GROUND = `background:radial-gradient(100% 26% at 50% 0%,#7C5CFF1f,transparent 72%),radial-gradient(80% 22% at 15% 45%,#3B82F60f,transparent 70%),radial-gradient(80% 22% at 85% 70%,#F59E0B0b,transparent 70%),radial-gradient(100% 26% at 50% 100%,#14B8A614,transparent 72%),#060608`

mkdirSync(OUT, { recursive: true })
const browser = await chromium.launch()

async function shot(html, w, h, dpr, path) {
  const page = await browser.newPage({ viewport: { width: Math.ceil(w), height: Math.ceil(h) }, deviceScaleFactor: dpr })
  await page.setContent(`<style>html,body{margin:0;background:transparent}*{box-sizing:border-box}</style>${html}`)
  await page.locator('#s').screenshot({ path, omitBackground: true })
  await page.close()
}

for (const [name, a, b, h] of CARDS) {
  const vars = `--a:${a};--b:${b}`
  await shot(`<div id="s" style="${vars};width:${W}px;height:${h}px;${FACE}"></div>`, W, h, DPR, `${OUT}/${name}-face.png`)
  // The pool box (.cw::before: left/right -8%, bottom -62px, height 62% + 64px) with the card's shadow drawn into it.
  const pw = W * 1.16
  const ph = h * 0.62 + 64
  const cardTop = -(h * 0.38 - 2)
  await shot(
    `<div id="s" style="${vars};position:relative;overflow:hidden;width:${pw}px;height:${ph}px">
       <div style="position:absolute;inset:0;${POOL}"></div>
       <div style="position:absolute;left:${W * 0.08}px;top:${cardTop}px;width:${W}px;height:${h}px;border-radius:30px;${SHADOW}"></div>
     </div>`,
    pw, ph, DPR / 2, `${OUT}/${name}-pool.png`,
  )
}
// Home's ground: very soft, so a third of the phone's resolution is plenty.
await shot(`<div id="s" style="width:384px;height:1119px;${GROUND}"></div>`, 384, 1119, 1, `${OUT}/ground.png`)
await browser.close()
console.log('baked', CARDS.length * 2 + 1, 'images into', OUT)
