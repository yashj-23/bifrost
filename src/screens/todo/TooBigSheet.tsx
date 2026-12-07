// "Too big? Make it smaller": pick a quick 2-minute version or write one; it becomes NEXT.
import { useState } from 'react'
import { LIMITS } from '../../domain/limits'
import { Field } from '../../ui/Field'
import { Sheet } from '../../ui/Sheet'

export const QUICK = ['Just open it', 'Do the first line only', 'Set a 5-minute timer', 'Read it once, slowly']

export interface TooBigSheetProps {
  open: boolean
  color: string
  onClose: () => void
  onPick: (text: string) => void
}

export function TooBigSheet({ open, color, onClose, onPick }: TooBigSheetProps) {
  return (
    <Sheet open={open} onClose={onClose} title="Too big? Make it smaller" accent={color}>
      {open && <TooBigForm onPick={onPick} />}
    </Sheet>
  )
}

function TooBigForm({ onPick }: { onPick: (text: string) => void }) {
  const [text, setText] = useState('')
  return (
    <>
      <p>What's a 2-minute version?</p>
      <div className="pins">
        {QUICK.map((q) => (
          <button key={q} type="button" className="pin to" onClick={() => onPick(q)}>
            {q}
          </button>
        ))}
      </div>
      <h4>Or write your own</h4>
      <Field value={text} onChange={setText} max={LIMITS.line} placeholder="A tiny first step" ariaLabel="Smaller step" submitLabel="Use this" onSubmit={() => text.trim() && onPick(text)} />
    </>
  )
}
