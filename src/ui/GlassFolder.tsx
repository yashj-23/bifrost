// A frosted glass folder (prototype folder()): papers peek out of the top, the front holds the icon and count.
import { cssVars } from './cssVars'
import { Icon, type IconName } from './Icon'
import './GlassFolder.css'

export interface FolderPic {
  /** The identity's colour (--a), used when there is no photo. */
  color: string
  /** A photo URL (blob: or data:). */
  src?: string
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
}

export function GlassFolder({ color, icon, count, name, line, onOpen, pics }: GlassFolderProps) {
  return (
    <button type="button" className="fd" style={cssVars({ '--a': color })} onClick={(e) => onOpen(e.currentTarget)}>
      <span className="body">
        <span className="pp a" />
        {!pics && <span className="pp c" />}
        <span className="pp b" />
        {pics?.map((p, i) => (
          <span key={i} className="pp pic" style={{ ...cssVars({ '--a': p.color }), left: `${16 + i * 30}%` }}>
            <span className="ph" style={p.src ? { backgroundImage: `url(${p.src})` } : undefined} />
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
