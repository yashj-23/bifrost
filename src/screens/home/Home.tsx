// Home, level 1 (APP-GUIDE §4, prototype renderHome): the date, the title and the menu, then 5 page-cards and
// the + button (rendered by App beside the stack, so it does not scroll with Home). The cards only preview; tapping one zooms into its section. Streak numbers stay 0 until plan 03
// wires the streak maths (no fake history, TECH-DESIGN §3.2).
import { useLayoutEffect, useRef } from 'react'
import type { AppState, Area, DayKey, Identity, Step, Ticks } from '../../domain/types'
import { prepare, push } from '../../nav/Stack'
import { navKey, type L2 } from '../../nav/routes'
import { useApp } from '../../store/store'
import { cssVars } from '../../ui/cssVars'
import { Icon } from '../../ui/Icon'
import { PageCard } from '../../ui/PageCard'

const E = 'cubic-bezier(.22,1,.36,1)'
const WEEKDAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
const NO_TICKS: Ticks = [false, false, false, false]

/** "Sunday, 6 December" for a day key. */
export function dateLine(day: DayKey): string {
  const [y, m, d] = day.split('-').map(Number) as [number, number, number]
  return `${WEEKDAYS[new Date(y, m - 1, d).getDay()]}, ${d} ${MONTHS[m - 1]}`
}

const isActive = (s: Step, today: DayKey) => !s.activeFrom || s.activeFrom <= today

/** Areas in priority order (unranked last), archived ones left out (TECH-DESIGN §8.1). */
function sortedAreas(data: AppState): Area[] {
  const rank = (id: string) => {
    const i = data.priorities.findIndex((p) => p.areaId === id)
    return i < 0 ? Infinity : i
  }
  return data.areas.filter((a) => !a.archived).sort((a, b) => rank(a.id) - rank(b.id))
}

/** NEXT = the open, active step with the lowest order; the prototype's nextOf() wording otherwise. */
function nextLine(area: Area, steps: Step[], today: DayKey): string {
  const mine = steps.filter((s) => s.areaId === area.id)
  const open = mine.filter((s) => s.doneOn === null && isActive(s, today)).sort((a, b) => a.order - b.order)
  if (open[0]) return open[0].text
  const shown = mine.some((s) => s.doneOn === today || s.doneOn === null)
  return shown ? 'All done for today' : 'Write your first step below'
}

/** Today's progress for an area box: steps done today out of today's list (open active steps up to 3 + done today). */
function progress(area: Area, steps: Step[], today: DayKey): { done: number; total: number } {
  const mine = steps.filter((s) => s.areaId === area.id)
  const done = mine.filter((s) => s.doneOn === today).length
  const open = mine.filter((s) => s.doneOn === null && isActive(s, today)).length
  return { done, total: done + Math.min(3, open) }
}

/** The To-do card's area: the first one picked in today's ritual, else priority #1, else the first area. */
function focusArea(data: AppState, areas: Area[], today: DayKey): Area | undefined {
  const byId = (id: string | undefined) => areas.find((a) => a.id === id)
  const picked = data.ritual.day === today ? byId(data.ritual.areaIds[0]) : undefined
  return picked ?? byId(data.priorities[0]?.areaId) ?? areas[0]
}

function homeIdentities(data: AppState): Identity[] {
  return data.identities
    .filter((i) => i.onHome && !i.archived)
    .sort((a, b) => a.order - b.order)
    .slice(0, 4)
}

/** The first Playbook card (folder order, then card order). */
function playbookCards(data: AppState) {
  const folders = data.folders.filter((f) => f.section === 'playbook').sort((a, b) => a.order - b.order)
  return folders.flatMap((f) => data.cards.filter((c) => c.folderId === f.id).sort((a, b) => a.order - b.order))
}

const mainLine = (text: string) => text.split('\n')[0] ?? ''

