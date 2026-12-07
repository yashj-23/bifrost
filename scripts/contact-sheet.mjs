#!/usr/bin/env node
// Visual check (plan 01, Task 18): screenshots the built app's Home and To-do at 390×844 next to the same
// screens of the prototype, and joins them with ffmpeg into deliverables/slice-a-vs-prototype.png
// (app Home | prototype Home | app To-do | prototype To-do). Review it by eye.
// Usage: node scripts/contact-sheet.mjs   (builds dist/ first if it is missing; needs ffmpeg on PATH)
import { spawn, spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import { chromium } from '@playwright/test'

const root = resolve(import.meta.dirname, '..')
const PORT = 4174
const OUT = join(root, 'deliverables', 'slice-a-vs-prototype.png')
const PROTOTYPE = pathToFileURL(join(root, 'design', 'prototype2', 'index.html')).href
const VIEW = { viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true, reducedMotion: 'reduce' }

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

/** Screenshots Home, then taps the To-do page and screenshots it once the zoom has settled. */
async function shoot(browser, url, todo, dir, name) {
  const ctx = await browser.newContext(VIEW)
  const page = await ctx.newPage()
  await page.goto(url)
  await page.waitForTimeout(1200)
  const home = join(dir, `${name}-home.png`)
  await page.screenshot({ path: home })
  await page.locator(todo).first().click()
  await page.waitForTimeout(1200)
  const section = join(dir, `${name}-todo.png`)
  await page.screenshot({ path: section })
  await ctx.close()
  return [home, section]
}

if (!existsSync(join(root, 'dist', 'index.html'))) run('npm', ['run', 'build'])
const server = spawn('npx', ['vite', 'preview', '--port', String(PORT), '--strictPort'], { cwd: root, stdio: 'ignore' })
try {
  await waitForServer(`http://localhost:${PORT}/`)
  const dir = mkdtempSync(join(tmpdir(), 'bifrost-sheet-'))
  const browser = await chromium.launch()
  try {
    const [appHome, appTodo] = await shoot(browser, `http://localhost:${PORT}/`, 'button[aria-label="To-do"]', dir, 'app')
    const [protoHome, protoTodo] = await shoot(browser, PROTOTYPE, '[data-go="todo"]', dir, 'prototype')
    mkdirSync(join(root, 'deliverables'), { recursive: true })
    const inputs = [appHome, protoHome, appTodo, protoTodo].flatMap((f) => ['-i', f])
    run('ffmpeg', ['-y', '-loglevel', 'error', ...inputs, '-filter_complex', 'hstack=inputs=4', OUT])
    console.log(`Wrote ${OUT} (app Home | prototype Home | app To-do | prototype To-do)`)
  } finally {
    await browser.close()
  }
} finally {
  server.kill()
}
