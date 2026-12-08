// Slice D end to end (plan 04, with the 2026-12-08 cuts): a Playbook card and an Overview folder survive a reload,
// priorities reorder To-do.
import { expect, test, type Page } from '@playwright/test'

const NOW = new Date(2026, 11, 8, 8, 0)

const home = (page: Page) => page.getByRole('heading', { name: 'Bifrost', exact: true })
const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0)
const top = (page: Page) => page.locator('.layer:not(.prep)').last()
const folder = (page: Page, name: string) => top(page).locator('.fd', { has: page.locator('b', { hasText: new RegExp(`^${name}$`) }) })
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

async function section(page: Page, name: string) {
  await page.getByRole('button', { name, exact: true }).click()
  await settled(page)
}

test('a new Playbook card and an Overview folder survive a reload', async ({ page }) => {
  await start(page)
  await section(page, 'Playbook')
  await folder(page, 'Rules').click()
  await settled(page)
  await top(page).getByRole('textbox', { name: 'New card' }).fill('Start before you feel ready.')
  await top(page).getByRole('textbox', { name: 'New card' }).press('Enter')
  await expect(top(page).locator('.rule').first()).toHaveText('Start before you feel ready.')
  await back(page)
  await back(page)

  await section(page, 'Overview')
  await top(page).getByRole('button', { name: /Add/ }).click()
  await page.getByRole('button', { name: /New folder/ }).click()
  await page.getByRole('textbox', { name: 'Folder name' }).fill('Goals')
  await page.getByRole('button', { name: 'Create' }).click()
  await expect(folder(page, 'Goals')).toBeVisible()

  await page.waitForTimeout(800) // the saver's debounce
  await page.reload()
  await expect(home(page)).toBeVisible()
  await section(page, 'Overview')
  await expect(folder(page, 'Goals')).toBeVisible()
  await back(page)
  await section(page, 'Playbook')
  await folder(page, 'Rules').click()
  await settled(page)
  await expect(top(page).locator('.rule').first()).toHaveText('Start before you feel ready.')
})

test('moving Gym up in Priorities moves it up in To-do', async ({ page }) => {
  await start(page)
  await section(page, 'Overview')
  await folder(page, 'Priorities').click()
  await settled(page)
  await top(page).getByRole('button', { name: 'Move Gym up' }).click()
  await top(page).getByRole('button', { name: 'Move Gym up' }).click()
  await expect(top(page).locator('.prow').first()).toContainText('Gym')
  await back(page)
  await back(page)
  await section(page, 'To-do')
  await expect(top(page).locator('.fd').first()).toContainText('Gym')
})

test('a folder inside a folder, with a card, survives a reload; Play shows it', async ({ page }) => {
  await start(page)
  await section(page, 'Playbook')
  await folder(page, 'Knowledge').click({ button: 'right' })
  await page.getByRole('button', { name: 'New folder inside' }).click()
  await page.getByRole('textbox', { name: 'Folder name' }).fill('Physics')
  await page.getByRole('button', { name: 'Create' }).click()
  await folder(page, 'Knowledge').click()
  await settled(page)
  await folder(page, 'Physics').click()
  await settled(page)
  await top(page).getByRole('textbox', { name: 'New card' }).fill('F = m a')
  await top(page).getByRole('textbox', { name: 'New card' }).press('Enter')
  await page.waitForTimeout(800)
  await page.reload()
  await expect(home(page)).toBeVisible()
  await section(page, 'Playbook')
  await folder(page, 'Knowledge').click()
  await settled(page)
  await folder(page, 'Physics').click()
  await settled(page)
  await top(page).getByRole('button', { name: 'Play cards' }).click()
  await expect(page.getByRole('dialog', { name: 'Physics' })).toContainText('F = m a')
})
