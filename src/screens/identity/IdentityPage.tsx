// An identity, level 3 (APP-GUIDE §6b), top to bottom: the header, chips for the other identities of the area,
// the photo ring with today's 4 ticks and the camera, the "I am" sentence, the month of flowers with Day N, tonight's
// 4 hold tiles (hold ticks, a double-tap reads the whole list), and the lists behind them (Edit).
import { useRef, useState, type ChangeEvent, type CSSProperties } from 'react'
import { setPhoto, ticksOf, tileLines, toggleTick } from '../../domain/identities'
import { allIdentityDays, identityDays, streakStats } from '../../domain/streaks'
import type { Id } from '../../domain/types'
import { pop, replace } from '../../nav/Stack'
import { savePhoto } from '../../store/photos'
import { useApp } from '../../store/store'
import { burst } from '../../ui/Burst'
import { Chip } from '../../ui/Chip'
import { cssVars } from '../../ui/cssVars'
import { useFeedback } from '../../ui/feedbackContext'
import { FlowerCalendar } from '../../ui/FlowerCalendar'
import { Icon } from '../../ui/Icon'
import { PhotoRing } from '../../ui/PhotoRing'
import { TopBar } from '../../ui/TopBar'
import { useHold } from '../../ui/useHold'
import { EditIdentitySheet, LISTS } from './EditIdentitySheet'
import { Sheet } from '../../ui/Sheet'
import { PHOTO_ERROR_TOAST, PhotoError, resizePhoto } from './photo'
import './identity.css'

export const TICK_NAMES = ['Thought', 'Choice', 'Behavior', 'Feeling'] as const
export const FULL_FLOWER = 'All 4 ticks. Today is a full flower.'
const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
/** Where each tick's name sits around the ring (prototype .tl). */
const TL_AT: CSSProperties[] = [
  { top: 4, right: -14 },
  { bottom: 4, right: -14 },
  { bottom: 4, left: -18 },
  { top: 4, left: -14 },
]
const E = 'cubic-bezier(.22,1,.36,1)'
/** Two taps closer than this are a double-tap; a press longer than TAP_MS is a hold, not a tap. */
const DOUBLE_MS = 350
const TAP_MS = 300

