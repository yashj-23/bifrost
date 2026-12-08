// New or edit folder: a name and a colour. Editing adds Delete, which asks once, then pops back with an Undo toast.
import { useState, type FormEvent } from 'react'
import { addFolder, editFolder, removeFolderWithUndo } from '../../domain/overview'
import { LIMITS } from '../../domain/limits'
import { nextColor } from '../../domain/palette'
import type { AppState, Folder } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'
import { Swatches } from '../../ui/Swatches'

export type FolderSheetProps = { open: boolean; onClose: () => void } & ({ folder: Folder } | { section: Folder['section'] })

export function FolderSheet(props: FolderSheetProps) {
  const fresh = useApp((s) => nextColor(s.data))
  const editing = 'folder' in props
  return (
    <Sheet open={props.open} onClose={props.onClose} title={editing ? 'Edit folder' : 'New folder'} accent={editing ? props.folder.color : fresh}>
      {props.open && <FolderForm {...props} />}
    </Sheet>
  )
}

function FolderForm(props: FolderSheetProps) {
  const folder = 'folder' in props ? props.folder : null
  const [name, setName] = useState(folder?.name ?? '')
  const [color, setColor] = useState(() => folder?.color ?? nextColor(useApp.getState().data))
  const [confirming, setConfirming] = useState(false)

  function submit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) return
    const { act, toast } = useApp.getState()
    if (folder) act((s) => editFolder(s, folder.id, { name, color }))
    else if ('section' in props) {
      const section = props.section
      act((s) => addFolder(s, section, name, color))
      toast('Folder added')
    }
    props.onClose()
  }

  function remove() {
    if (!folder) return
    const { act, toast } = useApp.getState()
    let undo: (later: AppState) => AppState = (s) => s
    act((s) => {
      const r = removeFolderWithUndo(s, folder.id)
      undo = r.undo
      return r.state
    }, 'important')
    props.onClose()
    pop()
    toast('Folder deleted', { label: 'Undo', run: () => act((s) => undo(s)) })
  }

  return (
    <form onSubmit={submit}>
      <label className="lab" htmlFor="fs-name">
        Name
      </label>
      <input id="fs-name" className="in" aria-label="Folder name" maxLength={LIMITS.name} placeholder="e.g. Ideas" value={name} onChange={(e) => setName(e.target.value)} />
      <h4>Colour</h4>
      <Swatches value={color} onPick={setColor} />
      {folder && (
        <div className="menu" style={{ marginTop: 14 }}>
          <button type="button" className="danger" onClick={confirming ? remove : () => setConfirming(true)}>
            {confirming ? `Delete ${folder.name} and its cards?` : 'Delete folder'}
          </button>
        </div>
      )}
      <div className="row2">
        <button type="button" className="ghost" onClick={props.onClose}>
          Cancel
        </button>
        <button className="solid">{folder ? 'Save' : 'Create'}</button>
      </div>
    </form>
  )
}
