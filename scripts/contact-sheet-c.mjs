#!/usr/bin/env node
// Visual check for Slice C (plan 03, Task 9): the built app (top row) over prototype 2 (bottom row) at 390×844:
// Identity folders | an identity page | Streaks | a big streak page. Writes deliverables/slice-c-vs-prototype.png.
// Usage: npm run build && node scripts/contact-sheet-c.mjs   (needs ffmpeg on PATH)
import { spawn, spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import { chromium } from '@playwright/test'

const root = resolve(import.meta.dirname, '..')
const PORT = 4175
const OUT = join(root, 'deliverables', 'slice-c-vs-prototype.png')
const PROTOTYPE = pathToFileURL(join(root, 'design', 'prototype2', 'index.html')).href
const VIEW = { viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true, reducedMotion: 'reduce' }

const APP = {
  url: `http://localhost:${PORT}/`,
  identity: 'button[aria-label="Identity"]',
  folder: '.layer .fd:not(.new)',
  streaks: 'button[aria-label="Streaks"]',
  grid: '.layer .hab .open',
}
const PROTO = { url: PROTOTYPE, identity: '[data-go="identity"]', folder: '.layer .fd[data-go]', streaks: '[data-go="streaks"]', grid: '.layer .hab' }

function run(cmd, args) {
  const r = spawnSync(cmd, args, { cwd: root, stdio: 'inherit' })
  if (r.status !== 0) throw new Error(`${cmd} ${args.join(' ')} failed`)
}

async function waitForServer(url, ms = 20_000) {
  const end = Date.now() + ms
  while (Date.now() < end) {
    try {
      if ((await fetch(url)).ok) return
    } catch {
      // not up yet
    }
    await new Promise((r) => setTimeout(r, 200))
  }
  throw new Error(`preview server did not start at ${url}`)
}

/** Opens `first` then `second` from Home, screenshotting after each. */
async function pair(browser, s, first, second, dir, name) {
  const ctx = await browser.newContext(VIEW)
  const page = await ctx.newPage()
  await page.goto(s.url)
  await page.waitForTimeout(2800)
  await page.locator(first).first().click()
  await page.waitForTimeout(1200)
  const a = join(dir, `${name}-1.png`)
  await page.screenshot({ path: a })
  await page.locator(second).first().click()
  await page.waitForTimeout(1500)
  const b = join(dir, `${name}-2.png`)
  await page.screenshot({ path: b })
  await ctx.close()
  return [a, b]
}

const server = spawn('npx', ['vite', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' })
try {
  await waitForServer(`http://localhost:${PORT}/`)
  const dir = mkdtempSync(join(tmpdir(), 'bifrost-sheet-c-'))
  const browser = await chromium.launch()
  try {
    const row = async (s, n) => [...(await pair(browser, s, s.identity, s.folder, dir, `${n}-id`)), ...(await pair(browser, s, s.streaks, s.grid, dir, `${n}-st`))]
    const files = [...(await row(APP, 'app')), ...(await row(PROTO, 'proto'))]
    mkdirSync(join(root, 'deliverables'), { recursive: true })
    const inputs = files.flatMap((f) => ['-i', f])
    run('ffmpeg', ['-y', '-loglevel', 'error', ...inputs, '-filter_complex', 'xstack=inputs=8:layout=0_0|w0_0|w0+w1_0|w0+w1+w2_0|0_h0|w0_h0|w0+w1_h0|w0+w1+w2_h0,scale=iw/2:-1', OUT])
    console.log(`Wrote ${OUT}`)
  } finally {
    await browser.close()
  }
} finally {
  server.kill()
}
