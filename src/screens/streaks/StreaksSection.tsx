// Streaks, level 2 (APP-GUIDE §7a): Day / best / counted for the top Home identity, the Dots ⇄ Flowers switch
// (settings.streakMode), a grid card per identity then per routine with Check in, and the legend.
// Tapping a grid opens its big page.
import { useLayoutEffect, useRef } from 'react'
import { fillTicks, ticksOf } from '../../domain/identities'
import { activeToday, isTicked, toggleRoutine } from '../../domain/routines'
import { allIdentityDays, identityDays, routineDays, streakStats, type DayLevels } from '../../domain/streaks'
import type { AppState, DayKey, Id } from '../../domain/types'
import { navKey, type L3 } from '../../nav/routes'
import { pop, prepare, push } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { burst } from '../../ui/Burst'
import { cssVars } from '../../ui/cssVars'
import { DotGrid } from '../../ui/DotGrid'
import { useFeedback } from '../../ui/feedbackContext'
import { Glyph } from '../../ui/Glyph'
import { GROW } from '../../ui/glyphs.svg'
import { Icon } from '../../ui/Icon'
import { Segmented } from '../../ui/Segmented'
import { TopBar } from '../../ui/TopBar'
import './streaks.css'

type Mode = 'dots' | 'flowers'
const E = 'cubic-bezier(.22,1,.36,1)'
const LEGEND_COLOR = '#EC4899'

interface Row {
  id: Id
  name: string
  color: string
  days: DayLevels
  done: boolean
  /** A routine on one of its days off can't be checked in. */
  off: boolean
  check: (s: AppState, today: DayKey) => AppState
}

function rows(s: AppState, today: DayKey): Row[] {
  const ids = s.identities
    .filter((i) => !i.archived)
    .sort((a, b) => a.order - b.order)
    .map<Row>((i) => ({
      id: i.id,
      name: i.name,
      color: i.color,
      days: identityDays(s, i.id, today),
      done: ticksOf(s, i.id, today).every(Boolean),
      off: false,
      check: (st, t) => fillTicks(st, i.id, t),
    }))
  const routines = s.routines
    .filter((r) => !r.archived)
    .sort((a, b) => a.order - b.order)
    .map<Row>((r) => ({
      id: r.id,
      name: r.name,
      color: r.color,
      days: routineDays(s, r.id, today),
      done: isTicked(s, r.id, today),
      off: !activeToday(r, today),
      check: (st, t) => (isTicked(st, r.id, t) ? st : toggleRoutine(st, r.id, t)),
    }))
  return [...ids, ...routines]
}

/** "Day 12 · best 18 · 27 of last 35" for the first Home identity (or the first identity). */
function headline(s: AppState, today: DayKey): string {
  const live = s.identities.filter((i) => !i.archived).sort((a, b) => a.order - b.order)
  const top = live.find((i) => i.onHome) ?? live[0]
  if (!top) return 'Check in to start a streak'
  const min = s.settings.streakMinTicks
  const all = streakStats(allIdentityDays(s, top.id, today), min, today)
  const last35 = streakStats(identityDays(s, top.id, today, 35), min, today)
  return `Day ${all.current} · best ${all.best} · ${last35.counted} of last 35`
}

function open(route: L3) {
  return { 'data-nav': navKey(route), onPointerDown: () => prepare(route), onClick: (e: { currentTarget: HTMLElement }) => push(route, e.currentTarget) }
}

export function StreaksSection() {
  const data = useApp((s) => s.data)
  const today = useApp((s) => s.today)
  const act = useApp((s) => s.act)
  const feedback = useFeedback()
  const mode = data.settings.streakMode
  const grid = useRef<HTMLDivElement>(null)
  const lastMode = useRef(mode)

  // Changing the mode re-pops the cells with a ripple from the top-left (transform only).
  useLayoutEffect(() => {
    if (lastMode.current === mode) return
    lastMode.current = mode
    const cells = [...(grid.current?.querySelectorAll<HTMLElement>('.hcal i') ?? [])]
    if (!cells.length || typeof cells[0]!.animate !== 'function') return
    const anims = cells.map((c, i) => c.animate([{ transform: 'scale(0)' }, { transform: 'none' }], { duration: 360, delay: (i % 31) * 12, easing: E, fill: 'backwards' }))
    return () => anims.forEach((a) => a.cancel())
  }, [mode])

  function choose(m: Mode) {
    if (m === mode) return
    feedback.play('tap')
    act((s) => ({ ...s, settings: { ...s.settings, streakMode: m } }))
  }

  function checkIn(row: Row, btn: HTMLElement) {
    act(row.check, 'important')
    feedback.play('done')
    const cell = btn.closest('.hab')?.querySelector<HTMLElement>('.hcal i.t')
    if (cell && typeof cell.animate === 'function') {
      cell.animate([{ transform: 'scale(.3) rotate(-140deg)' }, { transform: 'scale(1.35) rotate(10deg)', offset: 0.6 }, { transform: 'none' }], { duration: 650, easing: E })
      burst(cell, row.color)
    }
  }

  return (
    <>
      <TopBar title="Streaks" small={headline(data, today)} onBack={pop} />
      <Segmented
        label="Show days as"
        options={[
          { value: 'dots', label: 'Dots' },
          { value: 'flowers', label: 'Flowers' },
        ]}
        value={mode}
        onChange={choose}
      />
      <div ref={grid} className="hgrid">
        {rows(data, today).map((row) => (
          <div key={row.id} className="hab" style={cssVars({ '--a': row.color })}>
            <button type="button" className="open" aria-label={`Open ${row.name}`} {...open({ p: 'streak', id: row.id })}>
              <span className="hn">
                <span>{row.name}</span>
                <Icon name="chev" />
              </span>
              <DotGrid days={row.days} color={row.color} flowers={mode === 'flowers'} min={data.settings.streakMinTicks} />
            </button>
            {row.off ? (
              <span className="ck off">Day off</span>
            ) : (
              <button
                type="button"
                className={`ck${row.done ? ' did' : ''}`}
                disabled={row.done}
                aria-label={`${row.done ? 'Checked in' : 'Check in'} ${row.name}`}
                onClick={(e) => checkIn(row, e.currentTarget)}
              >
                {row.done ? 'Checked in' : 'Check in'}
              </button>
            )}
          </div>
        ))}
      </div>
      <div className="legend">
        {mode === 'flowers'
          ? GROW.map((g, l) => (
              <span key={g}>
                <span className="lg">
                  <Glyph level={l as 0} color={LEGEND_COLOR} />
                </span>
                {g}
              </span>
            ))
          : 'Brighter = more ticks · grey = slipped, never red'}
      </div>
      <p className="intro tap">Tap a grid to open it big.</p>
    </>
  )
}

