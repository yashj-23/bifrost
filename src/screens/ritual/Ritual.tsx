// The morning ritual (plan 04, cut down on 2026-12-08): opened from Home's Morning button, never by itself.
// 1 Who you are today (the Home identities' "I am" lines) · 2 Remember (today's Playbook cards; left out when there
// are none) · 3 Your first move (the Home To-do card's NEXT) → Start. Skip, or Android back, just closes it.
import { useMemo, useState } from 'react'
import { todaysCards } from '../../domain/playbook'
import { finishRitual } from '../../domain/ritual'
import { useHomeTodo } from '../../store/selectors'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import '../cards/cards.css'
import './ritual.css'

type StepKey = 'who' | 'remember' | 'move'

export function Ritual() {
  const identities = useApp((s) => s.data.identities)
  const today = useApp((s) => s.today)
  const setUi = useApp((s) => s.setUi)
  const todo = useHomeTodo()
  const feedback = useFeedback()
  const [i, setI] = useState(0)

  const who = useMemo(() => identities.filter((x) => x.onHome && !x.archived).sort((a, b) => a.order - b.order), [identities])
  // Fixed when the ritual opens, so a card edited elsewhere can't shift the steps under the user.
  const [cards] = useState(() => todaysCards(useApp.getState().data, today))
  const steps: StepKey[] = cards.length ? ['who', 'remember', 'move'] : ['who', 'move']
  const step = steps[i]!
  const last = i === steps.length - 1

  function close() {
    feedback.play('close')
    setUi({ ritualOpen: false })
  }

  function next() {
    if (!last) {
      feedback.play('tap')
      setI(i + 1)
      return
    }
    const { act, toast } = useApp.getState()
    act((s, t) => finishRitual(s, t))
    feedback.play('done')
    setUi({ ritualOpen: false })
    toast('Go.')
  }

  return (
    <div className="ritual" role="dialog" aria-modal="true" aria-labelledby="rt-h">
      <div key={step} className="st">
        <small>Morning · {i + 1} of {steps.length}</small>
        {step === 'who' && (
          <>
            <h2 id="rt-h">Who you are today</h2>
            {who.length ? (
              who.map((x) => (
                <p key={x.id} className="iam" style={cssVars({ '--c': x.color })}>
                  {x.iam}
                </p>
              ))
            ) : (
              <p className="iam" style={cssVars({ '--c': '#7C5CFF' })}>
                Add an identity to see it here each morning.
              </p>
            )}
          </>
        )}
        {step === 'remember' && (
          <>
            <h2 id="rt-h">Remember</h2>
            {cards.map((c) => (
              <p key={c.id} className="rule">
                {c.text}
              </p>
            ))}
          </>
        )}
        {step === 'move' && (
          <>
            <h2 id="rt-h">Your first move</h2>
            <p className="move" style={cssVars({ '--c': todo.area?.color ?? '#3B82F6' })}>
              {todo.area && <em>{todo.area.name}</em>}
              {todo.line}
            </p>
          </>
        )}
      </div>
      <div className="dots" aria-hidden="true">
        {steps.map((s, n) => (
          <i key={s} className={n === i ? 'on' : undefined} />
        ))}
      </div>
      <div className="row2">
        <button type="button" className="ghost" onClick={close}>
          Skip
        </button>
        <button type="button" className="solid" style={cssVars({ '--a': '#7C5CFF' })} onClick={next}>
          {last ? 'Start' : 'Next'}
        </button>
      </div>
    </div>
  )
}
