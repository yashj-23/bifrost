// The newer-version screen (TECH-DESIGN §4.2): the stored document was made by a newer app. It is read-only:
// nothing is ever written, so the newer data stays exactly as it is. Export backup shares it untouched.
import { useState } from 'react'
import type { Platform } from '../../platform/types'
import type { Db } from '../../store/db'
import { shareNewerBackup } from '../../store/exports'
import './Recovery.css'

export interface NewerProps {
  version: number
  db: Db | null
  platform: Platform
  now: () => Date
}

export function Newer({ version, db, platform, now }: NewerProps) {
  const [error, setError] = useState<string | null>(null)

  async function exportBackup() {
    if (!db) return
    setError(null)
    try {
      await shareNewerBackup(platform, db, version, now())
    } catch {
      setError("The backup couldn't be made.")
    }
  }

  return (
    <main className="view recovery">
      <div className="top">
        <div className="t">
          <small>Bifrost</small>
          <h1>This data is from a newer version. Install the latest app.</h1>
        </div>
      </div>
      <p className="intro">Your data is safe and has not been changed.</p>
      {error && (
        <p className="err" role="alert">
          {error}
        </p>
      )}
      {db && (
        <div className="acts">
          <button type="button" className="solid" onClick={() => void exportBackup()}>
            Export backup
          </button>
        </div>
      )}
    </main>
  )
}
