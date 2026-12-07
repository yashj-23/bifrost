// Slice C Task 6: the Identity section (level 2): a folder per area, Other, and New identity.
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { archiveArea } from '../../domain/areas'
import { dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import { useApp } from '../../store/store'

const NOW = new Date(2026, 11, 8, 10)

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: dayKey(NOW, 4),
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const data = () => useApp.getState().data

let container: HTMLElement
async function openIdentity() {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'Identity' }))
  await settled()
  return user
}

const folders = () => within(document.querySelector<HTMLElement>('.layer .folders')!).getAllByRole('button')
const folder = (name: string) => folders().find((f) => f.querySelector('b')?.textContent === name)!

test('one folder per area with identities, then New identity', async () => {
  await openIdentity()
  expect(folders().map((f) => f.querySelector('b')!.textContent)).toEqual(['Study', 'Coding', 'Gym', 'Friends', 'New identity'])
  const study = folder('Study')
  expect(study).toHaveTextContent('2 identities')
  expect(study).toHaveTextContent('Focused Student · Calm Learner')
  expect(study.querySelectorAll('.pp.pic')).toHaveLength(2)
  expect(folder('Gym')).toHaveTextContent('1 identity')
  const first = data().identities.find((i) => i.name === 'Focused Student')!
  expect(study).toHaveAttribute('data-nav', `identity:${first.id}`)
})

test('other group: an archived area’s identities move to Other, last', async () => {
  useApp.setState((s) => ({ data: archiveArea(s.data, s.data.areas.find((a) => a.name === 'Gym')!.id) }))
  await openIdentity()
  expect(folders().map((f) => f.querySelector('b')!.textContent)).toEqual(['Study', 'Coding', 'Friends', 'Other', 'New identity'])
  expect(folder('Other')).toHaveTextContent('Strong Body')
})

test('new identity appears in its area folder with an empty month', async () => {
  const user = await openIdentity()
  await user.click(folder('New identity'))
  const sheet = screen.getByRole('dialog', { name: 'New identity' })
  await user.type(within(sheet).getByLabelText('Identity name'), 'Lifter')
  await user.type(within(sheet).getByLabelText('I am…'), 'I am someone who lifts')
  await user.click(within(sheet).getByRole('button', { name: 'Gym' }))
  await user.click(within(sheet).getByRole('button', { name: 'Create' }))
  const made = data().identities.at(-1)!
  expect(made).toMatchObject({ name: 'Lifter', iam: 'I am someone who lifts', areaId: data().areas.find((a) => a.name === 'Gym')!.id })
  expect(data().checkins[made.id]).toBeUndefined()
  expect(folder('Gym')).toHaveTextContent('Strong Body · Lifter')
  expect(useApp.getState().ui.toasts.map((t) => t.text)).toContain('Identity added')
})

test('Create needs a name and an area', async () => {
  const user = await openIdentity()
  const n = data().identities.length
  await user.click(folder('New identity'))
  const sheet = screen.getByRole('dialog', { name: 'New identity' })
  await user.click(within(sheet).getByRole('button', { name: 'Create' }))
  expect(data().identities).toHaveLength(n)
  // The first area is picked by default, so a name is enough.
  await user.type(within(sheet).getByLabelText('Identity name'), 'Reader')
  await user.click(within(sheet).getByRole('button', { name: 'Create' }))
  expect(data().identities.at(-1)!.areaId).toBe(data().areas[0]!.id)
})

test('New folder makes a new area with the identity in it, and says it shows in To-do', async () => {
  const user = await openIdentity()
  const areas = data().areas.length
  await user.click(folder('New identity'))
  const sheet = screen.getByRole('dialog', { name: 'New identity' })
  await user.type(within(sheet).getByLabelText('Identity name'), 'Swimmer')
  await user.click(within(sheet).getByRole('button', { name: '+ New folder' }))
  expect(within(sheet).getByText('It also shows in To-do.')).toBeInTheDocument()
  const create = within(sheet).getByRole('button', { name: 'Create' })
  expect(create).toBeDisabled()
  await user.type(within(sheet).getByLabelText('Folder name'), 'Swimming')
  await user.click(create)
  expect(data().areas).toHaveLength(areas + 1)
  const swim = data().areas.at(-1)!
  expect(swim).toMatchObject({ name: 'Swimming', archived: false })
  expect(data().identities.at(-1)).toMatchObject({ name: 'Swimmer', areaId: swim.id })
  expect(folders().map((f) => f.querySelector('b')!.textContent)).toContain('Swimming')
})

test('a new folder named like a live area reuses that area', async () => {
  const user = await openIdentity()
  const areas = data().areas.length
  await user.click(folder('New identity'))
  const sheet = screen.getByRole('dialog', { name: 'New identity' })
  await user.type(within(sheet).getByLabelText('Identity name'), 'Night Owl')
  await user.click(within(sheet).getByRole('button', { name: '+ New folder' }))
  await user.type(within(sheet).getByLabelText('Folder name'), ' study ')
  await user.click(within(sheet).getByRole('button', { name: 'Create' }))
  expect(data().areas).toHaveLength(areas)
  expect(data().identities.at(-1)!.areaId).toBe(data().areas.find((a) => a.name === 'Study')!.id)
})

test('with every area archived, New identity starts on New folder', async () => {
  useApp.setState((s) => ({ data: s.data.areas.reduce((d, a) => archiveArea(d, a.id), s.data) }))
  const user = await openIdentity()
  await user.click(folder('New identity'))
  const sheet = screen.getByRole('dialog', { name: 'New identity' })
  expect(within(sheet).getByRole('button', { name: '+ New folder' })).toHaveAttribute('aria-pressed', 'true')
  await user.type(within(sheet).getByLabelText('Identity name'), 'Swimmer')
  await user.type(within(sheet).getByLabelText('Folder name'), 'Swimming')
  await user.click(within(sheet).getByRole('button', { name: 'Create' }))
  expect(data().identities.at(-1)!.areaId).toBe(data().areas.at(-1)!.id)
})

test('no axe violations', async () => {
  await openIdentity()
  expect(await axe(container)).toHaveNoViolations()
})
