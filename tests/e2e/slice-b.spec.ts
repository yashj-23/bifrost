// Slice B end to end (plan 02, Task 10): finish a NEXT step, brain dump → Sort it → an area, a note left for
// tomorrow, and a ticked routine that survives a reload.
import { expect, test, type Page } from '@playwright/test'

const NOW = new Date(2026, 11, 8, 10, 0)

/** The saved document from IndexedDB (doc/state), or null before the first save. */
function storedDoc(page: Page): Promise<Record<string, unknown> | null> {
  return page.evaluate(
    () =>
      new Promise<Record<string, unknown> | null>((resolve, reject) => {
        const open = indexedDB.open('bifrost')
        open.onerror = () => reject(open.error)
        open.onsuccess = () => {
          const db = open.result
          if (!db.objectStoreNames.contains('doc')) return resolve(null)
          const get = db.transaction('doc').objectStore('doc').get('state')
          get.onerror = () => reject(get.error)
          get.onsuccess = () => {
            db.close()
            resolve((get.result as Record<string, unknown> | undefined) ?? null)
          }
        }
      }),
  )
}

const home = (page: Page) => page.getByRole('heading', { name: 'Bifrost', exact: true })
const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0)
/** The page on top of the zoom stack. */
const top = (page: Page) => page.locator('.layer').last()

async function start(page: Page) {
  await page.clock.install({ time: NOW })
  await page.goto('/')
  await expect(home(page)).toBeVisible()
  // The app-open intro covers the screen for about 2 s; a tap during it only skips it.
  await expect(page.locator('.home > .intro')).toHaveCount(0)
}

async function openArea(page: Page, name: string) {
  await page.getByRole('button', { name: 'To-do', exact: true }).click()
  await settled(page)
  await top(page).locator('.fd', { has: page.locator('b', { hasText: new RegExp(`^${name}$`) }) }).click()
  await settled(page)
}

async function holdDone(page: Page) {
  const btn = top(page).getByRole('button', { name: 'Hold to mark done' })
  const box = (await btn.boundingBox())!
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2)
  await page.mouse.down()
  await page.waitForTimeout(800)
  await page.mouse.up()
}

test('finish a NEXT step', async ({ page }) => {
  await start(page)
  const before = await page.getByRole('button', { name: 'To-do', exact: true }).locator('.nx').textContent()
  await openArea(page, 'Study')
  await expect(top(page).locator('.next b')).toHaveText(before!)
  await holdDone(page)
  await expect(page.getByText('Done. One more vote for who you are becoming.')).toBeVisible()
  await expect(top(page).locator('.next b')).not.toHaveText(before!)
  const after = await top(page).locator('.next b').textContent()
  await top(page).getByRole('button', { name: 'Back' }).click()
  await settled(page)
  await top(page).getByRole('button', { name: 'Back' }).click()
  await settled(page)
  await expect(page.getByRole('button', { name: 'To-do', exact: true }).locator('.nx')).toHaveText(after!)
})

test('brain dump to area', async ({ page }) => {
  await start(page)
  await page.getByRole('button', { name: 'Quick capture. Hold for settings' }).click()
  const dumpIt = page.getByRole('dialog', { name: 'Dump it' })
  await dumpIt.getByLabel('Brain dump').fill('solve PYQ 2023')
  await dumpIt.getByLabel('Brain dump').press('Enter')
  await expect(dumpIt).toHaveCount(0)

  await page.getByRole('button', { name: 'To-do', exact: true }).click()
  await settled(page)
  await top(page).getByRole('button', { name: /^Brain dump/ }).click()
  await top(page).getByRole('button', { name: /Sort it/ }).click()
  const sort = page.getByRole('dialog', { name: 'Sort it' })
  await expect(sort.getByText('solve PYQ 2023')).toBeVisible()
  await sort.getByRole('button', { name: 'Move to Study?' }).click()
  await page.keyboard.press('Escape')
  await expect(sort).toHaveCount(0)

  await top(page).getByRole('button', { name: 'Areas' }).click()
  await top(page).locator('.fd', { has: page.locator('b', { hasText: /^Study$/ }) }).click()
  await settled(page)
  await top(page).getByRole('button', { name: /^Later · \d+ more$/ }).click()
  await expect(top(page).getByRole('button', { name: 'solve PYQ 2023' })).toBeVisible()
})

test('leave a note shows tomorrow', async ({ page }) => {
  await start(page)
  await openArea(page, 'Study')
  const field = top(page).getByLabel('Next step for later')
  await field.fill('Redo question 4')
  await field.press('Enter')
  await expect(page.getByText('Saved for tomorrow')).toBeVisible()
  await expect
    .poll(async () => ((await storedDoc(page))?.steps as { text: string }[] | undefined)?.some((x) => x.text === 'Redo question 4'))
    .toBe(true)

  await page.clock.setSystemTime(new Date(2026, 11, 9, 10, 0))
  await page.reload()
  await expect(home(page)).toBeVisible()
  await expect(page.locator('.home > .intro')).toHaveCount(0)
  await openArea(page, 'Study')
  await expect(top(page).locator('.next b')).toHaveText('Redo question 4')
  await expect(top(page).getByRole('button', { name: /from past you\s*Redo question 4/ })).toBeVisible()
})

test('reload keeps a ticked routine', async ({ page }) => {
  await start(page)
  await page.getByRole('button', { name: 'To-do', exact: true }).click()
  await settled(page)
  await top(page).locator('[data-nav="routines"]').click()
  await settled(page)
  const water = top(page).getByRole('button', { name: 'Water 2 L' })
  await water.click()
  await expect(water).toHaveAttribute('aria-pressed', 'true')
  await expect.poll(async () => Object.values(((await storedDoc(page))?.routineLog as Record<string, string[]>) ?? {}).flat().length).toBe(1)

  await page.reload()
  await expect(page.locator('.home > .intro')).toHaveCount(0)
  await page.getByRole('button', { name: 'To-do', exact: true }).click()
  await settled(page)
  await top(page).locator('[data-nav="routines"]').click()
  await settled(page)
  await expect(top(page).getByRole('button', { name: 'Water 2 L' })).toHaveAttribute('aria-pressed', 'true')
})
