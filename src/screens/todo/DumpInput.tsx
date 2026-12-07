// The brain dump's input: "What's on your mind?" in the colour of the chosen type, and the type chips.
import { useState } from 'react'
import { addDump, TYPES } from '../../domain/dump'
import { LIMITS } from '../../domain/limits'
import type { DumpItem } from '../../domain/types'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { Field } from '../../ui/Field'

type DumpType = DumpItem['type']

export function DumpInput({ onAdded }: { onAdded?: () => void }) {
  const [text, setText] = useState('')
  const [type, setType] = useState<DumpType>('Task')
  const feedback = useFeedback()

  function add() {
    if (!text.trim()) return
    useApp.getState().act((s) => addDump(s, text, type, new Date()))
    setText('')
    feedback.play('on')
    onAdded?.()
  }

  return (
    <div className="dumpin" style={cssVars({ '--a': TYPES[type] })}>
      <Field value={text} onChange={setText} max={LIMITS.line} placeholder="What's on your mind?" ariaLabel="Brain dump" onSubmit={add} />
      <div className="pins" style={{ marginTop: 10 }}>
        {(Object.keys(TYPES) as DumpType[]).map((t) => (
          <button
            key={t}
            type="button"
            className="pin"
            style={cssVars({ '--a': TYPES[t] })}
            aria-pressed={t === type}
            onClick={() => {
              setType(t)
              feedback.play('tap')
            }}
          >
            {t}
          </button>
        ))}
      </div>
    </div>
  )
}
