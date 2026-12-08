// What the phone is doing during each freeze (plan 05, Task 2). For three moves it records a Chrome trace and a
// JS CPU profile inside "Bifrost Dev", then prints, per frame over 50 ms: when it hit (ms after the tap), which
// thread was busy, and what the time went on (script, style, layout, paint, raster, GPU, GC), plus the busiest
// JS functions mapped back to source through the build's source maps. Run with a sourcemap build:
//   npx vite build --sourcemap && npx vite preview --port 4173 &   then   npx playwright test -c playwright.phone.config.ts freezes
import { _android as android, expect, test, type CDPSession, type Page } from '@playwright/test'
import { execFileSync } from 'node:child_process'
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { SourceMapConsumer } from 'source-map-js'

const PKG = 'com.yashj.bifrost.debug'
const OUT = 'test-results/phone'
const top = (page: Page) => page.locator('.layer:not(.prep)').last()
const settled = (page: Page) => expect(page.locator('.moving')).toHaveCount(0, { timeout: 10_000 })
const home = (page: Page, name: string) => page.getByRole('button', { name, exact: true })
const back = (page: Page) => top(page).getByRole('button', { name: 'Back' }).click()

type Ev = { name: string; ph: string; ts: number; dur?: number; tid: number; pid: number; cat: string; args?: Record<string, unknown> }

const KIND: [RegExp, string][] = [
  [/GC|V8\.GCScavenger|V8\.GCFinalizeMC|MinorGC|MajorGC/, 'GC'],
  [/^(FunctionCall|EvaluateScript|v8\.callFunction|v8\.run|TimerFire|FireAnimationFrame|EventDispatch|RunMicrotasks|v8\.compile|V8\.CompileLazy)/, 'script'],
  [/^(UpdateLayoutTree|RecalculateStyles|ParseAuthorStyleSheet)/, 'style'],
  [/^(Layout|UpdateLayerTree|HitTest)/, 'layout'],
  [/^(Paint|PrePaint|Layerize|PaintImage|Decode)/, 'paint'],
  [/^(Commit|CompositeLayers|ProxyMain::BeginMainFrame::commit)/, 'commit'],
  [/^(ParseHTML)/, 'parse'],
]

async function trace(page: Page, cdp: CDPSession, act: () => Promise<void>) {
  await cdp.send('Profiler.enable')
  await cdp.send('Profiler.setSamplingInterval', { interval: 200 })
  await cdp.send('Tracing.start', {
    transferMode: 'ReturnAsStream',
    traceConfig: {
      includedCategories: [
        'devtools.timeline', 'disabled-by-default-devtools.timeline', 'disabled-by-default-devtools.timeline.frame',
        'blink', 'cc', 'gpu', 'viz', 'v8', 'v8.execute', 'toplevel', 'benchmark', 'disabled-by-default-v8.gc',
        'blink.user_timing', 'disabled-by-default-cc.debug',
      ],
    },
  })
  await cdp.send('Profiler.start')
  await page.evaluate(() => {
    const w = window as unknown as { __f: number[]; __run: boolean }
    w.__f = []
    w.__run = true
    const tick = (t: number) => {
      if (!w.__run) return
      w.__f.push(t - performance.getEntriesByName('tap')[0]!.startTime)
      requestAnimationFrame(tick)
    }
    performance.clearMarks('tap')
    performance.mark('tap')
    requestAnimationFrame(tick)
  })
  const t0Wall = Date.now()
  await act()
  await page.waitForTimeout(1800) // fixed: expect-polling would add stalls of its own
  const rafs = await page.evaluate(() => {
    const w = window as unknown as { __f: number[]; __run: boolean }
    w.__run = false
    return w.__f
  })
  const { profile } = await cdp.send('Profiler.stop')
  const done = new Promise<string>((resolve) => cdp.once('Tracing.tracingComplete', (e) => resolve(e.stream as string)))
  await cdp.send('Tracing.end')
  const stream = await done
  let text = ''
  for (;;) {
    const r = await cdp.send('IO.read', { handle: stream, size: 1 << 20 })
    text += r.base64Encoded ? Buffer.from(r.data, 'base64').toString() : r.data
    if (r.eof) break
  }
  await cdp.send('IO.close', { handle: stream })
  const parsed = JSON.parse(text) as { traceEvents?: Ev[] } | Ev[]
  return { events: Array.isArray(parsed) ? parsed : (parsed.traceEvents ?? []), profile, t0Wall, rafs }
}

function threads(events: Ev[]) {
  const names = new Map<string, string>()
  for (const e of events) if (e.ph === 'M' && e.name === 'thread_name') names.set(`${e.pid}:${e.tid}`, String(e.args?.name))
  return names
}

