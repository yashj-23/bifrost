import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 7, 10, 0)
const CARDS = ['Overview', 'Identity', 'To-do', 'Streaks', 'Playbook']

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const card = (name: string) => screen.getByRole('button', { name })

test('shows 5 page-cards in order', () => {
  render(<App />)
  const cards = screen.getAllByRole('button', { name: /^(Overview|Identity|To-do|Streaks|Playbook)$/ })
  expect(cards.map((c) => c.getAttribute('aria-label'))).toEqual(CARDS)
  expect(screen.getByRole('heading', { name: 'Bifrost' })).toBeInTheDocument()
  expect(screen.getByText('Monday, 7 December')).toBeInTheDocument()
})

test('cards show the seeded document', () => {
  render(<App />)
  // Priority #1 is Study; its first step was done yesterday, so NEXT is the second one.
  expect(card('To-do')).toHaveTextContent('Study · next')
  expect(card('To-do')).toHaveTextContent('Make 5 flash cards')
  expect(card('Playbook')).toHaveTextContent('Work at the desk, never on the bed.')
  expect(card('Identity').querySelectorAll('.mini-ring')).toHaveLength(4)
  expect(card('Identity')).toHaveTextContent('Day 0')
  expect(card('Streaks').querySelectorAll('.mg')).toHaveLength(4)
})

test('tapping To-do opens the To-do section and back returns', async () => {
  const user = userEvent.setup()
  render(<App />)
  await user.click(card('To-do'))
  expect(screen.getByRole('heading', { name: 'To-do' })).toBeInTheDocument()
  expect(screen.getByText('Coming in the next build')).toBeVisible()
  expect(useApp.getState().ui.stack).toEqual([{ s: 'todo' }])
  await waitFor(() => expect(useApp.getState().ui.moving).toBe(false))

  await user.click(screen.getByRole('button', { name: 'Back' }))
  await waitFor(() => expect(useApp.getState().ui.stack).toEqual([]))
  expect(screen.queryByRole('heading', { name: 'To-do' })).not.toBeInTheDocument()
  expect(card('To-do')).toBeVisible()
})

test('renders an empty document', () => {
  const seed = createSeed(NOW)
  useApp.setState({
    data: { ...seed, areas: [], identities: [], cards: [], steps: [], priorities: [], checkins: {} },
  })
  expect(() => render(<App />)).not.toThrow()
  expect(card('To-do')).toHaveTextContent('Write your first step')
  expect(card('Playbook')).toHaveTextContent('Add your first card')
  expect(card('Identity').querySelectorAll('.mini-ring')).toHaveLength(0)
  expect(card('Identity')).toHaveTextContent(/^Day 0$/)
})

test('has no axe violations', async () => {
  const { container } = render(<App />)
  expect(await axe(container)).toHaveNoViolations()
})
