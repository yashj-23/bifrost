// Play cards: a folder's cards (and its sub-folders', depth first) one at a time, full screen. Next / swipe left
// moves on, swipe right goes back; Close or Android back ends it. The list is fixed when it opens.
import { useRef, useState } from 'react'
import { treeCards } from '../../domain/folders'
import type { Id } from '../../domain/types'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import './player.css'

const SWIPE_PX = 50
const MAX_DOTS = 12

export function Player({ folderId }: { folderId: Id }) {
  const folder = useApp((s) => s.data.folders.find((f) => f.id === folderId))
  const setUi = useApp((s) => s.setUi)
  const feedback = useFeedback()
  const [cards] = useState(() => treeCards(useApp.getState().data, folderId))
  const [i, setI] = useState(0)
  const [back, setBack] = useState(false)
  const downX = useRef<number | null>(null)

  const close = () => {
    feedback.play('close')
    setUi({ playing: null })
  }
  const card = cards[i]
  if (!folder || !card) return null
  const last = i === cards.length - 1

  function go(d: 1 | -1) {
    const n = i + d
    if (n < 0) return
    if (n >= cards.length) {
      feedback.play('done')
      setUi({ playing: null })
      return
    }
    feedback.play('tap')
    setBack(d < 0)
    setI(n)
  }

  return (
    <div
      className="player"
      role="dialog"
      aria-modal="true"
      aria-labelledby="pl-h"
      style={cssVars({ '--a': folder.color })}
      onPointerDown={(e) => (downX.current = e.clientX)}
      onPointerUp={(e) => {
        const dx = downX.current === null ? 0 : e.clientX - downX.current
        downX.current = null
        if (dx <= -SWIPE_PX) go(1)
        else if (dx >= SWIPE_PX) go(-1)
      }}
    >
      <small>
        {i + 1} of {cards.length}
      </small>
      <h2 id="pl-h">{folder.name}</h2>
      <div className="pc">
        <p key={card.id} className={back ? 'back' : undefined}>
          {card.text}
        </p>
      </div>
      {cards.length <= MAX_DOTS && (
        <div className="dots" aria-hidden="true">
          {cards.map((c, n) => (
            <i key={c.id} className={n === i ? 'on' : undefined} />
          ))}
        </div>
      )}
      <div className="row2" style={{ marginTop: cards.length <= MAX_DOTS ? 0 : 14 }}>
        <button type="button" className="ghost" onClick={close}>
          Close
        </button>
        <button type="button" className="solid" onClick={() => go(1)}>
          {last ? 'Done' : 'Next'}
        </button>
      </div>
    </div>
  )
}
