// Edit area (from the pen on the area page): name, colour, keywords for Sort it's suggestions, and Archive.
import { useState, type FormEvent } from 'react'
import { archiveArea, editArea } from '../../domain/areas'
import { LIMITS } from '../../domain/limits'
import type { Area } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'
import { Swatches } from '../../ui/Swatches'

export function EditAreaSheet({ area, open, onClose }: { area: Area; open: boolean; onClose: () => void }) {
  return (
    <Sheet open={open} onClose={onClose} title="Edit area" accent={area.color}>
      {open && <EditAreaForm area={area} onClose={onClose} />}
    </Sheet>
  )
}

function EditAreaForm({ area, onClose }: { area: Area; onClose: () => void }) {
  const [name, setName] = useState(area.name)
  const [color, setColor] = useState(area.color)
  const [keywords, setKeywords] = useState(area.keywords.join(', '))
  const [confirming, setConfirming] = useState(false)
  const act = useApp((s) => s.act)

  function submit(e: FormEvent) {
    e.preventDefault()
    act((s) => editArea(s, area.id, { name, color, keywords: keywords.split(',') }))
    onClose()
  }

  function archive() {
    act((s) => archiveArea(s, area.id), 'important')
    onClose()
    pop()
  }

  return (
    <form onSubmit={submit}>
      <label className="lab" htmlFor="ea-name">
        Name
      </label>
      <input id="ea-name" className="in" aria-label="Area name" maxLength={LIMITS.name} value={name} onChange={(e) => setName(e.target.value)} />
      <h4>Colour</h4>
      <Swatches value={color} onPick={setColor} />
      <label className="lab" htmlFor="ea-kw">
        Keywords for Sort it, separated by commas
      </label>
      <input id="ea-kw" className="in" aria-label="Keywords" placeholder="e.g. exam, chapter" value={keywords} onChange={(e) => setKeywords(e.target.value)} />
      <div className="menu" style={{ marginTop: 14 }}>
        {confirming ? (
          <button type="button" className="danger" onClick={archive}>
            Archive {area.name}? Its steps are kept.
          </button>
        ) : (
          <button type="button" className="danger" onClick={() => setConfirming(true)}>
            Archive area
          </button>
        )}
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
