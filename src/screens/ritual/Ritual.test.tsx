// Slice D Task 5 (cut down): the Morning button opens the 3-step ritual; Start marks it done, Skip and back just close.
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { planDays } from '../../domain/playbook'
import { createSeed } from '../../domain/seed'
import type { AppState } from '../../domain/types'
import { runBack } from '../../nav/back'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 8, 8)
const TODAY = dayKey(NOW, 4)

function setup(data: AppState = planDays(createSeed(NOW), TODAY)) {
  useApp.setState((s) => ({ data, today: TODAY, ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false } }))
  const user = userEvent.setup()
  const r = render(<App />)
  return { user, ...r }
}
const state = () => useApp.getState()
const heading = () => screen.getByRole('dialog').querySelector('h2')!.textContent

test('it never opens by itself; Morning opens it', async () => {
  const { user } = setup()
  expect(screen.queryByRole('dialog')).toBeNull()
  await user.click(screen.getByRole('button', { name: 'Morning' }))
  expect(heading()).toBe('Who you are today')
})

test('walks who you are → remember → first move, and Start marks today done', async () => {
  const { user, container } = setup()
  await user.click(screen.getByRole('button', { name: 'Morning' }))
  const home = state().data.identities.filter((i) => i.onHome && !i.archived)
  for (const i of home) expect(within(screen.getByRole('dialog')).getByText(i.iam)).toBeInTheDocument()
  expect(await axe(container)).toHaveNoViolations()

  await user.click(screen.getByRole('button', { name: 'Next' }))
  expect(heading()).toBe('Remember')
  const planned = state().data.dailyPlan[0]!.cardIds.map((id) => state().data.cards.find((c) => c.id === id)!.text)
  for (const t of planned) expect(within(screen.getByRole('dialog')).getByText(t)).toBeInTheDocument()

  await user.click(screen.getByRole('button', { name: 'Next' }))
  expect(heading()).toBe('Your first move')
  expect(screen.getByRole('dialog')).toHaveTextContent('Study')
  await user.click(screen.getByRole('button', { name: 'Start' }))
  expect(screen.queryByRole('dialog')).toBeNull()
  expect(state().data.ritual.doneOn).toBe(TODAY)
  expect(state().ui.toasts.map((t) => t.text)).toContain('Go.')
})

test('no cards planned: Remember is left out', async () => {
  const seed = createSeed(NOW)
  const { user } = setup({ ...seed, cards: seed.cards.filter((c) => seed.folders.find((f) => f.id === c.folderId)!.section !== 'playbook') })
  await user.click(screen.getByRole('button', { name: 'Morning' }))
  expect(screen.getByText('Morning · 1 of 2')).toBeInTheDocument()
  await user.click(screen.getByRole('button', { name: 'Next' }))
  expect(heading()).toBe('Your first move')
})

test('Skip closes without marking it done', async () => {
  const { user } = setup()
  await user.click(screen.getByRole('button', { name: 'Morning' }))
  await user.click(screen.getByRole('button', { name: 'Skip' }))
  expect(screen.queryByRole('dialog')).toBeNull()
  expect(state().data.ritual.doneOn).toBeNull()
})

test('Android back skips it', async () => {
  const { user } = setup()
  await user.click(screen.getByRole('button', { name: 'Morning' }))
  runBack(() => {})
  expect(state().ui.ritualOpen).toBe(false)
  expect(state().data.ritual.doneOn).toBeNull()
})

test("Home's Playbook card shows today's planned card", () => {
  setup()
  const first = state().data.cards.find((c) => c.id === state().data.dailyPlan[0]!.cardIds[0])!
  expect(screen.getByRole('button', { name: 'Playbook' })).toHaveTextContent(first.text.split('\n')[0]!)
})
