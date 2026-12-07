// Slice C Task 7: the Edit identity sheet.
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'
import { HOME_FULL } from './EditIdentitySheet'

const NOW = new Date(2026, 11, 8, 10)

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const data = () => useApp.getState().data
const engineer = () => data().identities.find((i) => i.name === 'Independent Engineer')!
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const page = () => document.querySelectorAll<HTMLElement>('.layer')[1]!

let container: HTMLElement
async function openEdit() {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'Identity' }))
  await settled()
  await user.click(document.querySelector<HTMLElement>(`[data-nav="identity:${engineer().id}"]`)!)
  await settled()
  await user.click(within(page()).getByRole('button', { name: /Thoughts, choices, behaviors/ }))
  return { user, sheet: screen.getByRole('dialog', { name: 'Edit identity' }) }
}

test('edit first behavior changes the tile line', async () => {
  const { user, sheet } = await openEdit()
  const first = within(sheet).getByLabelText('Behaviors 1')
  await user.clear(first)
  await user.type(first, 'Write the test first')
  await user.click(within(sheet).getByRole('button', { name: 'Save' }))
  expect(engineer().lists.behavior[0]).toBe('Write the test first')
  expect(within(page()).getByRole('button', { name: /^Behavior:/ })).toHaveTextContent('Write the test first')
})

test('add and remove lines; empty lines are dropped on save', async () => {
  const { user, sheet } = await openEdit()
  const before = engineer().lists.drop.length
  await user.click(within(sheet).getByRole('button', { name: 'Add a line to Old emotions to drop' }))
  await user.type(within(sheet).getByLabelText(`Old emotions to drop ${before + 1}`), 'Panic')
  await user.click(within(sheet).getByRole('button', { name: 'Add a line to Old emotions to drop' }))
  await user.click(within(sheet).getByRole('button', { name: 'Remove Thought cues 1' }))
  await user.click(within(sheet).getByRole('button', { name: 'Save' }))
  expect(engineer().lists.drop).toHaveLength(before + 1)
  expect(engineer().lists.drop.at(-1)).toBe('Panic')
  expect(engineer().lists.thought[0]).toBe(createSeed(NOW).identities.find((i) => i.name === 'Independent Engineer')!.lists.thought[1])
})

test('cancel discards', async () => {
  const { user, sheet } = await openEdit()
  const before = engineer()
  await user.clear(within(sheet).getByLabelText('Identity name'))
  await user.type(within(sheet).getByLabelText('Identity name'), 'Changed')
  await user.click(within(sheet).getByRole('button', { name: 'Cancel' }))
  expect(engineer()).toEqual(before)
})

test('Show on Home: a fifth is blocked with a toast; turning one off is saved', async () => {
  const { user, sheet } = await openEdit()
  // The seed puts the first 4 identities on Home; the engineer is one of them.
  const sw = within(sheet).getByRole('switch', { name: 'Show on Home' })
  expect(sw).toBeChecked()
  await user.click(sw)
  await user.click(within(sheet).getByRole('button', { name: 'Save' }))
  expect(engineer().onHome).toBe(false)
  const other = data().identities.find((i) => !i.onHome && i.id !== engineer().id)!
  useApp.setState((s) => ({ data: { ...s.data, identities: s.data.identities.map((i) => (i.id === other.id ? { ...i, onHome: true } : i)) } }))
  await user.click(within(page()).getByRole('button', { name: /Thoughts, choices, behaviors/ }))
  const sheet2 = screen.getByRole('dialog', { name: 'Edit identity' })
  await user.click(within(sheet2).getByRole('switch', { name: 'Show on Home' }))
  expect(within(sheet2).getByRole('switch', { name: 'Show on Home' })).not.toBeChecked()
  expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain(HOME_FULL)
})

test('archive asks first, then hides the identity and goes back', async () => {
  const { user, sheet } = await openEdit()
  await user.click(within(sheet).getByRole('button', { name: 'Archive identity' }))
  expect(engineer().archived).toBe(false)
  await user.click(within(sheet).getByRole('button', { name: 'Archive Independent Engineer? Its streak is kept.' }))
  expect(engineer()).toMatchObject({ archived: true, onHome: false })
  await settled()
  expect(useApp.getState().ui.stack).toHaveLength(1)
})

test('no axe violations', async () => {
  await openEdit()
  expect(await axe(container)).toHaveNoViolations()
})
