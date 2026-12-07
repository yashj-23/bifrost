// The frosted sheet (prototype sheet()): a portal above the stack with a scrim. Focus moves in, is trapped,
// and returns to the opener (in a passive effect, after React's own commit-time focus restore); Escape, the scrim and the back button (closeTopSheet) close it (TECH-DESIGN §6).
import { useEffect, useId, useRef, useState, type KeyboardEvent, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { cssVars } from './cssVars'
import { useFeedback } from './feedbackContext'
import './Sheet.css'

export interface SheetProps {
  open: boolean
  onClose: () => void
  title: string
  accent: string
  children?: ReactNode
}

const CLOSE_MS = 500
const FOCUSABLE = 'a[href],button:not([disabled]),input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])'

/** Open sheets, newest last; the back button closes the newest. */
const openSheets: { close: () => void }[] = []

/** Closes the newest open sheet. Returns false when none is open (the back button then goes on). */
export function closeTopSheet(): boolean {
  const top = openSheets[openSheets.length - 1]
  if (!top) return false
  top.close()
  return true
}

/** True while a sheet is open (the back button closes it first). */
export function hasOpenSheet(): boolean {
  return openSheets.length > 0
}

function focusables(root: HTMLElement): HTMLElement[] {
  return Array.from(root.querySelectorAll<HTMLElement>(FOCUSABLE))
}

export function Sheet({ open, onClose, title, accent, children }: SheetProps) {
  const feedback = useFeedback()
  const titleId = useId()
  const ref = useRef<HTMLDivElement>(null)
  const opener = useRef<HTMLElement | null>(null)
  const closeRef = useRef(onClose)
  useEffect(() => {
    closeRef.current = onClose
  }, [onClose])

  // Stay mounted for the slide-out after open turns false (derived state, set during render).
  const [wasOpen, setWasOpen] = useState(open)
  const [closing, setClosing] = useState(false)
  if (wasOpen !== open) {
    setWasOpen(open)
    setClosing(!open)
  }

  useEffect(() => {
    if (!closing) return
    const t = setTimeout(() => setClosing(false), CLOSE_MS)
    return () => clearTimeout(t)
  }, [closing])

  useEffect(() => {
    if (!open) return
    opener.current = document.activeElement instanceof HTMLElement ? document.activeElement : null
    const root = ref.current
    if (root) (focusables(root)[0] ?? root).focus()
    feedback.play('open')
    const entry = { close: () => closeRef.current() }
    openSheets.push(entry)
    return () => {
      openSheets.splice(openSheets.indexOf(entry), 1)
      feedback.play('close')
      const back = opener.current
      if (back?.isConnected) back.focus()
    }
  }, [open, feedback])

  function onKeyDown(e: KeyboardEvent<HTMLDivElement>) {
    if (e.key === 'Escape') {
      e.stopPropagation()
      onClose()
      return
    }
    if (e.key !== 'Tab' || !ref.current) return
    const list = focusables(ref.current)
    const first = list[0]
    const last = list[list.length - 1]
    if (!first || !last) {
      e.preventDefault()
      return
    }
    const active = document.activeElement
    if (e.shiftKey && (active === first || !ref.current.contains(active))) {
      e.preventDefault()
      last.focus()
    } else if (!e.shiftKey && (active === last || !ref.current.contains(active))) {
      e.preventDefault()
      first.focus()
    }
  }

  if (!open && !closing) return null

  return createPortal(
    <>
      <div className={`scrim${open ? ' on' : ''}`} onClick={open ? onClose : undefined} aria-hidden="true" />
      <div
        ref={ref}
        className={`sheet${open ? ' on' : ''}`}
        style={cssVars({ '--a': accent })}
        role={open ? 'dialog' : undefined}
        aria-modal={open ? true : undefined}
        aria-labelledby={open ? titleId : undefined}
        aria-hidden={open ? undefined : true}
        inert={!open}
        tabIndex={-1}
        onKeyDown={onKeyDown}
      >
        <h3 id={titleId}>{title}</h3>
        {children}
      </div>
    </>,
    document.body,
  )
}
