// The phone probe (docs/plans/05-slice-e.md Task 1): drives "Bifrost Dev" on a USB-connected phone. Never in CI.
// Needs adb, USB debugging on, and the Dev app installed. Run with `npm run test:phone`.
import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: 'tests/phone',
  testMatch: '**/*.phone.ts',
  timeout: 180_000,
  workers: 1,
  reporter: 'list',
  webServer: { command: 'npm run build && npm run preview -- --port 4173', port: 4173, reuseExistingServer: true },
})
