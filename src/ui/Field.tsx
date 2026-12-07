// The prototype's .field input row. Limits count characters as the user sees them (TECH-DESIGN §3.4):
// a counter shows in the last 20, and typed or pasted text over the limit is cut, with a toast.
import { useId, type ChangeEvent, type FormEvent, type Ref } from 'react'
import { clampText, graphemeCount, graphemeStartAtOrBefore } from '../domain/limits'
import { useApp } from '../store/store'
import { Icon } from './Icon'
import './Field.css'

const COUNTER_FROM = 20

export interface FieldProps {
  value: string
  onChange: (v: string) => void
  max: number
  placeholder: string
  ariaLabel: string
  /** When set, Enter submits and a round + button shows. */
  onSubmit?: () => void
  /** The submit button's name (prototype: "Add card", "Add note", "Save"…). */
  submitLabel?: string
  /** The submit button's icon (default plus; the leave-a-note field uses arrow). */
  submitIcon?: 'plus' | 'arrow'
  inputRef?: Ref<HTMLInputElement>
}

/**
 * Over the limit, cut only what was just inserted: the text before and after it is the user's own and stays whole.
 * prev = before + replaced + after, next = before + inserted + after, with the caret at the end of `inserted`.
 */
function cutInserted(prev: string, next: string, caretEnd: number | null, max: number) {
  if (graphemeCount(next) <= max) return { text: next, cut: false, caret: caretEnd ?? next.length }
  const end = caretEnd ?? next.length
  const after = next.slice(end)
  if (!prev.endsWith(after)) {
    // Not a plain insert at the caret (unexpected): fall back to cutting the end.
    const { text } = clampText(next, max)
    return { text, cut: true, caret: text.length }
  }
  let start = 0
  const startLimit = Math.min(end, prev.length - after.length)
  while (start < startLimit && prev[start] === next[start]) start++
  // The common prefix is found in UTF-16 units; step back to a whole character so an emoji is never split.
  start = graphemeStartAtOrBefore(next, start)
  const before = next.slice(0, start)
  const room = Math.max(0, max - graphemeCount(before + after))
  const inserted = clampText(next.slice(start, end), room).text
  const text = before + inserted + after
  if (graphemeCount(text) > max) {
    // The existing text was already over the limit (it is never cut on load): keep it as it was.
    return { text: prev, cut: true, caret: Math.min(start, prev.length) }
  }
  return { text, cut: true, caret: start + inserted.length }
}

export function Field({ value, onChange, max, placeholder, ariaLabel, onSubmit, submitLabel = 'Add', submitIcon = 'plus', inputRef }: FieldProps) {
  const counterId = useId()
  const count = graphemeCount(value)
  const showCounter = count > max - COUNTER_FROM

  function change(e: ChangeEvent<HTMLInputElement>) {
    const input = e.target
    const { text, cut, caret } = cutInserted(value, input.value, input.selectionEnd, max)
    if (cut) {
      // Write the cut text and caret straight to the input: React then finds the DOM already matching and leaves
      // the caret where the insert ended, even when the cut leaves the value unchanged (no re-render).
      input.value = text
      input.setSelectionRange(caret, caret)
      // One cut toast at a time: a toast per extra keystroke would pile up and hold back later toasts (Undo).
      const { toast, ui } = useApp.getState()
      const msg = `Cut to ${max} characters`
      if (!ui.toasts.some((t) => t.text === msg)) toast(msg)
    }
    onChange(text)
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    onSubmit?.()
  }

  return (
    <form className="field" onSubmit={submit}>
      <input
        value={value}
        onChange={change}
        placeholder={placeholder}
        aria-label={ariaLabel}
        aria-describedby={showCounter ? counterId : undefined}
        enterKeyHint={onSubmit ? 'done' : undefined}
        ref={inputRef}
      />
      {showCounter && (
        <span className="cnt" id={counterId}>
          {count}/{max}
        </span>
      )}
      {onSubmit && (
        <button type="submit" aria-label={submitLabel}>
          <Icon name={submitIcon} />
        </button>
      )}
    </form>
  )
}
