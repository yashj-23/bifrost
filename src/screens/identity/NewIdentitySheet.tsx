// New identity: a name, an "I am…" sentence, its area and a colour (the first free one). Toasts "Identity added".
import { useState, type FormEvent } from 'react'
import { createIdentity } from '../../domain/identities'
import { LIMITS } from '../../domain/limits'
import { nextColor } from '../../domain/palette'
import type { Id } from '../../domain/types'
import { useApp } from '../../store/store'
import { Chip } from '../../ui/Chip'
import { Sheet } from '../../ui/Sheet'
import { Swatches } from '../../ui/Swatches'

export function NewIdentitySheet({ open, onClose }: { open: boolean; onClose: () => void }) {
  const accent = useApp((s) => nextColor(s.data))
  return (
    <Sheet open={open} onClose={onClose} title="New identity" accent={accent}>
      {open && <NewIdentityForm onClose={onClose} />}
    </Sheet>
  )
}

function NewIdentityForm({ onClose }: { onClose: () => void }) {
  const all = useApp((s) => s.data.areas)
  const areas = all.filter((a) => !a.archived)
  const [name, setName] = useState('')
  const [iam, setIam] = useState('')
  const [areaId, setAreaId] = useState<Id | null>(() => areas[0]?.id ?? null)
  const [color, setColor] = useState(() => nextColor(useApp.getState().data))

  function submit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim() || !areaId) return
    const { act, toast } = useApp.getState()
    act((s) => createIdentity(s, { name, iam, areaId, color }, new Date()), 'important')
    toast('Identity added')
    onClose()
  }

  return (
    <form onSubmit={submit}>
      <label className="lab" htmlFor="ni-name">
        Name
      </label>
      <input id="ni-name" className="in" aria-label="Identity name" maxLength={LIMITS.name} placeholder="e.g. Strong Body" value={name} onChange={(e) => setName(e.target.value)} />
      <label className="lab" htmlFor="ni-iam">
        I am…
      </label>
      <textarea id="ni-iam" className="in" aria-label="I am…" maxLength={LIMITS.iam} rows={2} placeholder="I am someone who…" value={iam} onChange={(e) => setIam(e.target.value)} />
      <h4>Area</h4>
      {areas.length === 0 && <p className="lab">Add an area first, in To-do.</p>}
      <div className="chips" role="group" aria-label="Area">
        {areas.map((a) => (
          <Chip key={a.id} pressed={a.id === areaId} onClick={() => setAreaId(a.id)}>
            {a.name}
          </Chip>
        ))}
      </div>
      <h4>Colour</h4>
      <Swatches value={color} onPick={setColor} />
      <div className="row2">
        <button type="button" className="ghost" onClick={onClose}>
          Cancel
        </button>
        <button className="solid" disabled={!areaId}>
          Create
        </button>
      </div>
    </form>
  )
}
