import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { act, useState } from 'react'
import { axe } from 'vitest-axe'
import { closeTopSheet, Sheet } from './Sheet'

function Harness() {
  const [open, setOpen] = useState(false)
  return (
    <>
      <button type="button" onClick={() => setOpen(true)}>Open edit</button>
      <Sheet open={open} onClose={() => setOpen(false)} title="Edit" accent="#3B82F6">
        <button type="button">First</button>
        <button type="button">Last</button>
      </Sheet>
    </>
  )
}

test('Sheet traps focus and returns it', async () => {
  const user = userEvent.setup()
  render(<Harness />)
  const opener = screen.getByRole('button', { name: 'Open edit' })
  await user.click(opener)
  const dialog = screen.getByRole('dialog', { name: 'Edit' })
  expect(dialog).toContainElement(document.activeElement as HTMLElement)

  const first = screen.getByRole('button', { name: 'First' })
  const last = screen.getByRole('button', { name: 'Last' })
  first.focus()
  await user.tab()
  expect(last).toHaveFocus()
  await user.tab()
  expect(first).toHaveFocus()
  await user.tab({ shift: true })
  expect(last).toHaveFocus()

  await user.keyboard('{Escape}')
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  expect(opener).toHaveFocus()
})

test('closeTopSheet closes the open sheet (the back button path)', async () => {
  const user = userEvent.setup()
  render(<Harness />)
  expect(closeTopSheet()).toBe(false)
  await user.click(screen.getByRole('button', { name: 'Open edit' }))
  let closed = false
  act(() => {
    closed = closeTopSheet()
  })
  expect(closed).toBe(true)
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
})

test('Sheet has no axe violations', async () => {
  const user = userEvent.setup()
  render(<Harness />)
  await user.click(screen.getByRole('button', { name: 'Open edit' }))
  expect(await axe(document.body)).toHaveNoViolations()
})
