// Slice C Task 3: the streak rule setting shows what changes before it is applied.
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'
import { withRun } from '../../test/streakRun'
import { StreakRule } from './StreakRule'

const NOW = new Date(2026, 11, 8, 10)

beforeEach(() => {
  useApp.setState((s) => ({ data: withRun(createSeed(NOW), 'Strong Body', 40, 31), today: '2026-12-08', ui: { ...s.ui, toasts: [] } }))
})

const rule = () => useApp.getState().data.settings.streakMinTicks
const group = () => screen.getByRole('group', { name: 'A day counts with at least' })

test('rule change preview: picking 3 shows the drop; nothing changes until Apply', async () => {
  const user = userEvent.setup()
  render(<StreakRule />)
  expect(within(group()).getByRole('button', { name: '1 tick' })).toHaveAttribute('aria-pressed', 'true')
  await user.click(within(group()).getByRole('button', { name: '3 ticks' }))
  expect(screen.getByText('Strong Body: 40 → 31 days')).toBeInTheDocument()
  expect(rule()).toBe(1)
  await user.click(screen.getByRole('button', { name: 'Apply' }))
  expect(rule()).toBe(3)
  expect(screen.queryByText(/→/)).not.toBeInTheDocument()
  expect(within(group()).getByRole('button', { name: '3 ticks' })).toHaveAttribute('aria-pressed', 'true')
})

test('Cancel keeps the old rule', async () => {
  const user = userEvent.setup()
  render(<StreakRule />)
  await user.click(within(group()).getByRole('button', { name: '3 ticks' }))
  await user.click(screen.getByRole('button', { name: 'Cancel' }))
  expect(rule()).toBe(1)
  expect(screen.queryByText(/→/)).not.toBeInTheDocument()
  expect(within(group()).getByRole('button', { name: '1 tick' })).toHaveAttribute('aria-pressed', 'true')
})

test('a change that moves no streak says so', async () => {
  useApp.setState({ data: withRun(createSeed(NOW), 'Strong Body', 40, 40) })
  const user = userEvent.setup()
  render(<StreakRule />)
  await user.click(within(group()).getByRole('button', { name: '2 ticks' }))
  expect(screen.getByText('No streak changes.')).toBeInTheDocument()
})

test('no axe violations', async () => {
  const user = userEvent.setup()
  const { container } = render(<StreakRule />)
  await user.click(within(group()).getByRole('button', { name: '3 ticks' }))
  expect(await axe(container)).toHaveNoViolations()
})
