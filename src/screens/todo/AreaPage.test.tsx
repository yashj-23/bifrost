// Slice B Task 7: the area page (level 3).
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'vitest-axe'
import App from '../../App'
import { nextStep } from '../../domain/areas'
import { addDays, dayKey } from '../../domain/dates'
import { createSeed } from '../../domain/seed'
import type { AppState } from '../../domain/types'
import { useApp } from '../../store/store'
import { DONE_TOAST } from './AreaPage'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = dayKey(NOW, 4)

beforeEach(() => {
  useApp.setState((s) => ({
    data: createSeed(NOW),
    today: TODAY,
    ui: { ...s.ui, stack: [], moving: false, sheet: null, toasts: [], ritualOpen: false },
  }))
})

const data = () => useApp.getState().data
const study = () => data().areas.find((a) => a.name === 'Study')!
const next = (s: AppState = data(), day = TODAY) => nextStep(s, study().id, day)
const toasts = () => useApp.getState().ui.toasts.map((t) => t.text)
const settled = () => waitFor(() => expect(useApp.getState().ui.moving).toBe(false))
const page = () => document.querySelectorAll<HTMLElement>('.layer')[1]!

let container: HTMLElement
async function openStudy() {
  const user = userEvent.setup()
  container = render(<App />).container
  await user.click(screen.getByRole('button', { name: 'To-do' }))
  await settled()
  await user.click(document.querySelector<HTMLElement>(`[data-nav="area:${study().id}"]`)!)
  await settled()
  return user
}

async function hold(btn: HTMLElement) {
  fireEvent.keyDown(btn, { key: ' ' })
  await waitFor(() => expect(toasts()).toContain(DONE_TOAST), { timeout: 2000 })
  fireEvent.keyUp(btn, { key: ' ' })
}

test('hold marks next done, shows the toast, and NEXT slides to the following step', async () => {
  await openStudy()
  const first = next()!
  expect(within(page()).getByText(first.text, { selector: '.next b' })).toBeInTheDocument()
  await hold(within(page()).getByRole('button', { name: 'Hold to mark done' }))
  expect(data().steps.find((x) => x.id === first.id)!.doneOn).toBe(TODAY)
  expect(page().querySelector('.next b')).toHaveTextContent(next()!.text)
  expect(next()!.id).not.toBe(first.id)
})

test('tap a today row toggles it', async () => {
  const user = await openStudy()
  const row = within(page()).getByRole('button', { name: next()!.text, pressed: false })
  const id = next()!.id
  await user.click(row)
  expect(data().steps.find((x) => x.id === id)!.doneOn).toBe(TODAY)
  await user.click(within(page()).getByRole('button', { name: data().steps.find((x) => x.id === id)!.text, pressed: true }))
  expect(data().steps.find((x) => x.id === id)!.doneOn).toBeNull()
})

test('later unfolds', async () => {
  const user = await openStudy()
  const later = within(page()).getByRole('button', { name: /^Later · \d+ more$/ })
  expect(later).toHaveAttribute('aria-expanded', 'false')
  expect(within(page()).queryByRole('button', { name: 'Chapter 2 reading' })).not.toBeInTheDocument()
  await user.click(later)
  expect(later).toHaveAttribute('aria-expanded', 'true')
  expect(within(page()).getByRole('button', { name: 'Chapter 2 reading' })).toBeInTheDocument()
})

test("too big sheet: pick 'Just open it' → becomes NEXT", async () => {
  const user = await openStudy()
  const big = next()!
  await user.click(within(page()).getByRole('button', { name: /Too big\? Make it smaller/ }))
  const sheet = screen.getByRole('dialog', { name: 'Too big? Make it smaller' })
  expect(within(sheet).getByText("What's a 2-minute version?")).toBeInTheDocument()
  await user.click(within(sheet).getByRole('button', { name: 'Just open it' }))
  expect(next()!.text).toBe('Just open it')
  expect(data().steps.filter((x) => x.areaId === study().id && x.doneOn === null).sort((a, b) => a.order - b.order)[1]!.id).toBe(big.id)
})

