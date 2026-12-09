// A frosted glass folder (prototype folder()): papers peek out of the top, the front holds the icon and count.
import type { Id } from '../domain/types'
import { cssVars } from './cssVars'
import { frostUrl } from './frost'
import { Icon, type IconName } from './Icon'
import { Photo } from './PhotoRing'
import './GlassFolder.css'

export interface FolderPic {
  /** The identity's colour (--a), used when there is no photo. */
  color: string
  /** The stored photo, if any. */
  photoId?: Id | null
}

export interface GlassFolderProps {
  color: string
  icon: IconName
  count: string
  name: string
  line: string
  onOpen: (from: HTMLElement) => void
  /** Identity photos shown as round papers instead of the three sheets. */
  pics?: FolderPic[]
  /** data-nav: the navKey of the route it opens, so pop() can zoom back into it after a re-render. */
  nav?: string
  /** On pointerdown: pre-render the page it opens. */
  onPrepare?: () => void
  /** Long press (Android's contextmenu, a right click, or the menu key): the folder's menu. */
  onMenu?: () => void
}

export function GlassFolder({ color, icon, count, name, line, onOpen, pics, nav, onPrepare, onMenu }: GlassFolderProps) {
  const frost = frostUrl(color, pics?.map((p) => p.color))
  return (
    <button type="button" className="fd" style={cssVars(frost ? { '--a': color, '--frost': frost } : { '--a': color })} data-nav={nav}
      onPointerDown={onPrepare}
      onClick={(e) => onOpen(e.currentTarget)}
      onContextMenu={
        onMenu &&
        ((e) => {
          e.preventDefault()
          onMenu()
        })
      }
    >
      <span className="body">
        <span className="pp a" />
        {!pics && <span className="pp c" />}
        <span className="pp b" />
        {pics?.map((p, i) => (
          <span key={i} className="pp pic" style={{ ...cssVars({ '--a': p.color }), left: `${16 + i * 30}%` }}>
            <Photo photoId={p.photoId ?? null} color={p.color} />
          </span>
        ))}
        <span className="front">
          <Icon name={icon} />
          <small>{count}</small>
        </span>
      </span>
      <b>{name}</b>
      <span className="nx">{line}</span>
    </button>
  )
}
