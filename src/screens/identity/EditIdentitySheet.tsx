// Edit identity (from "Thoughts, choices, behaviors · Edit"): name, "I am", the 5 lists a line per row, Show on Home
// and Archive. Nothing is saved until Save; Cancel discards the draft.
import { useState, type FormEvent } from 'react'
import { archiveIdentity, editIdentity, HOME_MAX, setOnHome } from '../../domain/identities'
import { LIMITS } from '../../domain/limits'
import type { Identity } from '../../domain/types'
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'

export type ListKey = keyof Identity['lists']
export const LISTS: [ListKey, string][] = [
  ['thought', 'Thought cues'],
  ['choice', 'Choices'],
  ['behavior', 'Behaviors'],
  ['feel', 'Feel instead'],
  ['drop', 'Old emotions to drop'],
]
export const HOME_FULL = `Home shows ${HOME_MAX}. Turn one off first.`

export function EditIdentitySheet({ identity, open, onClose }: { identity: Identity; open: boolean; onClose: () => void }) {
  return (
    <Sheet open={open} onClose={onClose} title="Edit identity" accent={identity.color}>
      {open && <EditIdentityForm identity={identity} onClose={onClose} />}
    </Sheet>
  )
}

function EditIdentityForm({ identity, onClose }: { identity: Identity; onClose: () => void }) {
  const [name, setName] = useState(identity.name)
  const [iam, setIam] = useState(identity.iam)
  const [lists, setLists] = useState(identity.lists)
  const [onHome, setHome] = useState(identity.onHome)
  const [confirming, setConfirming] = useState(false)
  const act = useApp((s) => s.act)
  const toast = useApp((s) => s.toast)

  const setLine = (k: ListKey, n: number, v: string) => setLists((l) => ({ ...l, [k]: l[k].map((x, i) => (i === n ? v : x)) }))
  const removeLine = (k: ListKey, n: number) => setLists((l) => ({ ...l, [k]: l[k].filter((_, i) => i !== n) }))
  const addLine = (k: ListKey) => setLists((l) => ({ ...l, [k]: [...l[k], ''] }))

  function toggleHome(on: boolean) {
    if (on && setOnHome(useApp.getState().data, identity.id, true).blocked) {
      toast(HOME_FULL)
      return
    }
    setHome(on)
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    act((s) => setOnHome(editIdentity(s, identity.id, { name, iam, lists }), identity.id, onHome).state, 'important')
    onClose()
  }

  function archive() {
    act((s) => archiveIdentity(s, identity.id), 'important')
    onClose()
    pop()
  }

  return (
    <form onSubmit={submit}>
      <label className="lab" htmlFor="ei-name">
        Name
      </label>
      <input id="ei-name" className="in" aria-label="Identity name" maxLength={LIMITS.name} value={name} onChange={(e) => setName(e.target.value)} />
      <label className="lab" htmlFor="ei-iam">
        I am…
      </label>
      <textarea id="ei-iam" className="in" aria-label="I am…" maxLength={LIMITS.iam} rows={2} value={iam} onChange={(e) => setIam(e.target.value)} />
      {LISTS.map(([k, heading]) => (
        <fieldset key={k} className="lines">
          <legend>{heading}</legend>
          {lists[k].map((line, n) => (
            <div key={n} className="line">
              <input className="in" aria-label={`${heading} ${n + 1}`} maxLength={LIMITS.line} value={line} onChange={(e) => setLine(k, n, e.target.value)} />
              <button type="button" className="x" aria-label={`Remove ${heading} ${n + 1}`} onClick={() => removeLine(k, n)}>
                ×
              </button>
            </div>
          ))}
          <button type="button" className="add" aria-label={`Add a line to ${heading}`} onClick={() => addLine(k)}>
            + Add a line
          </button>
        </fieldset>
      ))}
      <label className="snd">
        <input type="checkbox" role="switch" checked={onHome} onChange={(e) => toggleHome(e.currentTarget.checked)} /> Show on Home
      </label>
      <div className="menu" style={{ marginTop: 14 }}>
        {confirming ? (
          <button type="button" className="danger" onClick={archive}>
            Archive {identity.name}? Its streak is kept.
          </button>
        ) : (
          <button type="button" className="danger" onClick={() => setConfirming(true)}>
            Archive identity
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