/** Long top-level tasks per thread, with time split by kind (overlapping children counted once, outermost wins). */
function longTasks(events: Ev[], minMs: number) {
  const names = threads(events)
  const byThread = new Map<string, Ev[]>()
  for (const e of events) {
    if (e.ph !== 'X' || e.dur === undefined) continue
    const k = `${e.pid}:${e.tid}`
    if (!byThread.has(k)) byThread.set(k, [])
    byThread.get(k)!.push(e)
  }
  const out: { thread: string; start: number; ms: number; split: Record<string, number>; top: string[] }[] = []
  for (const [k, evs] of byThread) {
    const thread = names.get(k) ?? k
    const tasks = evs.filter((e) => /RunTask|ThreadControllerImpl::RunTask|ThreadPool_RunTask|SequenceManager/.test(e.name) && e.dur! / 1000 >= minMs)
    for (const t of tasks) {
      const inside = evs.filter((e) => e !== t && e.ts >= t.ts && e.ts + e.dur! <= t.ts + t.dur!)
      const split: Record<string, number> = {}
      const claimed: [number, number][] = []
      for (const e of inside.sort((a, b) => b.dur! - a.dur!)) {
        const kind = KIND.find(([re]) => re.test(e.name))?.[1]
        if (!kind) continue
        if (claimed.some(([s, end]) => e.ts >= s && e.ts + e.dur! <= end)) continue
        claimed.push([e.ts, e.ts + e.dur!])
        split[kind] = (split[kind] ?? 0) + e.dur! / 1000
      }
      const named = inside.filter((e) => e.dur! / 1000 > 3).sort((a, b) => b.dur! - a.dur!).slice(0, 6)
      out.push({
        thread,
        start: t.ts,
        ms: Math.round(t.dur! / 1000),
        split: Object.fromEntries(Object.entries(split).map(([a, b]) => [a, Math.round(b)])),
        top: named.map((e) => `${e.name} ${Math.round(e.dur! / 1000)}ms`),
      })
    }
  }
  return out.sort((a, b) => a.start - b.start)
}

/** Self time per JS function, mapped to source where a .map file exists in dist/assets. */
function hotFunctions(profile: { nodes: { id: number; callFrame: { functionName: string; url: string; lineNumber: number; columnNumber: number }; hitCount?: number }[]; samples?: number[]; timeDeltas?: number[] }) {
  const self = new Map<number, number>()
  const samples = profile.samples ?? []
  const deltas = profile.timeDeltas ?? []
  samples.forEach((id, i) => self.set(id, (self.get(id) ?? 0) + (deltas[i + 1] ?? deltas[i] ?? 0) / 1000))
  const maps = new Map<string, SourceMapConsumer | null>()
  const where = (url: string, line: number, col: number) => {
    const file = url.split('/').pop() ?? ''
    if (!maps.has(file)) {
      const p = `dist/assets/${file}.map`
      maps.set(file, existsSync(p) ? new SourceMapConsumer(JSON.parse(readFileSync(p, 'utf8'))) : null)
    }
    const m = maps.get(file)
    if (!m) return `${file}:${line + 1}:${col + 1}`
    const o = m.originalPositionFor({ line: line + 1, column: col })
    return o.source ? `${o.source.replace(/^.*?(src|node_modules)\//, '$1/')}:${o.line} ${o.name ?? ''}` : `${file}:${line + 1}`
  }
  const rows = new Map<string, number>()
  for (const n of profile.nodes) {
    const ms = self.get(n.id) ?? 0
    if (!ms) continue
    const f = n.callFrame
    const key = f.url ? `${f.functionName || '(anon)'} @ ${where(f.url, f.lineNumber, f.columnNumber)}` : `(${f.functionName || 'native'})`
    rows.set(key, (rows.get(key) ?? 0) + ms)
  }
  return [...rows].sort((a, b) => b[1] - a[1]).slice(0, 15).map(([k, ms]) => `${Math.round(ms).toString().padStart(5)} ms  ${k}`)
}

const MOVES: Record<string, { before?: (p: Page) => Promise<void>; act: (p: Page) => Promise<void>; after: (p: Page) => Promise<void> }> = {
  'open Playbook': { act: (p) => home(p, 'Playbook').click(), after: back },
  'close Overview': { before: (p) => home(p, 'Overview').click(), act: back, after: async () => undefined },
  'close a Playbook folder': {
    before: async (p) => {
      await home(p, 'Playbook').click()
      await settled(p)
      await top(p).locator('.fd').first().click()
    },
    act: back,
    after: back,
  },
}

