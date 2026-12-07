// Pinch out = up one level (prototype pinch()): two fingers scale the view between 0.7 and 1; let go below 0.88
// and it closes, otherwise it springs back. A trackpad pinch arrives as ctrl+wheel and closes below 0.9.
import { useEffect, useRef, type RefObject } from 'react'
import { EASE } from './zoom'

const MIN = 0.7
const CLOSE_BELOW = 0.88
const WHEEL_CLOSE_BELOW = 0.9
const WHEEL_SETTLE_MS = 160
const SPRING_MS = 300

type Pt = { clientX: number; clientY: number }
const dist = (t: ArrayLike<Pt>) => Math.hypot(t[0]!.clientX - t[1]!.clientX, t[0]!.clientY - t[1]!.clientY)
const clamp = (s: number) => Math.max(MIN, Math.min(1, s))

export function usePinch(ref: RefObject<HTMLElement | null>, onClose: () => void): void {
  const close = useRef(onClose)
  useEffect(() => {
    close.current = onClose
  }, [onClose])

  useEffect(() => {
    const el = ref.current
    if (!el) return
    let p0 = 0
    let scale = 1
    let wz = 1
    let wt: ReturnType<typeof setTimeout> | undefined

    const start = (e: TouchEvent) => {
      if (e.touches.length === 2) {
        p0 = dist(e.touches)
        scale = 1
      }
    }
    const move = (e: TouchEvent) => {
      if (e.touches.length !== 2 || !p0) return
      e.preventDefault()
      scale = clamp(dist(e.touches) / p0)
      el.style.transform = `scale(${scale})`
    }
    const end = (e: TouchEvent) => {
      if (!p0 || e.touches.length) return
      p0 = 0
      if (scale < CLOSE_BELOW) {
        close.current()
        return
      }
      if (scale < 1 && typeof el.animate === 'function') {
        el.animate([{ transform: `scale(${scale})` }, { transform: 'none' }], { duration: SPRING_MS, easing: EASE })
      }
      el.style.transform = ''
      scale = 1
    }
    const wheel = (e: WheelEvent) => {
      if (!e.ctrlKey) return
      e.preventDefault()
      wz = Math.min(1, wz - e.deltaY * 0.01)
      el.style.transform = `scale(${Math.max(MIN, wz)})`
      clearTimeout(wt)
      wt = setTimeout(() => {
        if (wz < WHEEL_CLOSE_BELOW) close.current()
        else el.style.transform = ''
        wz = 1
      }, WHEEL_SETTLE_MS)
    }

    el.addEventListener('touchstart', start, { passive: true })
    el.addEventListener('touchmove', move, { passive: false })
    el.addEventListener('touchend', end)
    el.addEventListener('touchcancel', end)
    el.addEventListener('wheel', wheel, { passive: false })
    return () => {
      clearTimeout(wt)
      el.removeEventListener('touchstart', start)
      el.removeEventListener('touchmove', move)
      el.removeEventListener('touchend', end)
      el.removeEventListener('touchcancel', end)
      el.removeEventListener('wheel', wheel)
    }
  }, [ref])
}
