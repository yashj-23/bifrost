// The identity photo inside 4 arcs, one per tick (prototype arcs()): Thought top-right, Choice bottom-right,
// Behavior bottom-left, Feeling top-left, lit in the identity colour. With `draw`, the lit arcs draw in one by one
// (stroke-dashoffset: paint only, on a small SVG).
import { useLayoutEffect, useRef, type ReactNode } from 'react'
import type { Id, Ticks } from '../domain/types'
import { usePhotoUrl } from '../store/photos'
import { cssVars } from './cssVars'

const R = (x: number) => (x * Math.PI) / 180
const r = 45

function arc(k: number): string {
  const a0 = -90 + k * 90 + 7
  const a1 = a0 + 76
  return `M${50 + r * Math.cos(R(a0))} ${50 + r * Math.sin(R(a0))}A${r} ${r} 0 0 1 ${50 + r * Math.cos(R(a1))} ${50 + r * Math.sin(R(a1))}`
}

export function Arcs({ ticks, color, width = 6, draw = false }: { ticks: Ticks; color: string; width?: number; draw?: boolean }) {
  const svg = useRef<SVGSVGElement>(null)
  useLayoutEffect(() => {
    if (!draw) return
    const paths = [...(svg.current?.querySelectorAll<SVGPathElement>('path.on') ?? [])]
    const anims = paths.flatMap((p, i) =>
      typeof p.animate === 'function'
        ? [p.animate([{ strokeDashoffset: 1 }, { strokeDashoffset: 0 }], { duration: 420, delay: 120 + i * 110, easing: 'cubic-bezier(.22,1,.36,1)', fill: 'backwards' })]
        : [],
    )
    return () => anims.forEach((a) => a.cancel())
    // Only on mount: a later tick lights its arc with the page's own animation.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])
  return (
    <svg ref={svg} className="arc" viewBox="0 0 100 100" style={{ position: 'absolute', inset: 0, width: '100%', height: '100%' }} aria-hidden="true">
      {[0, 1, 2, 3].map((k) => (
        <path
          key={k}
          className={ticks[k] ? 'on' : undefined}
          d={arc(k)}
          pathLength={1}
          strokeDasharray={1}
          fill="none"
          stroke={ticks[k] ? color : '#ffffff1f'}
          strokeWidth={width}
          strokeLinecap="round"
        />
      ))}
    </svg>
  )
}

/** The identity photo (or its colour gradient when there is none). */
export function Photo({ photoId, color, className = 'ph' }: { photoId: Id | null; color: string; className?: string }) {
  const url = usePhotoUrl(photoId)
  return <span className={className} style={{ ...cssVars({ '--a': color }), ...(url ? { backgroundImage: `url(${url})` } : {}) }} />
}

export interface PhotoRingProps {
  ticks: Ticks
  color: string
  photoId: Id | null
  width?: number
  draw?: boolean
  className?: string
  children?: ReactNode
}

export function PhotoRing({ ticks, color, photoId, width, draw, className = 'mini-ring', children }: PhotoRingProps) {
  return (
    <span className={className} style={cssVars({ '--a': color })}>
      <Arcs ticks={ticks} color={color} width={width} draw={draw} />
      <Photo photoId={photoId} color={color} />
      {children}
    </span>
  )
}
