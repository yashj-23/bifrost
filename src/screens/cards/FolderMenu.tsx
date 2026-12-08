// A folder's long-press menu: make a folder inside it, play its cards one by one, or edit it.
import { useState } from 'react'
import { treeCards } from '../../domain/folders'
import type { Folder } from '../../domain/types'
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'
import { FolderSheet } from './FolderSheet'

type Step = 'menu' | 'new' | 'edit' | null

/** Shows the menu for `folder` while it is set; `onClose` clears it. */
export function FolderMenu({ folder, onClose }: { folder: Folder | null; onClose: () => void }) {
  const [step, setStep] = useState<Step>('menu')
  // `shown` stays set while the sheets slide away. Each time a folder is given (even the same one again), the menu
  // starts over.
  const [shown, setShown] = useState(folder)
  const [given, setGiven] = useState(folder)
  if (folder !== given) {
    setGiven(folder)
    if (folder) {
      setShown(folder)
      setStep('menu')
    }
  }
  const playable = useApp((s) => (shown ? treeCards(s.data, shown.id).length > 0 : false))
  const setUi = useApp((s) => s.setUi)
  const close = () => {
    setStep(null)
    onClose()
  }
  if (!shown) return null
  return (
    <>
      <Sheet open={folder !== null && step === 'menu'} onClose={close} title={shown.name} accent={shown.color}>
        <div className="menu">
          <button type="button" onClick={() => setStep('new')}>
            New folder inside
          </button>
          {playable && (
            <button
              type="button"
              onClick={() => {
                close()
                setUi({ playing: shown.id })
              }}
            >
              Play cards
            </button>
          )}
          {shown.kind === 'cards' && (
            <button type="button" onClick={() => setStep('edit')}>
              Edit folder
            </button>
          )}
        </div>
      </Sheet>
      <FolderSheet section={shown.section} parentId={shown.id} open={folder !== null && step === 'new'} onClose={close} />
      {shown.kind === 'cards' && <FolderSheet folder={shown} open={folder !== null && step === 'edit'} onClose={close} onDeleted={() => {}} />}
    </>
  )
}
