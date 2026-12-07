// The prototype's .field input row. Limits count characters as the user sees them (TECH-DESIGN §3.4):
// a counter shows in the last 20, and typed or pasted text over the limit is cut, with a toast.
import { useId, type ChangeEvent, type FormEvent } from 'react'
import { clampText, graphemeCount } from '../domain/limits'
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
}

export function Field({ value, onChange, max, placeholder, ariaLabel, onSubmit, submitLabel = 'Add' }: FieldProps) {
  const counterId = useId()
  const count = graphemeCount(value)
  const showCounter = count > max - COUNTER_FROM

  function change(e: ChangeEvent<HTMLInputElement>) {
    const { text, cut } = clampText(e.target.value, max)
    if (cut) {
      // One cut toast at a time: a toast per extra keystroke would pile up and hold back later toasts (Undo).
      const { toast, ui } = useApp.getState()
      const text = `Cut to ${max} characters`
      if (!ui.toasts.some((t) => t.text === text)) toast(text)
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
      />
      {showCounter && (
        <span className="cnt" id={counterId}>
          {count}/{max}
        </span>
      )}
      {onSubmit && (
        <button type="submit" aria-label={submitLabel}>
          <Icon name="plus" />
        </button>
      )}
    </form>
  )
}
