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

test('zoom frame budget @perf', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible()
  // Let the Home entrance (≤ 1 s) finish before throttling.
  await page.waitForTimeout(1200)

  const cdp = await page.context().newCDPSession(page)
  await cdp.send('Emulation.setCPUThrottlingRate', { rate: 4 })

  await pushAndPop(page) // warm-up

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
  console.log(`[perf] zoom push+pop at 4x CPU: ${JSON.stringify(result)}`)

  expect(deltas.length).toBeGreaterThan(30)
  expect(result.medianMs).toBeLessThanOrEqual(BUDGET.median)
  expect(result.worstMs).toBeLessThanOrEqual(BUDGET.worst)
  expect(result.longTasks).toBe(BUDGET.longTasks)
})
