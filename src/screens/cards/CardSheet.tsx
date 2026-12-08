// A card's sheet: edit its text, or delete it (with Undo). No pins, no identity links (Slice D scope cuts).
import { useState, type FormEvent } from 'react'
import { LIMITS } from '../../domain/limits'
import type { Card } from '../../domain/types'
import { Sheet } from '../../ui/Sheet'

export interface CardSheetProps {
  card: Card | null
  color: string
  onClose: () => void
  onSave: (text: string) => void
  onDelete: () => void
}

export function CardSheet({ card, color, onClose, onSave, onDelete }: CardSheetProps) {
  return (
    <Sheet open={card !== null} onClose={onClose} title="Card" accent={color}>
      {card && <CardForm key={card.id} text={card.text} onClose={onClose} onSave={onSave} onDelete={onDelete} />}
    </Sheet>
  )
}

function CardForm({ text, onClose, onSave, onDelete }: { text: string; onClose: () => void; onSave: (t: string) => void; onDelete: () => void }) {
  const [value, setValue] = useState(text)
  function submit(e: FormEvent) {
    e.preventDefault()
    onSave(value)
  }
  return (
    <form onSubmit={submit}>
      <textarea aria-label="Card text" rows={4} maxLength={LIMITS.card} value={value} onChange={(e) => setValue(e.target.value)} />
      <div className="menu" style={{ marginTop: 14 }}>
        <button type="button" className="danger" onClick={onDelete}>
          Delete card
        </button>
      </div>
      <div className="row2">
        <button type="button" className="ghost" onClick={onClose}>
          Cancel
        </button>
        <button className="solid">Save</button>
      </div>
    </form>
  )
}