/** Today's 4 ticks as 4 arcs around the photo (prototype arcs()). */
function Arcs({ ticks, color, width }: { ticks: Ticks; color: string; width: number }) {
  const R = (x: number) => (x * Math.PI) / 180
  const r = 45
  return (
    <svg className="arc" viewBox="0 0 100 100" style={{ position: 'absolute', inset: 0, width: '100%', height: '100%' }} aria-hidden="true">
      {[0, 1, 2, 3].map((k) => {
        const a0 = -90 + k * 90 + 7
        const a1 = a0 + 76
        return (
          <path
            key={k}
            d={`M${50 + r * Math.cos(R(a0))} ${50 + r * Math.sin(R(a0))}A${r} ${r} 0 0 1 ${50 + r * Math.cos(R(a1))} ${50 + r * Math.sin(R(a1))}`}
            fill="none"
            stroke={ticks[k] ? color : '#ffffff1f'}
            strokeWidth={width}
            strokeLinecap="round"
          />
        )
      })}
    </svg>
  )
}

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
  const setUi = useApp((s) => s.setUi)
  const root = useRef<HTMLDivElement>(null)

  // The entrance: the screen settles from slightly too big, the cards rise one after another.
  useLayoutEffect(() => {
    const el = root.current
    if (!el || typeof el.animate !== 'function') return
    if (typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches) return
    const anims = [
      el.animate([{ transform: 'scale(1.04)', opacity: 0 }, { transform: 'none', opacity: 1 }], { duration: 700, easing: E }),
      ...[...el.querySelectorAll('.pgc')].map((c, i) =>
        c.animate([{ transform: 'translateY(40px) scale(.96)', opacity: 0 }, { transform: 'none', opacity: 1 }], {
          duration: 650,
          delay: 80 + i * 60,
          easing: E,
          fill: 'backwards',
        }),
      ),
    ]
    return () => anims.forEach((a) => a.cancel())
  }, [])

  const areas = sortedAreas(data)
  const focus = focusArea(data, areas, today)
  const ids = homeIdentities(data)
  const firstCard = playbookCards(data)[0]
  const reminders = Math.min(data.settings.dailyCount, playbookCards(data).length)

  return (
    <div ref={root}>
      <div className="top">
        <div className="t">
          <small>{dateLine(today)}</small>
          <h2>Bifrost</h2>
        </div>
        <button type="button" className="ib" aria-label="Menu" onClick={() => setUi({ sheet: { kind: 'settings' } })}>
          <Icon name="menu" />
        </button>
      </div>
      <div className="stack">
        <PageCard {...opens({ s: 'overview' })} glow="#CBD5E1" title="Overview" className="ovc">
          <span className="ovt">Overview</span>
        </PageCard>
        <PageCard {...opens({ s: 'identity' })} glow="#7C5CFF" title="Identity">
          <span className="idrow">
            {ids.map((i) => (
              <span key={i.id} className="mini-ring">
                <Arcs ticks={data.checkins[i.id]?.[today] ?? NO_TICKS} color={i.color} width={7} />
                <span className="ph" style={cssVars({ '--a': i.color })} />
              </span>
            ))}
          </span>
          <span className="dayb">
            Day <b className="num">0</b>
          </span>
        </PageCard>
        <PageCard {...opens({ s: 'todo' })} glow="#3B82F6" title="To-do" style={{ minHeight: 214 }}>
          <span className="h">
            To-do<em>Today</em>
          </span>
          {focus && (
            <span className="lab" style={{ marginTop: 14 }}>
              {focus.name} · next
            </span>
          )}
          <b style={{ fontSize: 22, letterSpacing: '-.02em', lineHeight: 1.15, textWrap: 'balance', marginTop: focus ? 0 : 14 }}>
            {focus ? nextLine(focus, data.steps, today) : 'Write your first step'}
          </b>
          <span className="areas">
            {areas.slice(0, 4).map((a) => {
              const { done, total } = progress(a, data.steps, today)
              return (
                <span key={a.id} style={cssVars({ '--c': a.color, '--p': `${total ? Math.round((done / total) * 100) : 0}%` })}>
                  <b>{a.name}</b>
                  {done}/{total}
                  <i />
                </span>
              )
            })}
          </span>
        </PageCard>
        <PageCard {...opens({ s: 'streaks' })} glow="#F59E0B" title="Streaks" style={{ minHeight: 176 }}>
          <span className="h">
            Streaks<em>0 of last 35 days</em>
          </span>
          <span className="mgr">
            {areas.slice(0, 4).map((a) => (
              <span key={a.id} className="mg">
                {Array.from({ length: 28 }, (_, k) => (
                  <i key={k} />
                ))}
              </span>
            ))}
          </span>
        </PageCard>
        <PageCard {...opens({ s: 'playbook' })} glow="#14B8A6" title="Playbook" style={{ minHeight: 150 }}>
          <span className="h">
            Playbook<em>{reminders === 1 ? '1 reminder today' : `${reminders} reminders today`}</em>
          </span>
          <span className="lab" style={{ marginTop: 14 }}>
            Today&apos;s reminder
          </span>
          <b style={{ fontSize: 17, lineHeight: 1.3, fontWeight: 600, maxWidth: 290 }}>
            {firstCard ? mainLine(firstCard.text) : 'Add your first card'}
          </b>
        </PageCard>
      </div>
    </div>
  )
}
