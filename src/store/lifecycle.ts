// App lifecycle (TECH-DESIGN §4.3, §5): flush on pause or when the page is hidden, and check the
// day key on resume and every minute while visible. A new day runs onNewDay once.
import { dayKey } from '../domain/dates'
import type { DayKey } from '../domain/types'
import type { Platform } from '../platform/types'
import type { Saver } from './saver'
import { useApp } from './store'

export const DAY_CHECK_MS = 60_000

export function startLifecycle(
  p: Platform,
  saver: Saver,
  now: () => Date,
  onNewDay?: (day: DayKey, at: Date) => void,
): () => void {
  let stopped = false
  let timer: ReturnType<typeof setInterval> | undefined

  function checkDay(): void {
    if (stopped) return
    const at = now()
    const { data, today, setToday } = useApp.getState()
    const d = dayKey(at, data.settings.dayStartHour)
    if (d === today) return
    setToday(d)
    onNewDay?.(d, at)
  }

  function startTimer(): void {
    if (timer === undefined) timer = setInterval(checkDay, DAY_CHECK_MS)
  }
  function stopTimer(): void {
    clearInterval(timer)
    timer = undefined
  }

  function onVisibility(): void {
    if (stopped) return
    if (document.visibilityState === 'hidden') {
      stopTimer()
      void saver.flush()
    } else {
      checkDay()
      startTimer()
    }
  }

  // The Platform listeners can't be removed, so they check `stopped`.
  p.lifecycle.onPause(() => {
    if (!stopped) void saver.flush()
  })
  p.lifecycle.onResume(checkDay)
  document.addEventListener('visibilitychange', onVisibility)
  if (document.visibilityState !== 'hidden') startTimer()

  return () => {
    stopped = true
    stopTimer()
    document.removeEventListener('visibilitychange', onVisibility)
  }
}
