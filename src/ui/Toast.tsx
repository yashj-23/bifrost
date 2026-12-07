// The one toast (prototype toast()): the oldest queued store toast shows for 1.7 s, or 5 s with an action (Undo).
import { useEffect } from 'react'
import { useApp } from '../store/store'
import './Toast.css'

const SHOW_MS = 1700
const ACTION_MS = 5000

export function Toast() {
  const current = useApp((s) => s.ui.toasts[0])
  const setUi = useApp((s) => s.setUi)

  useEffect(() => {
    if (!current) return
    const t = setTimeout(() => {
      const { toasts } = useApp.getState().ui
      setUi({ toasts: toasts.filter((x) => x.id !== current.id) })
    }, current.action ? ACTION_MS : SHOW_MS)
    return () => clearTimeout(t)
  }, [current, setUi])

  return (
    <div className={`toast glass${current ? ' on' : ''}`} role="status" aria-live="polite">
      {current?.text}
      {current?.action && (
        <button type="button" className="tact" onClick={() => {
          current.action!.run()
          const { toasts } = useApp.getState().ui
          setUi({ toasts: toasts.filter((x) => x.id !== current.id) })
        }}>
          {current.action.label}
        </button>
      )}
    </div>
  )
}
