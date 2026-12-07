// The sticky banner after 3 failed saves (TECH-DESIGN §4.3). The app hides it after the next good write.
import './SaveBanner.css'

export function SaveBanner({ onExport }: { onExport: () => void }) {
  return (
    <div className="savebanner glass" role="alert">
      <span>Your changes couldn&apos;t be saved.</span>
      <button type="button" onClick={onExport}>
        Export backup
      </button>
    </div>
  )
}
