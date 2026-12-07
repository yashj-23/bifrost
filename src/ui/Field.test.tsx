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

test('Field cut keeps the text after the caret', async () => {
  const user = userEvent.setup()
  render(<Harness initial={'a'.repeat(90)} />)
  const input = screen.getByRole('textbox', { name: 'New card' }) as HTMLInputElement
  await user.click(input)
  input.setSelectionRange(10, 10)
  await user.paste('b'.repeat(20))
  expect(input.value).toBe('a'.repeat(10) + 'b'.repeat(10) + 'a'.repeat(80))
  expect(input.value.endsWith('a'.repeat(80))).toBe(true)
  expect(input.value.split('').filter((c) => c === 'b')).toHaveLength(10)
  expect(input.selectionStart).toBe(20)
  expect(screen.getByText('Cut to 100 characters')).toBeInTheDocument()
})

test('Field typing in the middle at the limit keeps the existing text', async () => {
  const user = userEvent.setup()
  const initial = 'x'.repeat(50) + 'y'.repeat(50)
  render(<Harness initial={initial} />)
  const input = screen.getByRole('textbox', { name: 'New card' }) as HTMLInputElement
  await user.click(input)
  input.setSelectionRange(50, 50)
  await user.keyboard('zzz')
  expect(input.value).toBe(initial)
  expect(input.selectionStart).toBe(50)
})

test('Field cut replaces a selection with as much of the paste as fits', async () => {
  const user = userEvent.setup()
  render(<Harness initial={'a'.repeat(95) + 'c'.repeat(5)} />)
  const input = screen.getByRole('textbox', { name: 'New card' }) as HTMLInputElement
  await user.click(input)
  input.setSelectionRange(90, 95)
  await user.paste('b'.repeat(20))
  expect(input.value).toBe('a'.repeat(90) + 'b'.repeat(5) + 'c'.repeat(5))
  expect(input.selectionStart).toBe(95)
})

test('Field never splits an emoji when a paste replaces a selection over the limit', async () => {
  const user = userEvent.setup()
  render(<Harness initial={'ab😀'} max={3} />)
  const input = screen.getByRole('textbox', { name: 'New card' }) as HTMLInputElement
  await user.click(input)
  input.setSelectionRange(2, 4)
  await user.paste('😁😂')
  expect(input.value).toBe('ab😁')
  // No lone surrogate halves left in the value.
  expect(input.value).not.toMatch(/[\uD800-\uDBFF](?![\uDC00-\uDFFF])|(?<![\uD800-\uDBFF])[\uDC00-\uDFFF]/)
})

test('Field never splits a ZWJ emoji cluster', async () => {
  const user = userEvent.setup()
  const family = '👨‍👩‍👧'
  render(<Harness initial={'ab' + family} max={3} />)
  const input = screen.getByRole('textbox', { name: 'New card' }) as HTMLInputElement
  await user.click(input)
  input.setSelectionRange(2, 2 + family.length)
  await user.paste('👨‍👩‍👦👍')
  expect(input.value).toBe('ab👨‍👩‍👦')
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
