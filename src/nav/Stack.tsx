// The layer stack (TECH-DESIGN §6): Home, then at most a section (L2), then a page (L3); folders nest deeper. push() zooms a page
// out of the tapped card, pop() zooms it back into the same card (found again by data-nav) and bounces it.
// While anything moves, taps on push/pop are ignored and the moving layers carry `.moving` (no blur).
import { memo, useEffect, useLayoutEffect, useMemo, useRef, useSyncExternalStore, type ReactNode } from 'react'
import type { Feedback } from '../feedback/feedback'
import { silentFeedback } from '../feedback/silent'
import { useApp } from '../store/store'
import { useFeedback } from '../ui/feedbackContext'
import { isL2, navKey, type L3, type Route, type Stack as StackT } from './routes'
import { usePinch, type PinchLive } from './usePinch'
import { bounce, settled, underAt, zoomIn, zoomOut } from './zoom'
import './Stack.css'

const DEFAULT_ACCENT = '#3B82F6'

/** The card a layer came out of, per level (index 0 = the card on Home that opened level 1). */
type Source = { el: HTMLElement; key: string }

/** Module state shared by push/pop/prepare and the one mounted <Stack>. */
const nav = {
  sources: [] as Source[],
  /** A push waiting for its layer to be in the DOM (the Stack's layout effect runs the zoom). */
  pending: null as null | { from: HTMLElement; rect: DOMRect; accent: string; accent2: string },
  prepared: null as Route | null,
  /** views[0] = Home's view; layers[n] = the layer at level n. */
  views: [] as (HTMLElement | null)[],
  layers: [] as (HTMLElement | null)[],
  feedback: silentFeedback as Feedback,
}

const listeners = new Set<() => void>()
function setPrepared(r: Route | null): void {
  nav.prepared = r
  listeners.forEach((l) => l())
}
const subscribe = (l: () => void) => {
  listeners.add(l)
  return () => {
    listeners.delete(l)
  }
}
const getPrepared = () => nav.prepared

/** Can `route` go on top of a stack of this length? L2 only on Home, L3 on an L2; a folder also on another page. */
function fits(route: Route, length: number): boolean {
  if (isL2(route)) return length === 0
  return length === 1 || (length >= 2 && route.p === 'folder')
}

