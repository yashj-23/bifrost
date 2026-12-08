// Frame budget for the zoom (plan 01, Task 18): 4× CPU throttle, one warm-up push and pop, then the frame
// deltas over a push and a pop of To-do. Run with `npm run test:perf`; never part of CI.
import { expect, test, type Page } from '@playwright/test'

const BUDGET = { median: 16.7, worst: 33, longTasks: 0 }

const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0)
const todoCard = (page: Page) => page.getByRole('button', { name: 'To-do', exact: true })

async function pushAndPop(page: Page) {
  await todoCard(page).click()
  await expect(page.getByRole('heading', { name: 'To-do', exact: true })).toBeVisible()
  await settled(page)
  await page.getByRole('button', { name: 'Back' }).click()
  await expect(todoCard(page)).toBeVisible()
  await settled(page)
}

const median = (xs: number[]) => {
  const s = [...xs].sort((a, b) => a - b)
  const m = s.length >> 1
  return s.length % 2 ? s[m]! : (s[m - 1]! + s[m]!) / 2
}

/** Frame deltas and long tasks while `act` runs. */
async function record(page: Page, act: () => Promise<void>) {
  await page.evaluate(() => {
    const w = window as unknown as { __perf: { frames: number[]; longTasks: number[]; run: boolean } }
    const rec = (w.__perf = { frames: [], longTasks: [], run: true })
    new PerformanceObserver((list) => {
      if (rec.run) for (const e of list.getEntries()) rec.longTasks.push(e.duration)
    }).observe({ type: 'longtask' })
    const tick = (t: number) => {
      if (!rec.run) return
      rec.frames.push(t)
      requestAnimationFrame(tick)
    }
    requestAnimationFrame(tick)
  })
  await act()
  const { frames, longTasks } = await page.evaluate(() => {
    const w = window as unknown as { __perf: { frames: number[]; longTasks: number[]; run: boolean } }
    w.__perf.run = false
    return w.__perf
  })
  const deltas = frames.slice(1).map((t, i) => t - frames[i]!)
  return {
    frames: deltas.length,
    medianMs: Number(median(deltas).toFixed(2)),
    worstMs: Number(Math.max(...deltas).toFixed(2)),
    over33: deltas.filter((d) => d > 33).length,
    longTasks: longTasks.length,
    longTaskMs: longTasks.map((d) => Math.round(d)),
  }
}

test('zoom frame budget @perf', async ({ page }, info) => {
  const weak = info.project.name === 'perf-weak'
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible()
  // Let the app-open intro (about 2.2 s) finish before throttling.
  await page.waitForTimeout(2600)

  const cdp = await page.context().newCDPSession(page)
  const rate = weak ? 6 : 4
  await cdp.send('Emulation.setCPUThrottlingRate', { rate })

  // The very first open after launch (no warm-up): what Yash feels as "it hangs, then the page appears".
  const first = await record(page, () => pushAndPop(page))
  console.log(`[perf] ${info.project.name} FIRST push+pop at ${rate}x CPU: ${JSON.stringify(first)}`)
  // Scrolling Home over the cards' light pools.
  const scroll = await record(page, async () => {
    for (let i = 0; i < 14; i++) {
      await page.mouse.wheel(0, 70)
      await page.waitForTimeout(30)
    }
    await page.waitForTimeout(400)
    await page.evaluate(() => document.querySelector('.view')?.scrollTo(0, 0))
    await page.waitForTimeout(300)
  })
  console.log(`[perf] ${info.project.name} scroll at ${rate}x CPU: ${JSON.stringify(scroll)}`)

  await page.evaluate(() => {
    const w = window as unknown as { __perf: { frames: number[]; longTasks: number[]; run: boolean } }
    const rec = (w.__perf = { frames: [], longTasks: [], run: true })
    new PerformanceObserver((list) => {
      if (rec.run) for (const e of list.getEntries()) rec.longTasks.push(e.duration)
    }).observe({ type: 'longtask' })
    const tick = (t: number) => {
      if (!rec.run) return
      rec.frames.push(t)
      requestAnimationFrame(tick)
    }
    requestAnimationFrame(tick)
  })

  await pushAndPop(page)

  const { frames, longTasks } = await page.evaluate(() => {
    const w = window as unknown as { __perf: { frames: number[]; longTasks: number[]; run: boolean } }
    w.__perf.run = false
    return w.__perf
  })
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 1 })

  const deltas = frames.slice(1).map((t, i) => t - frames[i]!)
  const result = {
    frames: deltas.length,
    medianMs: Number(median(deltas).toFixed(2)),
    worstMs: Number(Math.max(...deltas).toFixed(2)),
    longTasks: longTasks.length,
    longTaskMs: longTasks.map((d) => Math.round(d)),
  }
  console.log(`[perf] ${info.project.name} zoom push+pop at ${rate}x CPU: ${JSON.stringify(result)}`)
  // One level deeper: To-do → the Study area page and back (slice B).
  await cdp.send('Emulation.setCPUThrottlingRate', { rate })
  await todoCard(page).click()
  await settled(page)
  const area = await record(page, async () => {
    await page.locator('.layer').last().locator('.fd').first().click()
    await expect(page.locator('.layer .next')).toBeVisible()
    await settled(page)
    await page.locator('.layer').last().getByRole('button', { name: 'Back' }).click()
    await settled(page)
  })
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 1 })
  console.log(`[perf] ${info.project.name} area page push+pop at ${rate}x CPU: ${JSON.stringify(area)}`)
  if (weak) return // the weak run reports; the fast run holds the budget
  expect(area.worstMs).toBeLessThanOrEqual(50)

  expect(deltas.length).toBeGreaterThan(30)
  expect(result.medianMs).toBeLessThanOrEqual(BUDGET.median)
  expect(result.worstMs).toBeLessThanOrEqual(BUDGET.worst)
  expect(result.longTasks).toBe(BUDGET.longTasks)
})

