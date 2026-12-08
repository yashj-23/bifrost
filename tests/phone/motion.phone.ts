// Motion on the real phone: five opens and closes, each run RUNS times, frame deltas from a requestAnimationFrame
// loop inside the phone's WebView. Prints one line per scenario (the median run) and writes
// test-results/phone/motion.json. Budget (plan 05): at most 2 frames over 25 ms, none over 50 ms.
import { _android as android, expect, test, type Page } from '@playwright/test'
import { execFileSync } from 'node:child_process'
import { mkdirSync, writeFileSync } from 'node:fs'

const PKG = 'com.yashj.bifrost.debug'
const RUNS = Number(process.env.RUNS ?? 5)

type Result = { frames: number; over25: number; over50: number; worstMs: number; medianMs: number }

const top = (page: Page) => page.locator('.layer:not(.prep)').last()
const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0, { timeout: 10_000 })

const median = (xs: number[]) => {
  const s = [...xs].sort((a, b) => a - b)
  return s[s.length >> 1]!
}

async function record(page: Page, act: () => Promise<void>): Promise<Result> {
  await page.evaluate(() => {
    const w = window as unknown as { __f: { t: number[]; run: boolean } }
    const rec = (w.__f = { t: [], run: true })
    const tick = (t: number) => {
      if (!rec.run) return
      rec.t.push(t)
      requestAnimationFrame(tick)
    }
    requestAnimationFrame(tick)
  })
  await act()
  await settled(page)
  await page.waitForTimeout(250)
  const t = await page.evaluate(() => {
    const w = window as unknown as { __f: { t: number[]; run: boolean } }
    w.__f.run = false
    return w.__f.t
  })
  const d = t.slice(1).map((x, i) => x - t[i]!)
  return {
    frames: d.length,
    over25: d.filter((x) => x > 25).length,
    over50: d.filter((x) => x > 50).length,
    worstMs: Math.round(Math.max(...d)),
    medianMs: Number(median(d).toFixed(1)),
  }
}

const home = (page: Page, name: string) => page.getByRole('button', { name, exact: true })
const back = async (page: Page) => top(page).getByRole('button', { name: 'Back' }).click()

const SCENARIOS: Record<string, { before?: (p: Page) => Promise<void>; act: (p: Page) => Promise<void>; after?: (p: Page) => Promise<void> }> = {
  'open Overview': { act: (p) => home(p, 'Overview').click(), after: back },
  'close Overview': { before: (p) => home(p, 'Overview').click(), act: back },
  'open Playbook': { act: (p) => home(p, 'Playbook').click(), after: back },
  'open a Playbook folder': {
    before: (p) => home(p, 'Playbook').click(),
    act: (p) => top(p).locator('.fd').first().click(),
    after: async (p) => {
      await back(p)
      await settled(p)
      await back(p)
    },
  },
  'close a Playbook folder': {
    before: async (p) => {
      await home(p, 'Playbook').click()
      await settled(p)
      await top(p).locator('.fd').first().click()
    },
    act: back,
    after: back,
  },
}

test('motion on the phone', async () => {
  const [device] = await android.devices()
  if (!device) throw new Error('No phone found. Plug it in, turn on USB debugging and tap Allow on the phone.')
  execFileSync('adb', ['-s', device.serial(), 'reverse', 'tcp:4173', 'tcp:4173']) // the Dev app loads from the Mac
  await device.shell(`am force-stop ${PKG}`)
  await device.shell(`monkey -p ${PKG} -c android.intent.category.LAUNCHER 1`)
  const page = await (await device.webView({ pkg: PKG })).page()
  await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible({ timeout: 30_000 })
  await page.waitForTimeout(3000) // the app-open intro

  const out: Record<string, Result & { runs: Result[] }> = {}
  for (const [name, s] of Object.entries(SCENARIOS)) {
    const runs: Result[] = []
    for (let i = 0; i < RUNS; i++) {
      if (s.before) {
        await s.before(page)
        await settled(page)
        await page.waitForTimeout(300)
      }
      runs.push(await record(page, () => s.act(page)))
      if (s.after) {
        await s.after(page)
        await settled(page)
      }
      await page.waitForTimeout(400)
    }
    const mid = [...runs].sort((a, b) => a.over25 - b.over25 || a.worstMs - b.worstMs)[runs.length >> 1]!
    const pass = mid.over25 <= 2 && mid.over50 === 0
    out[name] = { ...mid, runs }
    console.log(`${pass ? 'PASS' : 'FAIL'}  ${name.padEnd(24)} frames ${mid.frames}  >25ms ${mid.over25}  >50ms ${mid.over50}  worst ${mid.worstMs} ms  median ${mid.medianMs} ms`)
  }
  mkdirSync('test-results/phone', { recursive: true })
  writeFileSync('test-results/phone/motion.json', JSON.stringify(out, null, 2))
  await device.shell(`am force-stop ${PKG}`)
  await device.close()
})
