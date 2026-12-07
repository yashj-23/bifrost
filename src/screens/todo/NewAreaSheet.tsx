// New area: a name and a colour (the first free one by default). Pushes nothing; toasts "Area added".
import { useState, type FormEvent } from 'react'
import { addArea } from '../../domain/areas'
import { LIMITS } from '../../domain/limits'
import { nextColor } from '../../domain/palette'
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'
import { Swatches } from '../../ui/Swatches'

export function NewAreaSheet({ open, onClose }: { open: boolean; onClose: () => void }) {
  const accent = useApp((s) => nextColor(s.data))
  return (
    <Sheet open={open} onClose={onClose} title="New area" accent={accent}>
      {open && <NewAreaForm onClose={onClose} />}
    </Sheet>
  )
}

function NewAreaForm({ onClose }: { onClose: () => void }) {
  const [name, setName] = useState('')
  const [color, setColor] = useState(() => nextColor(useApp.getState().data))

  function submit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) return
    const { act, toast } = useApp.getState()
    act((s) => addArea(s, name, color, new Date()))
    toast('Area added')
    onClose()
  }

  return (
    <form onSubmit={submit}>
      <label className="lab" htmlFor="na-name">
        Name
      </label>
      <input id="na-name" className="in" aria-label="Area name" maxLength={LIMITS.name} placeholder="e.g. Music" value={name} onChange={(e) => setName(e.target.value)} />
      <h4>Colour</h4>
      <Swatches value={color} onPick={setColor} />
      <div className="row2">
        <button type="button" className="ghost" onClick={onClose}>
          Cancel
        </button>
        <button className="solid">Create</button>
      </div>
    </form>
  )
}
