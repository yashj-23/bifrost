// @vitest-environment node
import { readFileSync } from 'node:fs'

const html = readFileSync('index.html', 'utf8')
const EXPECTED = [
  "default-src 'self'",
  "script-src 'self'",
  "img-src 'self' blob: data:",
  "media-src 'self' blob:",
  "style-src 'self' 'unsafe-inline'",
  "connect-src 'self'",
]

test('index.html has the exact CSP', () => {
  const m = /<meta http-equiv="Content-Security-Policy" content="([^"]+)"/.exec(html)
  expect(m).not.toBeNull()
  const directives = m![1]!.split(';').map((d) => d.trim()).filter(Boolean)
  expect(directives.sort()).toEqual([...EXPECTED].sort())
  expect(html).not.toMatch(/https?:/)
})

test('no remote font or script tags', () => {
  expect(html).not.toContain('<link href="http')
  expect(html).not.toContain('<script src="http')
})

test('phone meta tags', () => {
  expect(html).toContain('viewport-fit=cover')
  expect(html).toContain('<meta name="theme-color" content="#07070A"')
  expect(html).toContain('<html lang="en">')
})
