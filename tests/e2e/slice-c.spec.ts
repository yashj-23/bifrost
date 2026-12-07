// Slice C end to end (plan 03, Task 9): 4 ticks grow a streak, an edited identity survives a reload, and photos.
import { expect, test, type Page } from '@playwright/test'

const NOW = new Date(2026, 11, 8, 10, 0)
const fixture = (name: string) => `tests/fixtures/${name}`

const home = (page: Page) => page.getByRole('heading', { name: 'Bifrost', exact: true })
const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0)
const top = (page: Page) => page.locator('.layer').last()
const back = async (page: Page) => {
  await top(page).getByRole('button', { name: 'Back' }).click()
  await settled(page)
}

async function start(page: Page) {
  await page.clock.install({ time: NOW })
  await page.goto('/')
  await expect(home(page)).toBeVisible()
  await expect(page.locator('.home > .intro')).toHaveCount(0)
}

async function openIdentity(page: Page, folder: string) {
  await page.getByRole('button', { name: 'Identity', exact: true }).click()
  await settled(page)
  await top(page).locator('.fd', { has: page.locator('b', { hasText: new RegExp(`^${folder}$`) }) }).click()
  await settled(page)
}

async function hold(page: Page, name: string) {
  const tile = top(page).getByRole('button', { name: new RegExp(`^${name}:`) })
  await tile.scrollIntoViewIfNeeded()
  const box = (await tile.boundingBox())!
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2)
  await page.mouse.down()
  await page.waitForTimeout(800)
  await page.mouse.up()
  await expect(tile).toHaveAttribute('aria-pressed', 'true')
}

test('4 ticks update streak', async ({ page }) => {
  await start(page)
  await openIdentity(page, 'Coding')
  for (const n of ['Thought', 'Choice', 'Behavior', 'Feeling']) await hold(page, n)
  await expect(page.getByText('All 4 ticks. Today is a full flower.')).toBeVisible()
  await back(page)
  await back(page)
  const idCard = page.getByRole('button', { name: 'Identity', exact: true })
  const ring = idCard.locator('.mini-ring').first()
  await expect(ring.locator('.arc path[stroke="#ffffff1f"]')).toHaveCount(0)
  await expect(idCard.locator('.dayb')).toHaveText(/Day\s*1/)
  await page.getByRole('button', { name: 'Streaks', exact: true }).click()
  await settled(page)
  const card = top(page).locator('.hab', { has: page.locator('.hn', { hasText: 'Independent Engineer' }) })
  await expect(card.locator('.hcal i.t use')).toHaveAttribute('href', '#g4')
})

test('edit identity', async ({ page }) => {
  await start(page)
  await openIdentity(page, 'Coding')
  await top(page).getByRole('button', { name: /Thoughts, choices, behaviors/ }).click()
  const sheet = page.getByRole('dialog', { name: 'Edit identity' })
  await sheet.getByLabel('Behaviors 1', { exact: true }).fill('Ship one small thing')
  await sheet.getByRole('button', { name: 'Save' }).click()
  await expect(top(page).getByRole('button', { name: /^Behavior:/ })).toContainText('Ship one small thing')
  // Let the debounced save land before the reload.
  await page.waitForTimeout(1500)
  await page.reload()
  await expect(page.locator('.home > .intro')).toHaveCount(0)
  await openIdentity(page, 'Coding')
  await expect(top(page).getByRole('button', { name: /^Behavior:/ })).toContainText('Ship one small thing')
})

test('photo', async ({ page }) => {
  await start(page)
  await openIdentity(page, 'Coding')
  const input = top(page).locator('.pr input[type=file]')
  await input.setInputFiles(fixture('face.jpg'))
  await expect(top(page).locator('.pr .ph')).toHaveAttribute('style', /blob:/)
  await input.setInputFiles(fixture('broken.heic'))
  await expect(page.getByText("Couldn't read that photo. Try another one.")).toBeVisible()
  await expect(top(page).locator('.pr .ph')).toHaveAttribute('style', /blob:/)
})
