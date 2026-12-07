// Hold to confirm (prototype hold()): 650 ms, starts feedback.hold(); release, leave or cancel stops it.
import { useCallback, useEffect, useRef, useState } from 'react'
import { useFeedback } from './feedbackContext'

export interface Hold {
  onPointerDown: () => void
  onPointerUp: () => void
  onPointerLeave: () => void
  onPointerCancel: () => void
  holding: boolean
}

export function useHold(onDone: () => void, ms = 650): Hold {
  const feedback = useFeedback()
  const [holding, setHolding] = useState(false)
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null)
  const cancelFeedback = useRef<(() => void) | null>(null)
  const done = useRef(onDone)
  useEffect(() => {
    done.current = onDone
  }, [onDone])

  const stop = useCallback(() => {
    if (timer.current !== null) clearTimeout(timer.current)
    timer.current = null
    cancelFeedback.current?.()
    cancelFeedback.current = null
    setHolding(false)
  }, [])

  const start = useCallback(() => {
    if (timer.current !== null) return
    setHolding(true)
    cancelFeedback.current = feedback.hold()
    timer.current = setTimeout(() => {
      stop()
      done.current()
    }, ms)
  }, [feedback, ms, stop])

  useEffect(() => stop, [stop])

  return { onPointerDown: start, onPointerUp: stop, onPointerLeave: stop, onPointerCancel: stop, holding }
}
