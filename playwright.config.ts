import { defineConfig } from '@playwright/test'

const phone = {
  browserName: 'chromium' as const,
  viewport: { width: 390, height: 844 },
  deviceScaleFactor: 2,
  hasTouch: true,
  isMobile: true,
}

// The frame budget run (tests/perf, npm run test:perf) is never part of `playwright test` or CI.
const perf = !!process.env.BIFROST_PERF

export default defineConfig({
  testDir: 'tests/e2e',
  retries: process.env.CI ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: { baseURL: 'http://localhost:4173' },
  webServer: { command: 'npm run build && npm run preview -- --port 4173', port: 4173, reuseExistingServer: !process.env.CI },
  projects: perf
    ? [{ name: 'perf', testDir: 'tests/perf', testMatch: '**/*.perf.ts', use: phone }]
    : [{ name: 'chromium', use: phone }],
})
