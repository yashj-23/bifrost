import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.tsx'
import { runBack } from './nav/back'
import { getPlatform } from './platform'
import { Skeleton } from './skeleton/Skeleton'
import { boot } from './store/boot'
import { openDb, type Db } from './store/db'
import type { LoadResult } from './store/load'
import './styles/tokens.css'
import './styles/base.css'

const root = createRoot(document.getElementById('root')!)

async function start(): Promise<void> {
  const p = getPlatform()
  let load: LoadResult
  let db: Db | null = null
  try {
    db = await openDb()
    load = await boot(p, () => new Date(), db)
  } catch {
    // The database could not even be opened: nothing is shown as if it were the user's data.
    load = { kind: 'unreadable', snapshots: [] }
  }
  p.lifecycle.onBack(() => runBack(() => p.lifecycle.minimize()))
  root.render(
    <StrictMode>
      <App load={load} db={db} />
    </StrictMode>,
  )
}

// The phone test skeleton (plan 00) stays reachable at ?skeleton.
if (new URLSearchParams(location.search).has('skeleton')) {
  root.render(
    <StrictMode>
      <Skeleton />
    </StrictMode>,
  )
} else {
  void start()
}
