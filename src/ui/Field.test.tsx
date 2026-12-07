import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { axe } from 'vitest-axe'
import { useApp } from '../store/store'
import { Field } from './Field'
import { Toast } from './Toast'

function Harness({ initial = '', max = 100 }: { initial?: string; max?: number }) {
  const [v, setV] = useState(initial)
  return (
    <>
      <Field value={v} onChange={setV} max={max} placeholder="Write a new card…" ariaLabel="New card" />
      <Toast />
    </>
  )
}

beforeEach(() => useApp.setState((s) => ({ ui: { ...s.ui, toasts: [] } })))

test('Field shows a counter only near the limit', () => {
  const { rerender } = render(<Harness key="a" initial={'a'.repeat(79)} />)
  expect(screen.queryByText('79/100')).not.toBeInTheDocument()
  rerender(<Harness key="b" initial={'a'.repeat(81)} />)
  expect(screen.getByText('81/100')).toBeInTheDocument()
})

test('Field cuts paste at limit by grapheme count', async () => {
  const user = userEvent.setup()
  render(<Harness />)
  const input = screen.getByRole('textbox', { name: 'New card' })
  await user.click(input)
  await user.paste('👍🏽'.repeat(150))
  const value = (input as HTMLInputElement).value
  expect([...new Intl.Segmenter(undefined, { granularity: 'grapheme' }).segment(value)]).toHaveLength(100)
  expect(value).toBe('👍🏽'.repeat(100))
  expect(screen.getByText('Cut to 100 characters')).toBeInTheDocument()
})

test('Field queues one cut toast while typing past the limit', async () => {
  const user = userEvent.setup()
  render(<Harness initial={'a'.repeat(100)} />)
  await user.type(screen.getByRole('textbox', { name: 'New card' }), 'bcdef')
  const texts = useApp.getState().ui.toasts.map((t) => t.text)
  expect(texts.filter((t) => t === 'Cut to 100 characters')).toHaveLength(1)
})

test('Field submits on Enter', async () => {
  const user = userEvent.setup()
  const onSubmit = vi.fn()
  function S() {
    const [v, setV] = useState('')
    return <Field value={v} onChange={setV} max={100} placeholder="Write a note…" ariaLabel="New note" onSubmit={onSubmit} />
  }
  render(<S />)
  await user.type(screen.getByRole('textbox', { name: 'New note' }), 'Hi{Enter}')
  expect(onSubmit).toHaveBeenCalledTimes(1)
})

test('Field has no axe violations', async () => {
  const { container } = render(<Harness initial={'a'.repeat(90)} />)
  expect(await axe(container)).toHaveNoViolations()
})
