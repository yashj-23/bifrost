// @vitest-environment node
import { spawnSync } from 'node:child_process'

const SHA = 'ab12cd34'.repeat(8)
const run = (input, pinned) =>
  spawnSync('bash', ['scripts/check-fingerprint.sh'], { input, encoding: 'utf8', env: { ...process.env, BECOMING_CERT_SHA256: pinned } })

test('fingerprint check passes on match', () => {
  const r = run(`Verifies\nSigner #1 certificate DN: CN=Becoming\nSigner #1 certificate SHA-256 digest: ${SHA}\n`, SHA)
  expect(r.status).toBe(0)
})

test('fingerprint check ignores case and colons in the pinned value', () => {
  const pinned = SHA.toUpperCase().match(/../g).join(':')
  expect(run(`Signer #1 certificate SHA-256 digest: ${SHA}\n`, pinned).status).toBe(0)
})

test('fingerprint check fails on mismatch', () => {
  const r = run(`Signer #1 certificate SHA-256 digest: ${'ff'.repeat(32)}\n`, SHA)
  expect(r.status).toBe(1)
  expect(r.stderr).toContain('Signing certificate does not match the pinned fingerprint')
})

test('fingerprint check fails on empty input', () => {
  expect(run('', SHA).status).toBe(1)
})

test('fingerprint check fails when no fingerprint is pinned', () => {
  expect(run(`Signer #1 certificate SHA-256 digest: ${SHA}\n`, '').status).toBe(1)
})
