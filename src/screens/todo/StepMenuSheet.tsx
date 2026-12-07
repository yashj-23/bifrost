// A step's long-press menu: Edit (in place) or Delete (with Undo).
import { useState } from 'react'
import { LIMITS } from '../../domain/limits'
import { Field } from '../../ui/Field'
import { Sheet } from '../../ui/Sheet'

export interface StepMenuSheetProps {
  text: string | null
  color: string
  onClose: () => void
  onEdit: (text: string) => void
  onDelete: () => void
}

export function StepMenuSheet({ text, color, onClose, onEdit, onDelete }: StepMenuSheetProps) {
  return (
    <Sheet open={text !== null} onClose={onClose} title="Step" accent={color}>
      {text !== null && <StepMenu text={text} onEdit={onEdit} onDelete={onDelete} />}
    </Sheet>
  )
}

function StepMenu({ text, onEdit, onDelete }: { text: string; onEdit: (t: string) => void; onDelete: () => void }) {
  const [editing, setEditing] = useState(false)
  const [value, setValue] = useState(text)
  if (editing) return <Field value={value} onChange={setValue} max={LIMITS.line} placeholder="Step" ariaLabel="Edit step" submitLabel="Save" submitIcon="arrow" onSubmit={() => onEdit(value)} />
  return (
    <div className="menu">
      <button type="button" onClick={() => setEditing(true)}>
        Edit
      </button>
      <button type="button" className="danger" onClick={onDelete}>
        Delete
      </button>
    </div>
  )
}
