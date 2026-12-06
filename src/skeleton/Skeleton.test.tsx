import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import { createFakePlatform, setPlatformForTests } from '../platform'
import type { ScheduledNotification } from '../platform'
import pkg from '../../package.json'
import { Skeleton } from './Skeleton'

function setup() {
  const p = createFakePlatform()
  setPlatformForTests(p)
  const view = render(<Skeleton />)
  return { p, user: userEvent.setup(), ...view }
}
const called = (p: ReturnType<typeof createFakePlatform>, name: string) => p.calls.filter((c) => c.name === name)

test('Vibrate calls haptics.pattern', async () => {
  const { p, user } = setup()
  await user.click(screen.getByRole('button', { name: 'Vibrate' }))
  expect(called(p, 'haptics.pattern')).toHaveLength(1)
})

test('Notify in 10 s asks then schedules one item about 10 s ahead', async () => {
  const { p, user } = setup()
  const before = Date.now()
  await user.click(screen.getByRole('button', { name: 'Notify in 10 s' }))
  const names = p.calls.map((c) => c.name).filter((n) => n.startsWith('notify.'))
  expect(names).toEqual(['notify.request', 'notify.schedule'])
  const items = called(p, 'notify.schedule')[0]!.args[0] as ScheduledNotification[]
  expect(items).toHaveLength(1)
  const delta = items[0]!.at!.getTime() - before
  expect(delta).toBeGreaterThanOrEqual(9_000)
  expect(delta).toBeLessThanOrEqual(11_000)
})

test('Write backup file writes Bifrost/skeleton-test.json', async () => {
  const { p, user } = setup()
  await user.click(screen.getByRole('button', { name: 'Write backup file' }))
  expect(p.files.has('Bifrost/skeleton-test.json')).toBe(true)
})

test('Share calls files.shareText', async () => {
  const { p, user } = setup()
  await user.click(screen.getByRole('button', { name: 'Share' }))
  expect(called(p, 'files.shareText')).toHaveLength(1)
})

test('Copy writes the skeleton text', async () => {
  const { p, user } = setup()
  await user.click(screen.getByRole('button', { name: 'Copy' }))
  expect(called(p, 'clipboard.write')[0]!.args).toEqual(['Bifrost skeleton'])
})

test('Tick raises the visible count by 1', async () => {
  const { user } = setup()
  // Wait for the DB read: the count shows '…' until then.
  const start = await vi.waitFor(() => {
    const n = Number(screen.getByTestId('count').textContent)
    expect(n).not.toBeNaN()
    return n
  })
  await user.click(screen.getByRole('button', { name: 'Tick' }))
  await vi.waitFor(() => expect(Number(screen.getByTestId('count').textContent)).toBe(start + 1))
})

test('shows version', () => {
  setup()
  expect(screen.getByText(`v${pkg.version}`)).toBeInTheDocument()
})

test('has no axe violations', async () => {
  const { container } = setup()
  await screen.findByTestId('count')
  expect(await axe(container)).toHaveNoViolations()
})
