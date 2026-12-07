// New identity: a name, an "I am…" sentence, its folder (an area, or a new one, which also shows in To-do) and a
// colour (the first free one). Toasts "Identity added".
import { useState, type FormEvent } from 'react'
import { addArea } from '../../domain/areas'
import { createIdentity } from '../../domain/identities'
import { LIMITS } from '../../domain/limits'
import { nextColor } from '../../domain/palette'
import type { AppState, Id } from '../../domain/types'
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
  /** An area's id, or 'new' for a new folder (picked when there are no areas). */
  const [areaId, setAreaId] = useState<Id | 'new'>(() => areas[0]?.id ?? 'new')
  const [folder, setFolder] = useState('')
  const [color, setColor] = useState(() => nextColor(useApp.getState().data))
  const ready = areaId !== 'new' || folder.trim() !== ''

  function submit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim() || !ready) return
    const { act, toast } = useApp.getState()
    act((s) => {
      const now = new Date()
      const [s2, area] = areaId === 'new' ? folderArea(s, folder, color, now) : [s, areaId]
      return createIdentity(s2, { name, iam, areaId: area, color }, now)
    }, 'important')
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
      <h4>Folder</h4>
      <div className="chips" role="group" aria-label="Folder">
        {areas.map((a) => (
          <Chip key={a.id} pressed={a.id === areaId} onClick={() => setAreaId(a.id)}>
            {a.name}
          </Chip>
        ))}
        <Chip pressed={areaId === 'new'} onClick={() => setAreaId('new')}>
          + New folder
        </Chip>
      </div>
      {areaId === 'new' && (
        <>
          <input className="in" aria-label="Folder name" maxLength={LIMITS.name} placeholder="e.g. Swimming" value={folder} onChange={(e) => setFolder(e.target.value)} />
          <p className="lab">It also shows in To-do.</p>
        </>
      )}
      <h4>Colour</h4>
      <Swatches value={color} onPick={setColor} />
      <div className="row2">
        <button type="button" className="ghost" onClick={onClose}>
          Cancel
        </button>
        <button className="solid" disabled={!ready}>
          Create
        </button>
      </div>
    </form>
  )
}

/** The live area named `name` (any case), or a new one: the new folder shows in To-do too. */
function folderArea(s: AppState, name: string, color: string, now: Date): [AppState, Id] {
  const key = name.trim().toLowerCase()
  const same = s.areas.find((a) => !a.archived && a.name.toLowerCase() === key)
  if (same) return [s, same.id]
  const s2 = addArea(s, name, color, now)
  return [s2, s2.areas.at(-1)!.id]
}
