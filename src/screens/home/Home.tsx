// Home, level 1 (APP-GUIDE §4, prototype renderHome): the date and the centred title, then 5 page-cards and
// the + button (rendered by App beside the stack, so it does not scroll with Home). The cards only preview; tapping one zooms into its section. Streak numbers stay 0 until plan 03
// wires the streak maths (no fake history, TECH-DESIGN §3.2).
import { useLayoutEffect, useRef } from 'react'
import type { AppState, DayKey, Identity, Ticks } from '../../domain/types'
import { homeDayN, identityDays, streakStats } from '../../domain/streaks'
import { prepare, push } from '../../nav/Stack'
import { navKey, type L2 } from '../../nav/routes'
import { useHomeTodo } from '../../store/selectors'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { DotGrid } from '../../ui/DotGrid'
import { PageCard } from '../../ui/PageCard'
import { PhotoRing } from '../../ui/PhotoRing'
import { entrance, intro } from './opening'

/** The intro plays once per app start (opening.ts). In dev StrictMode the first run is cancelled, so dev shows the entrance. */
let opened = false
const WEEKDAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
const NO_TICKS: Ticks = [false, false, false, false]

/** "Sunday, 6 December" for a day key. */
export function dateLine(day: DayKey): string {
  const [y, m, d] = day.split('-').map(Number) as [number, number, number]
  return `${WEEKDAYS[new Date(y, m - 1, d).getDay()]}, ${d} ${MONTHS[m - 1]}`
}

function homeIdentities(data: AppState): Identity[] {
  return data.identities
    .filter((i) => i.onHome && !i.archived)
    .sort((a, b) => a.order - b.order)
    .slice(0, 4)
}

/** The Identity card's row: the Home identities first, then every other live one (the row swipes past 4). */
function rowIdentities(data: AppState): Identity[] {
  const home = homeIdentities(data)
  const rest = data.identities.filter((i) => !i.archived && !home.includes(i)).sort((a, b) => a.order - b.order)
  return [...home, ...rest]
}

/** The first Playbook card (folder order, then card order). */
function playbookCards(data: AppState) {
  const folders = data.folders.filter((f) => f.section === 'playbook').sort((a, b) => a.order - b.order)
  return folders.flatMap((f) => data.cards.filter((c) => c.folderId === f.id).sort((a, b) => a.order - b.order))
}

const mainLine = (text: string) => text.split('\n')[0] ?? ''

function open(route: L2) {
  return (from: HTMLElement) => push(route, from)
}

/** PageCard props that open `route`: the zoom on tap, the pre-render on pointerdown, the data-nav to come back to. */
function opens(route: L2) {
  return { go: open(route), nav: navKey(route), onPrepare: () => prepare(route) }
}

export function Home() {
  const data = useApp((s) => s.data)
  const today = useApp((s) => s.today)
  const root = useRef<HTMLDivElement>(null)

  // The intro the first time after the app starts, the short entrance after that (opening.ts).
  useLayoutEffect(() => {
    const el = root.current
    if (!el || typeof el.animate !== 'function') return
    if (typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches) return
    const anims = opened ? entrance(el) : intro(el)
    opened = true
    return () => anims.forEach((a) => a.cancel())
  }, [])

  const todo = useHomeTodo()
  const ids = homeIdentities(data)
  const row = rowIdentities(data)
  const firstCard = playbookCards(data)[0]

  return (
    <div ref={root} className="home">
      <div className="top">
        <small>{dateLine(today)}</small>
        <h2 className="brand">
          <span>Bifrost</span>
        </h2>
      </div>
      <div className="stack">
        <PageCard {...opens({ s: 'overview' })} glow="#CBD5E1" glow2="#8B9CFF" title="Overview" className="ovc">
          <span className="ovt">Overview</span>
          <span className="ovd" aria-hidden="true">
            {ids.map((i) => (
              <i key={i.id} style={cssVars({ '--c': i.color })} />
            ))}
          </span>
        </PageCard>
        <PageCard {...opens({ s: 'identity' })} glow="#7C5CFF" glow2="#E05CFF" title="Identity">
          <span className="ct">Identity</span>
          <span className={`idrow swipe${row.length > 4 ? ' more' : ''}`}>
            {row.map((i) => (
              <PhotoRing key={i.id} ticks={data.checkins[i.id]?.[today] ?? NO_TICKS} color={i.color} photoId={i.photoId} width={7} />
            ))}
          </span>
          <span className="dayb">
            Day <b className="num">{homeDayN(data, today)}</b>
          </span>
        </PageCard>
        <PageCard {...opens({ s: 'todo' })} glow="#3B82F6" glow2="#22D3EE" title="To-do" style={{ minHeight: 200 }}>
          <span className="ct">To-do</span>
          {todo.area && (
            <span className="lab" style={{ marginTop: 12 }}>
              {todo.area.name} · next
            </span>
          )}
          <b className="nx" style={todo.area ? undefined : { marginTop: 12 }}>
            {todo.line}
          </b>
          <span className={`areas swipe${todo.boxes.length > 4 ? ' more' : ''}`}>
            {todo.boxes.map(({ area: a, done, total }) => (
              <span key={a.id} style={cssVars({ '--c': a.color, '--p': `${total ? Math.round((done / total) * 100) : 0}%` })}>
                <b>{a.name}</b>
                {done}/{total}
                <i />
              </span>
            ))}
          </span>
        </PageCard>
        <PageCard {...opens({ s: 'streaks' })} glow="#F59E0B" glow2="#F43F5E" title="Streaks" style={{ minHeight: 176 }}>
          <span className="ct">Streaks</span>
          <span className="mgr">
            {ids.map((i) => (
              <DotGrid key={i.id} className="mg" days={identityDays(data, i.id, today, 28)} color={i.color} min={data.settings.streakMinTicks} />
            ))}
          </span>
          <span className="cm">{ids[0] ? streakStats(identityDays(data, ids[0].id, today, 35), data.settings.streakMinTicks, today).counted : 0} of last 35 days</span>
        </PageCard>
        <PageCard {...opens({ s: 'playbook' })} glow="#14B8A6" glow2="#84CC16" title="Playbook" style={{ minHeight: 150 }}>
          <span className="ct">Playbook</span>
          <span className="rl">Today&apos;s reminder</span>
          <b className="rm">{firstCard ? mainLine(firstCard.text) : 'Add your first card'}</b>
        </PageCard>
      </div>
    </div>
  )
}
