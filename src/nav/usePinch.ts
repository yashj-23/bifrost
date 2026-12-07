// Pinch out = up one level (prototype pinch()): two fingers scale the view between 0.7 and 1; let go below 0.88
// and it closes, otherwise it springs back. A trackpad pinch arrives as ctrl+wheel and closes below 0.9.
// v0.2.1 (Yash: "more seamless"): with `live`, the page shrinks toward its own card (origin), its corners round
// (.pinching) and onProgress(q) lets the layer underneath come back as the fingers close (q: 0 open .. 1 at 0.7).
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

export interface PinchLive {
  /** The point the page shrinks toward, in the view's own box (its card's centre). */
  origin: () => { x: number; y: number } | null
  onProgress: (q: number) => void
  /** Released above the close line: the page springs back, so the layer underneath goes back under cover. */
  onSpringBack: () => void
}

export function usePinch(ref: RefObject<HTMLElement | null>, onClose: () => void, live?: PinchLive): void {
  const close = useRef(onClose)
  const hooks = useRef(live)
  useEffect(() => {
    close.current = onClose
    hooks.current = live
  }, [onClose, live])

  useEffect(() => {
    const el = ref.current
    if (!el) return
    let p0 = 0
    let scale = 1
    let wz = 1
    let wt: ReturnType<typeof setTimeout> | undefined

    /** False when the stack cannot take a pinch now (live hooks give no origin, e.g. mid-zoom): the gesture is
     * then ignored, because a close would be dropped and the page left half-shrunk. */
    const begin = (): boolean => {
      if (!hooks.current) return true
      const o = hooks.current.origin()
      if (!o) return false
      el.style.transformOrigin = `${o.x}px ${o.y}px`
      el.classList.add('pinching')
      return true
    }
    const follow = (s: number) => {
      el.style.transform = `scale(${s})`
      hooks.current?.onProgress(Math.min(1, (1 - s) / (1 - MIN)))
    }
    const springBack = (from: number) => {
      hooks.current?.onSpringBack()
      const a = from < 1 && typeof el.animate === 'function' ? el.animate([{ transform: `scale(${from})` }, { transform: 'none' }], { duration: SPRING_MS, easing: EASE }) : null
      el.style.transform = ''
      const off = () => {
        el.classList.remove('pinching')
        el.style.transformOrigin = ''
      }
      if (a) void a.finished.then(off, off)
      else off()
    }
    const start = (e: TouchEvent) => {
      if (e.touches.length === 2) {
        p0 = begin() ? dist(e.touches) : 0
        scale = 1
      }
    }
    const move = (e: TouchEvent) => {
      if (e.touches.length !== 2 || !p0) return
      e.preventDefault()
      scale = clamp(dist(e.touches) / p0)
      follow(scale)
    }
    const end = (e: TouchEvent) => {
      if (!p0 || e.touches.length) return
      p0 = 0
      if (scale < CLOSE_BELOW) {
        close.current()
        return
      }
      springBack(scale)
      scale = 1
    }
    const wheel = (e: WheelEvent) => {
      if (!e.ctrlKey) return
      e.preventDefault()
      if (wz === 1 && !begin()) return
      wz = Math.min(1, wz - e.deltaY * 0.01)
      follow(Math.max(MIN, wz))
      clearTimeout(wt)
      wt = setTimeout(() => {
        if (wz < WHEEL_CLOSE_BELOW) close.current()
        else springBack(Math.max(MIN, wz))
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