function attrValue(s: string): string {
  return s.replace(/["\\]/g, '\\$&')
}

/** The source card, found again by data-nav if it was re-rendered; else the element it was. */
function refind(src: Source, under: HTMLElement | null): HTMLElement {
  const found = under?.querySelector<HTMLElement>(`[data-nav="${attrValue(src.key)}"]`)
  return found ?? src.el
}

/** Opens `route` out of the card `from`. Ignored while moving; a wrong level throws in dev and is ignored in prod. */
export function push(route: Route, from: Element): void {
  const { ui, setUi } = useApp.getState()
  if (ui.moving) return
  if (!fits(route, ui.stack.length)) {
    if (import.meta.env.DEV) throw new Error(`push: ${navKey(route)} cannot go on a stack of ${ui.stack.length}`)
    return
  }
  const el = from as HTMLElement
  nav.sources[ui.stack.length] = { el, key: navKey(route) }
  const cs = getComputedStyle(el)
  nav.pending = { from: el, rect: el.getBoundingClientRect(), accent: cs.getPropertyValue('--a').trim(), accent2: cs.getPropertyValue('--b').trim() }
  setUi({ stack: [...ui.stack, route] as StackT, moving: true })
  if (nav.prepared) setPrepared(null)
  nav.feedback.play('open')
}

/**
 * Swaps the level-3 page for another without a zoom, so the depth stays 3 (identity chips, the area hero's
 * identity line). Back still zooms into the card that opened the first page.
 */
export function replace(route: L3): void {
  const { ui, setUi } = useApp.getState()
  if (ui.moving || ui.stack.length !== 2) return
  setUi({ stack: [ui.stack[0], route] as StackT })
  nav.feedback.play('tap')
}

/** Closes the top layer back into its card. Ignored while moving or at Home. */
export function pop(): void {
  const { ui, setUi } = useApp.getState()
  if (ui.moving || ui.stack.length === 0) return
  const level = ui.stack.length
  const layer = nav.layers[level]
  const under = nav.views[level - 1] ?? null
  const src = nav.sources[level - 1]
  setUi({ moving: true })
  nav.feedback.play('close')
  // A card that is no longer on screen (its area was archived) measures as 0×0 at the top-left: close without a zoom.
  const found = src ? refind(src, under) : null
  const card = found?.isConnected ? found : null
  // v0.8: the card stays visible; the page shrinks into it and fades, showing it again.
  if (!card && under) release(under)
  const anims = layer && under && card ? zoomOut(card, layer, under) : []
  void settled(anims).then(() => {
    const now = useApp.getState()
    useApp.getState().setUi({ stack: now.ui.stack.slice(0, level - 1) as StackT, moving: false })
    nav.sources.length = level - 1
    if (!src) return
    bounce(refind(src, nav.views[level - 1] ?? null))
  })
}

/** Lets the layer underneath out of its covered (shrunk, dimmed) state at once. */
function release(under: HTMLElement): void {
  under.getAnimations?.().forEach((a) => a.cancel())
  under.style.transform = ''
  under.style.opacity = ''
}

/** On pointerdown: renders `route` into a hidden, laid-out layer so the tap only has to animate. */
export function prepare(route: Route): void {
  const { ui } = useApp.getState()
  if (ui.moving || !fits(route, ui.stack.length)) return
  if (nav.prepared && navKey(nav.prepared) === navKey(route)) return
  setPrepared(route)
}

/** A page, rendered again only when its route changes: a push or a landing re-renders the Stack, and the page was
 * already built on pointerdown (M13: re-rendering it on the tap cost 80+ ms of script, docs/perf/m13.md). */
const Page = memo(
  function Page({ route, render }: { route: Route; render: (route: Route) => ReactNode }) {
    return render(route)
  },
  (a, b) => a.render === b.render && JSON.stringify(a.route) === JSON.stringify(b.route),
)

export interface StackProps {
  home: ReactNode
  render: (route: Route) => ReactNode
}

export function Stack({ home, render }: StackProps) {
  const stack = useApp((s) => s.ui.stack)
  const moving = useApp((s) => s.ui.moving)
  const setUi = useApp((s) => s.setUi)
  const prepared = useSyncExternalStore(subscribe, getPrepared, getPrepared)
  const feedback = useFeedback()

  useEffect(() => {
    nav.feedback = feedback
  }, [feedback])

  useEffect(
    () => () => {
      nav.sources = []
      nav.pending = null
      nav.views = []
      nav.layers = []
      nav.feedback = silentFeedback
      setPrepared(null)
    },
    [],
  )

  // A push has rendered its layer: theme it with the card's colour, hide the card, zoom.
  useLayoutEffect(() => {
    const p = nav.pending
    if (!p) return
    nav.pending = null
    const level = stack.length
    const layer = nav.layers[level]
    const under = nav.views[level - 1]
    if (layer) {
      layer.style.setProperty('--a', p.accent || DEFAULT_ACCENT)
      layer.style.setProperty('--b', p.accent2 || p.accent || DEFAULT_ACCENT)
    }
    // v0.8: the card stays put under the page that grows out of it (no ghost covers its place any more).
    const anims = layer && under ? zoomIn(p.rect, layer, under) : []
    void settled(anims).then(() => setUi({ moving: false }))
  }, [stack, setUi])

  const level = stack.length
  const isMoving = (n: number) => moving && (n === level || n === level - 1)
  const preparedLevel = level + 1
  // One keyed list, so the pre-rendered layer becomes the pushed one without being rebuilt.
  const layers = stack.map((route, i) => (
    <Layer key={`${i + 1}:${navKey(route)}`} level={i + 1} covered={i + 1 < level} deep={i + 1 < level - 1} moving={isMoving(i + 1)}>
      <Page route={route} render={render} />
    </Layer>
  ))
  if (prepared !== null && fits(prepared, level)) {
    layers.push(
      <Layer key={`${preparedLevel}:${navKey(prepared)}`} level={preparedLevel} hidden>
        <Page route={prepared} render={render} />
      </Layer>,
    )
  }

  return (
    <div className="zstack">
      <div
        key="home"
        ref={(el) => {
          nav.views[0] = el
        }}
        className={`view${isMoving(0) ? ' moving' : ''}${level >= 2 ? ' deep' : ''}`}
        inert={level > 0}
      >
        {home}
      </div>
      {layers}
    </div>
  )
}

interface LayerProps {
  level: number
  covered?: boolean
  /** Two or more levels under the top: fully hidden behind the opaque pages, so it costs no drawing. */
  deep?: boolean
  moving?: boolean
  /** The pre-rendered layer: laid out but invisible and out of the accessibility tree. */
  hidden?: boolean
  children: ReactNode
}

/** The live pinch for the layer at `level`: it shrinks toward the card it came out of, and the layer underneath
 * comes back as the fingers close. Ignored while something moves. */
function pinchFor(level: number): PinchLive {
  const under = () => nav.views[level - 1] ?? null
  return {
    origin() {
      const src = nav.sources[level - 1]
      const view = nav.views[level]
      if (!src || !view || useApp.getState().ui.moving) return null
      const r = refind(src, under()).getBoundingClientRect()
      const v = view.getBoundingClientRect()
      return { x: Math.round(r.left - v.left + r.width / 2), y: Math.round(r.top - v.top + r.height / 2) }
    },
    onProgress(q) {
      const u = under()
      if (u && !useApp.getState().ui.moving) underAt(u, q)
    },
    onSpringBack() {
      const u = under()
      if (u && !useApp.getState().ui.moving) underAt(u, 0)
    },
  }
}

function Layer({ level, covered = false, deep = false, moving = false, hidden = false, children }: LayerProps) {
  const view = useRef<HTMLDivElement>(null)
  const live = useMemo(() => pinchFor(level), [level])
  usePinch(view, pop, live)
  return (
    <div
      ref={(el) => {
        if (!hidden || el) nav.layers[level] = el
      }}
      className={`layer${moving ? ' moving' : ''}${hidden ? ' prep' : ''}${deep ? ' deep' : ''}`}
      aria-hidden={hidden || undefined}
      inert={hidden || covered}
    >
      <div
        ref={(el) => {
          view.current = el
          nav.views[level] = el
        }}
        className="view"
      >
        {children}
      </div>
    </div>
  )
}
