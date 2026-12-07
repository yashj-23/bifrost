// Slice A end to end (plan 01, Task 18): data survives a reload, a backup file restores, the zoom goes in
// and out, and the daily backup runs again when the day changes while the app is open.
import { expect, test, type Page } from '@playwright/test'

/** The stored settings, read straight from IndexedDB (doc/state), or null before the first save. */
function storedSettings(page: Page): Promise<Record<string, unknown> | null> {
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
            const state = get.result as { settings?: Record<string, unknown> } | undefined
            db.close()
            resolve(state?.settings ?? null)
          }
        }
      }),
  )
}

/** Names of the daily backup files the web platform keeps in localStorage (Documents/Bifrost). */
function backupFiles(page: Page): Promise<string[]> {
  return page.evaluate(() => Object.keys(localStorage).filter((k) => k.startsWith('bifrost-doc:Bifrost/')).sort())
}

async function openSettings(page: Page) {
  // Settings opens by holding + for 650 ms (v0.2.1: no menu button).
  const plus = page.getByRole('button', { name: 'Quick capture. Hold for settings' })
  const box = (await plus.boundingBox())!
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2)
  await page.mouse.down()
  await page.waitForTimeout(800)
  await page.mouse.up()
  await expect(page.getByRole('dialog', { name: 'Settings' })).toBeVisible()
}

const home = (page: Page) => page.getByRole('heading', { name: 'Bifrost', exact: true })

/** Taps are ignored while a zoom runs (by design), so wait for the moving levels to settle. */
const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0)

test('reload keeps data', async ({ page }) => {
  await page.goto('/')
  await expect(home(page)).toBeVisible()
  await openSettings(page)
  const daily = page.getByRole('checkbox', { name: 'Daily backup' })
  await expect(daily).toBeChecked()
  await daily.uncheck()
  // The saver writes after its 250 ms debounce; wait for the write, not a fixed time.
  await expect.poll(async () => (await storedSettings(page))?.autoBackup).toBe(false)

  await page.reload()
  await expect(home(page)).toBeVisible()
  await openSettings(page)
  await expect(page.getByRole('checkbox', { name: 'Daily backup' })).not.toBeChecked()
})

test('export then import round trip', async ({ page }, info) => {
  await page.goto('/')
  await expect(home(page)).toBeVisible()
  await openSettings(page)

  const download = page.waitForEvent('download')
  await page.getByRole('button', { name: 'Back up now' }).click()
  const file = info.outputPath((await download).suggestedFilename())
  await (await download).saveAs(file)
  expect(file).toMatch(/bifrost-\d{4}-\d{2}-\d{2}\.json$/)

  const daily = page.getByRole('checkbox', { name: 'Daily backup' })
  await expect(daily).toBeChecked()
  await daily.uncheck()
  await expect.poll(async () => (await storedSettings(page))?.autoBackup).toBe(false)

  await page.locator('input[type="file"]').setInputFiles(file)
  await expect(page.getByText('Replace everything?')).toBeVisible()
  await page.getByRole('button', { name: 'Replace', exact: true }).click()
  await expect(page.getByText('Restored')).toBeVisible()

  await expect(page.getByRole('checkbox', { name: 'Daily backup' })).toBeChecked()
  await expect.poll(async () => (await storedSettings(page))?.autoBackup).toBe(true)
})

test('zoom in and out', async ({ page }) => {
  await page.goto('/')
  await expect(home(page)).toBeVisible()

  for (let round = 0; round < 2; round++) {
    await page.getByRole('button', { name: 'To-do', exact: true }).click()
    await expect(page.getByRole('heading', { name: 'To-do', exact: true })).toBeVisible()
    await expect(page.getByRole('button', { name: 'Areas' })).toBeVisible()
    await settled(page)
    await page.getByRole('button', { name: 'Back' }).click()
    await expect(page.getByRole('heading', { name: 'To-do', exact: true })).toHaveCount(0)
    await expect(home(page)).toBeVisible()
    await expect(page.getByRole('button', { name: 'To-do', exact: true })).toBeVisible()
    await settled(page)
  }
})

test.describe('daily backup', () => {
  test.use({ timezoneId: 'Europe/London' })

  test('daily backup on second day', async ({ page }) => {
    await page.clock.install({ time: new Date('2026-12-07T10:00:00Z') })
    await page.goto('/')
    await expect(home(page)).toBeVisible()
    await expect.poll(() => backupFiles(page)).toEqual(['bifrost-doc:Bifrost/bifrost-2026-12-07.json'])

    // The app stays open into the next day; the minute check notices the new day.
    await page.clock.setSystemTime(new Date('2026-12-08T10:00:00Z'))
    await page.clock.runFor(61_000)
    await expect
      .poll(() => backupFiles(page))
      .toEqual(['bifrost-doc:Bifrost/bifrost-2026-12-07.json', 'bifrost-doc:Bifrost/bifrost-2026-12-08.json'])
  })
})