test('freezes on the phone', async () => {
  const [device] = await android.devices()
  if (!device) throw new Error('No phone found.')
  execFileSync('adb', ['-s', device.serial(), 'reverse', 'tcp:4173', 'tcp:4173'])
  await device.shell(`am force-stop ${PKG}`)
  await device.shell(`monkey -p ${PKG} -c android.intent.category.LAUNCHER 1`)
  const page = await (await device.webView({ pkg: PKG })).page()
  if (process.env.X) await page.goto(`http://localhost:4173/?x=${process.env.X}`) // TEMP EXPERIMENT
  await expect(page.getByRole('heading', { name: 'Bifrost', exact: true })).toBeVisible({ timeout: 30_000 })
  await page.waitForTimeout(3000)
  const cdp = await page.context().newCDPSession(page)
  mkdirSync(OUT, { recursive: true })
  const report: string[] = []

  for (const [name, m] of Object.entries(MOVES)) {
    // One warm-up, so the numbers are a normal tap, not the first ever.
    for (const step of [m.before, m.act, m.after]) {
      if (!step) continue
      await step(page)
      await settled(page)
    }
    await page.waitForTimeout(500)
    if (m.before) {
      await m.before(page)
      await settled(page)
      await page.waitForTimeout(400)
    }
    const { events, profile, rafs } = await trace(page, cdp, () => m.act(page))
    await m.after(page)
    await settled(page)
    await page.waitForTimeout(500)
    writeFileSync(`${OUT}/trace-${name.replace(/ /g, '-')}.json`, JSON.stringify({ traceEvents: events }))

    const tap = events.find((e) => e.name === 'tap')?.ts ?? events.filter((e) => e.ph === 'X').reduce((a, e) => Math.min(a, e.ts), Infinity)
    const at = (ts: number) => Math.round((ts - tap) / 1000)
    const slow = rafs.slice(1).map((t, i) => [Math.round(t), Math.round(t - rafs[i]!)] as const).filter(([, d]) => d > 25)
    const sum = (re: RegExp) => Math.round(events.filter((e) => e.ph === 'X' && re.test(e.name)).reduce((a, e) => a + (e.dur ?? 0), 0) / 1000)
    report.push(`\n=== ${name} ===   GPU painting ${sum(/^RendererRasterWorker$/)} ms, new textures ${sum(/^SharedImageStub::OnCreateSharedImage$/)} ms`)
    report.push(`  slow frames (ended at ms after tap : took ms): ${slow.map(([t, d]) => `${t}:${d}`).join(' ')}`)
    const seen = new Set<string>()
    for (const t of longTasks(events, 25)) {
      const key = `${t.thread}@${t.start}`
      if (seen.has(key) || /Tracing|IO\.|Profiler/.test(t.top.join())) continue
      seen.add(key)
      report.push(`  +${at(t.start).toString().padStart(5)} ms  ${t.ms.toString().padStart(4)} ms  ${t.thread.padEnd(22)} ${JSON.stringify(t.split)}  | ${t.top.slice(0, 4).join(', ')}`)
    }
    // Which layers were painted, and how long recording their paint took (a proxy for what the GPU then rasters).
    const layerNames = new Map<number, string>()
    const walk = (o: unknown) => {
      if (!o || typeof o !== 'object') return
      const r = o as Record<string, unknown>
      if (typeof r.layer_id === 'number' && typeof r.layer_name === 'string') layerNames.set(r.layer_id, r.layer_name)
      if (typeof r.id === 'number' && typeof r.debug_name === 'string') layerNames.set(r.id, r.debug_name)
      for (const v of Object.values(r)) if (v && typeof v === 'object') walk(v)
    }
    for (const e of events) if (e.ph === 'O' && e.args) walk(e.args)
    const byLayer = new Map<string, { ms: number; n: number; first: number }>()
    for (const e of events) {
      if (e.ph !== 'X' || e.name !== 'RasterTask') continue
      const id = ((e.args as { tileData?: { layerId?: number } })?.tileData?.layerId) ?? -1
      const k = layerNames.get(id) ?? `layer ${id}`
      const r = byLayer.get(k) ?? { ms: 0, n: 0, first: at(e.ts) }
      r.ms += (e.dur ?? 0) / 1000
      r.n++
      byLayer.set(k, r)
    }
    report.push('  tiles painted, by layer:')
    for (const [k, r] of [...byLayer].sort((a, b) => b[1].ms - a[1].ms).slice(0, 10)) report.push(`    ${Math.round(r.ms).toString().padStart(4)} ms  ${r.n} tiles  from +${r.first} ms  ${k.slice(0, 110)}`)
    report.push('  hottest JS (self time):')
    for (const r of hotFunctions(profile as never)) report.push(`    ${r}`)
  }
  const text = report.join('\n')
  writeFileSync(`${OUT}/freezes.txt`, text)
  console.log(text)
  await device.shell(`am force-stop ${PKG}`)
  await device.close()
})