export function IdentityPage({ id }: { id: Id }) {
  const data = useApp((s) => s.data)
  const today = useApp((s) => s.today)
  const act = useApp((s) => s.act)
  const toast = useApp((s) => s.toast)
  const feedback = useFeedback()
  const root = useRef<HTMLDivElement>(null)
  const [editing, setEditing] = useState(false)
  /** The tile whose list is open (0–3); kept after close so the sheet keeps its title while it slides away. */
  const [reading, setReading] = useState<{ k: number; open: boolean }>({ k: 0, open: false })

  const identity = data.identities.find((i) => i.id === id)
  if (!identity) return null
  const area = data.areas.find((a) => a.id === identity.areaId && !a.archived) ?? null
  const siblings = area ? data.identities.filter((i) => i.areaId === area.id && !i.archived).sort((a, b) => a.order - b.order) : []
  const ticks = ticksOf(data, id, today)
  const stats = streakStats(allIdentityDays(data, id, today), data.settings.streakMinTicks, today)
  const lines = tileLines(identity)
  const color = identity.color
  const month = MONTHS[Number(today.slice(5, 7)) - 1]

  function tick(k: 0 | 1 | 2 | 3) {
    const on = !ticks[k]
    act((s, t) => toggleTick(s, id, k, t), 'important')
    if (!on) {
      feedback.play('off')
      return
    }
    const cell = root.current?.querySelector<HTMLElement>('.cal i.t')
    if (cell && typeof cell.animate === 'function') {
      cell.animate([{ transform: 'scale(.4) rotate(-120deg)' }, { transform: 'scale(1.3) rotate(12deg)', offset: 0.6 }, { transform: 'none' }], { duration: 650, easing: E })
      burst(cell, color)
    }
    if (ticks.filter(Boolean).length === 3) {
      feedback.play('done')
      toast(FULL_FLOWER)
    } else feedback.play('on')
  }

  async function pick(e: ChangeEvent<HTMLInputElement>) {
    const input = e.currentTarget
    const f = input.files?.[0]
    input.value = ''
    if (!f) return
    try {
      const photoId = await savePhoto(await resizePhoto(f))
      act((s) => setPhoto(s, id, photoId), 'important')
    } catch (err) {
      toast(err instanceof PhotoError ? PHOTO_ERROR_TOAST : "Couldn't save that photo")
    }
  }

  // The photo stays stored until the daily clean-up, so Undo can put it back.
  function removePhoto() {
    const was = identity!.photoId
    act((s) => setPhoto(s, id, null), 'important')
    feedback.play('off')
    toast('Photo removed', { label: 'Undo', run: () => act((s) => setPhoto(s, id, was), 'important') })
  }

  return (
    <div ref={root} className="idp" style={cssVars({ '--a': color })}>
      <TopBar title={identity.name} small={`${area?.name ?? 'Other'} · identity`} onBack={pop} />
      {siblings.length >= 2 && (
        <div className="chips" role="group" aria-label="Identities in this area">
          {siblings.map((i) => (
            <Chip key={i.id} pressed={i.id === id} color={i.color} photoId={i.photoId} onClick={() => i.id !== id && replace({ p: 'identity', id: i.id })}>
              {i.name.split(' ')[0]}
            </Chip>
          ))}
        </div>
      )}
      <div className="idtop">
        <PhotoRing className="pr" ticks={ticks} color={color} photoId={identity.photoId} draw>
          <label className="glass" aria-label="Add your photo">
            <Icon name="cam" />
            <input type="file" accept="image/*" onChange={(e) => void pick(e)} />
          </label>
          {identity.photoId && (
            <button type="button" className="glass rm" aria-label="Remove photo" onClick={removePhoto}>
              <Icon name="x" />
            </button>
          )}
          {TICK_NAMES.map((n, k) => (
            <span key={n} className="tl" style={{ ...TL_AT[k], color: ticks[k] ? color : 'var(--mut)' }} aria-hidden="true">
              {n}
            </span>
          ))}
        </PhotoRing>
        <p>{identity.iam}</p>
      </div>
      <div className="sec">
        <div className="month glow" style={cssVars({ '--a': `color-mix(in srgb,${color} 70%,transparent)` })}>
          <div className="mh">
            <b>{month}</b>
            <span>
              <b>Day {stats.current}</b> · best {stats.best}
            </span>
          </div>
          <FlowerCalendar days={identityDays(data, id, today)} color={color} today={today} />
        </div>
        <span className="slab">Tonight&apos;s check-in · hold to tick · double-tap to read all</span>
        <div className="ticks">
          {TICK_NAMES.map((n, k) => (
            <TickTile
              key={n}
              name={n}
              line={lines[k]!}
              more={Math.max(0, identity.lists[LISTS[k]![0]].filter((l) => l.trim()).length - 1)}
              on={ticks[k]!}
              onHold={() => tick(k as 0 | 1 | 2 | 3)}
              onDoubleTap={() => {
                feedback.play('open')
                setReading({ k, open: true })
              }}
            />
          ))}
        </div>
        <button type="button" className="cue" onClick={() => setEditing(true)}>
          <span>
            <b>Thoughts, choices, behaviors</b>
            <small>Read or edit everything for this identity</small>
          </span>
          <span className="pen">
            <Icon name="pen" />
            Edit
          </span>
        </button>
        <div style={{ height: 30 }} />
      </div>
      <Sheet open={reading.open} onClose={() => setReading((r) => ({ ...r, open: false }))} title={LISTS[reading.k]![1]} accent={color}>
        {identity.lists[LISTS[reading.k]![0]].some((l) => l.trim()) ? (
          <ul className="all">
            {identity.lists[LISTS[reading.k]![0]]
              .filter((l) => l.trim())
              .map((l, n) => (
                <li key={n}>{l}</li>
              ))}
          </ul>
        ) : (
          <p>Nothing here yet.</p>
        )}
        <div className="row2">
          <button
            type="button"
            className="solid"
            onClick={() => {
              setReading((r) => ({ ...r, open: false }))
              setEditing(true)
            }}
          >
            Edit
          </button>
        </div>
      </Sheet>
      <EditIdentitySheet identity={identity} open={editing} onClose={() => setEditing(false)} />
    </div>
  )
}

interface TickTileProps {
  name: string
  line: string
  /** How many more lines the list has after the one shown. */
  more: number
  on: boolean
  onHold: () => void
  onDoubleTap: () => void
}

function TickTile({ name, line, more, on, onHold, onDoubleTap }: TickTileProps) {
  const h = useHold(onHold)
  const downAt = useRef(0)
  const lastTap = useRef(0)
  // A click after a short press is a tap (a hold's release is not); two taps close together open the list.
  function click() {
    const now = Date.now()
    if (now - downAt.current > TAP_MS) return
    if (now - lastTap.current < DOUBLE_MS) {
      lastTap.current = 0
      onDoubleTap()
    } else lastTap.current = now
  }
  return (
    <button
      type="button"
      className={`tick${on ? ' on' : ''}${h.holding ? ' holding' : ''}`}
      aria-pressed={on}
      aria-label={`${name}: ${line}. Hold to ${on ? 'untick' : 'tick'}`}
      onPointerDown={() => {
        downAt.current = Date.now()
        h.onPointerDown()
      }}
      onPointerUp={h.onPointerUp}
      onClick={click}
      onPointerLeave={h.onPointerLeave}
      onPointerCancel={h.onPointerCancel}
      onKeyDown={(e) => {
        if ((e.key === ' ' || e.key === 'Enter') && !e.repeat) {
          e.preventDefault()
          h.onPointerDown()
        }
      }}
      onKeyUp={(e) => {
        if (e.key === ' ' || e.key === 'Enter') h.onPointerUp()
      }}
      onBlur={h.onPointerCancel}
      onContextMenu={(e) => e.preventDefault()}
    >
      <span className="tk">
        <Icon name="check" />
      </span>
      <span>
        <b>{name}</b>
        <small>
          {line}
          {more > 0 && <i className="more"> +{more}</i>}
        </small>
      </span>
    </button>
  )
}
