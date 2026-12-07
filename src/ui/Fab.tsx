// The round + button (prototype #fab): Quick capture.
import { Icon } from './Icon'
import './Fab.css'

export function Fab({ onClick }: { onClick: () => void }) {
  return (
    <button type="button" className="fab" aria-label="Quick capture" onClick={onClick}>
      <Icon name="plus" />
    </button>
  )
}
