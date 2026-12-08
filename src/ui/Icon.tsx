// The prototype's IC icons as an <Icon name=…/> (24×24, stroke = currentColor).
import './Icon.css'

const IC = {
  back: <path d="M15 5l-7 7 7 7" />,
  check: <path d="M5 12.5l4.5 4.5L19 7" />,
  arrow: <path d="M5 12h14M13 6l6 6-6 6" />,
  chev: <path d="M9 5l7 7-7 7" />,
  plus: <path d="M12 5v14M5 12h14" />,
  x: <path d="M6 6l12 12M18 6L6 18" />,
  cam: <><path d="M4 8h3l2-3h6l2 3h3v11H4z" /><circle cx="12" cy="13" r="3.5" /></>,
  menu: <path d="M4 7h16M4 12h16M4 17h10" />,
  bolt: <path d="M13 2 4 14h7l-1 8 9-12h-7z" />,
  book: <path d="M4 5h6a3 3 0 0 1 3 3v11a2 2 0 0 0-2-2H4zM20 5h-6a3 3 0 0 0-3 3v11a2 2 0 0 1 2-2h7z" />,
  code: <path d="m16 18 6-6-6-6M8 6l-6 6 6 6" />,
  gym: <path d="M6 7v10M18 7v10M3 10v4M21 10v4M6 12h12" />,
  users: <><circle cx="9" cy="8" r="3.5" /><path d="M2 20c1-4 4-6 7-6s6 2 7 6" /><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18 14c2 .8 3.4 2.8 4 6" /></>,
  rep: <path d="M4 12a8 8 0 0 1 14-5.3L20 9M20 4v5h-5M20 12a8 8 0 0 1-14 5.3L4 15M4 20v-5h5" />,
  rule: <path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z" />,
  bulb: <path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-4 10.5c.8.8 1 1.5 1 2.5h6c0-1 .2-1.7 1-2.5A6 6 0 0 0 12 3z" />,
  home: <path d="M4 11 12 4l8 7v9H4z" />,
  mist: <path d="M4 12h16M7 16h10M9 8h6" />,
  pen: <><path d="M4 20h4L19 9l-4-4L4 16z" /><path d="m14 6 4 4" /></>,
  star: <path d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z" />,
  note: <><path d="M5 3h10l4 4v14H5z" /><path d="M9 11h6M9 15h6" /></>,
  up: <path d="M12 19V5M6 11l6-6 6 6" />,
  sort: <path d="M4 6h16M7 12h10M10 18h4" />,
  shrink: <path d="M4 14h6v6M20 10h-6V4M14 10l7-7M3 21l7-7" />,
  play: <path d="M8 5.5v13l10.5-6.5z" />,
}

export type IconName = keyof typeof IC
export const ICON_NAMES = Object.keys(IC) as IconName[]

/** A saved icon name, or the star when it is not one this build knows. */
export function iconOf(name: string): IconName {
  return (ICON_NAMES as string[]).includes(name) ? (name as IconName) : 'star'
}

export function Icon({ name }: { name: IconName }) {
  return (
    <svg className="i" viewBox="0 0 24 24" aria-hidden="true">
      {IC[name]}
    </svg>
  )
}