test('too big custom text', async () => {
  const user = await openStudy()
  await user.click(within(page()).getByRole('button', { name: /Too big\? Make it smaller/ }))
  const sheet = screen.getByRole('dialog', { name: 'Too big? Make it smaller' })
  await user.type(within(sheet).getByLabelText('Smaller step'), 'Open the PDF{Enter}')
  expect(next()!.text).toBe('Open the PDF')
})

test('leave a note: not NEXT now, toast shown; tomorrow it is NEXT with the tag', async () => {
  const user = await openStudy()
  const before = next()!.id
  await user.type(within(page()).getByLabelText('Next step for later'), 'Redo question 4{Enter}')
  expect(toasts()).toContain('Saved for tomorrow')
  expect(next()!.id).toBe(before)
  const tomorrow = addDays(TODAY, 1)
  expect(next(data(), tomorrow)!.text).toBe('Redo question 4')
  act(() => useApp.getState().setToday(tomorrow))
  expect(page().querySelector('.next b')).toHaveTextContent('Redo question 4')
  expect(within(page()).getByRole('button', { name: /from past you\s*Redo question 4/ })).toBeInTheDocument()
})

test('add a step at the end', async () => {
  const user = await openStudy()
  await user.type(within(page()).getByLabelText('New step'), 'Past paper 2022{Enter}')
  expect(data().steps.filter((x) => x.areaId === study().id).sort((a, b) => a.order - b.order).at(-1)!.text).toBe('Past paper 2022')
})

test('delete a step via the long-press menu → Undo restores it; Edit renames', async () => {
  const user = await openStudy()
  const target = next()!
  fireEvent.contextMenu(within(page()).getByRole('button', { name: target.text, pressed: false }))
  const sheet = screen.getByRole('dialog', { name: 'Step' })
  await user.click(within(sheet).getByRole('button', { name: 'Delete' }))
  expect(data().steps.some((x) => x.id === target.id)).toBe(false)
  const toast = useApp.getState().ui.toasts.find((t) => t.text === 'Step deleted')!
  act(() => toast.action!.run())
  expect(data().steps.some((x) => x.id === target.id)).toBe(true)

  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Step' })).not.toBeInTheDocument())
  fireEvent.contextMenu(within(page()).getByRole('button', { name: target.text, pressed: false }))
  await user.click(within(screen.getByRole('dialog', { name: 'Step' })).getByRole('button', { name: 'Edit' }))
  const input = screen.getByLabelText('Edit step')
  await user.clear(input)
  await user.type(input, 'Open chapter one{Enter}')
  expect(data().steps.find((x) => x.id === target.id)!.text).toBe('Open chapter one')
})

test('deleting the last step does not pop up the keyboard (only a new, empty area focuses the field)', async () => {
  useApp.setState((s) => ({ data: { ...s.data, steps: s.data.steps.filter((x) => x.areaId !== study().id).concat({ id: 'only', areaId: study().id, text: 'Only step', order: 0, doneOn: null }) } }))
  const user = await openStudy()
  fireEvent.contextMenu(within(page()).getByRole('button', { name: 'Only step' }))
  await user.click(within(screen.getByRole('dialog', { name: 'Step' })).getByRole('button', { name: 'Delete' }))
  await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Step' })).not.toBeInTheDocument())
  await new Promise((r) => setTimeout(r, 50))
  expect(page().querySelector('.next b')).toHaveTextContent('Write your first step below')
  expect(within(page()).getByLabelText('New step')).not.toHaveFocus()
})

test('all done: "All done for today" and no hold button', async () => {
  useApp.setState((s) => ({ data: { ...s.data, steps: s.data.steps.map((x) => (x.areaId === study().id ? { ...x, doneOn: TODAY } : x)) } }))
  await openStudy()
  expect(page().querySelector('.next b')).toHaveTextContent('All done for today')
  expect(within(page()).queryByRole('button', { name: 'Hold to mark done' })).not.toBeInTheDocument()
  expect(within(page()).queryByRole('button', { name: /^Later/ })).not.toBeInTheDocument()
})

test('no axe violations', async () => {
  await openStudy()
  expect(await axe(container)).toHaveNoViolations()
})