test('app-open intro frames @perf', async ({ page }, info) => {
  const rate = info.project.name === 'perf-weak' ? 6 : 4
  // Frames are counted only while the intro's veil is on screen, so start-up parsing is left out.
  await page.addInitScript(() => {
    const w = window as unknown as { __intro: number[] }
    w.__intro = []
    const tick = (t: number) => {
      if (document.querySelector('.home>.intro')) w.__intro.push(t)
      requestAnimationFrame(tick)
    }
    requestAnimationFrame(tick)
  })
  const cdp = await page.context().newCDPSession(page)
  await cdp.send('Emulation.setCPUThrottlingRate', { rate })
  await page.goto('/')
  await page.locator('.home>.intro').waitFor({ state: 'attached', timeout: 15000 })
  await expect(page.locator('.home>.intro')).toHaveCount(0, { timeout: 15000 })
  const frames = await page.evaluate(() => (window as unknown as { __intro: number[] }).__intro)
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 1 })
  const deltas = frames.slice(1).map((t, i) => t - frames[i]!)
  const result = { frames: deltas.length, medianMs: Number(median(deltas).toFixed(2)), worstMs: Number(Math.max(...deltas).toFixed(2)), over33: deltas.filter((d) => d > 33).length, at: deltas.map((d, i) => [i, Math.round(d)]).filter(([, d]) => d! > 33) }
  console.log(`[perf] ${info.project.name} intro at ${rate}x CPU: ${JSON.stringify(result)}`)
  expect(deltas.length).toBeGreaterThan(20)
})

// Slice C: Identity → the Coding identity page (ring draw-in), hold a tile (arc, spin, burst), back.
test('identity page open and tick @perf', async ({ page }, info) => {
  const rate = info.project.name === 'perf-weak' ? 6 : 4
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible()
  await page.waitForTimeout(2600)
  await page.getByRole('button', { name: 'Identity', exact: true }).click()
  await settled(page)
  const cdp = await page.context().newCDPSession(page)
  await cdp.send('Emulation.setCPUThrottlingRate', { rate })
  const open = await record(page, async () => {
    await page.locator('.layer').last().locator('.fd', { has: page.locator('b', { hasText: /^Coding$/ }) }).click()
    await settled(page)
    await page.waitForTimeout(700) // the arcs draw in
  })
  const tile = page.locator('.layer').last().getByRole('button', { name: /^Thought:/ })
  await tile.scrollIntoViewIfNeeded()
  const tick = await record(page, async () => {
    await tile.focus()
    await page.keyboard.down(' ')
    await expect(tile).toHaveAttribute('aria-pressed', 'true', { timeout: 3000 })
    await page.keyboard.up(' ')
    await page.waitForTimeout(900) // spin + burst
  })
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 1 })
  console.log(`[perf] ${info.project.name} identity page open at ${rate}x CPU: ${JSON.stringify(open)}`)
  console.log(`[perf] ${info.project.name} identity tick at ${rate}x CPU: ${JSON.stringify(tick)}`)
  if (info.project.name === 'perf-weak') return
  expect(open.worstMs).toBeLessThanOrEqual(50)
  expect(tick.worstMs).toBeLessThanOrEqual(50)
})

// v0.5.2 (Yash: opening a section lags; the folders show black, then the blur ~1 s later): Home → Identity section,
// including 600 ms after the zoom settles, when the folder glass turns its blur on.
test('identity section open @perf', async ({ page }, info) => {
  const rate = info.project.name === 'perf-weak' ? 6 : 4
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible()
  await page.waitForTimeout(2600)
  const card = page.getByRole('button', { name: 'Identity', exact: true })
  await card.click() // warm-up
  await settled(page)
  await page.getByRole('button', { name: 'Back' }).click()
  await settled(page)
  const cdp = await page.context().newCDPSession(page)
  await cdp.send('Emulation.setCPUThrottlingRate', { rate })
  const open = await record(page, async () => {
    await card.click()
    await settled(page)
    await page.waitForTimeout(600)
  })
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 1 })
  console.log(`[perf] ${info.project.name} identity section open at ${rate}x CPU: ${JSON.stringify(open)}`)
})

for (const name of ['Overview', 'Playbook']) {
  test(`${name} section open and close @perf`, async ({ page }, info) => {
    const rate = info.project.name === 'perf-weak' ? 6 : 4
    await page.goto('/')
    await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible()
    await page.waitForTimeout(2600)
    const card = page.getByRole('button', { name, exact: true })
    await card.click() // warm-up
    await settled(page)
    await page.getByRole('button', { name: 'Back' }).click()
    await settled(page)
    const cdp = await page.context().newCDPSession(page)
    await cdp.send('Emulation.setCPUThrottlingRate', { rate })
    const open = await record(page, async () => {
      await card.click()
      await settled(page)
      await page.waitForTimeout(400)
    })
    const close = await record(page, async () => {
      await page.getByRole('button', { name: 'Back' }).click()
      await settled(page)
      await page.waitForTimeout(400)
    })
    await cdp.send('Emulation.setCPUThrottlingRate', { rate: 1 })
    console.log(`[perf] ${info.project.name} ${name} open at ${rate}x CPU: ${JSON.stringify(open)}`)
    console.log(`[perf] ${info.project.name} ${name} close at ${rate}x CPU: ${JSON.stringify(close)}`)
  })
}
