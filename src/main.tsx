import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.tsx'
import { runBack } from './nav/back'
import { getPlatform } from './platform'
import { Skeleton } from './skeleton/Skeleton'
import { bootOrRecover } from './store/boot'
import '@fontsource-variable/geist/wght.css'
import '@fontsource-variable/doto/wght.css'
import './styles/tokens.css'
import './styles/base.css'

const root = createRoot(document.getElementById('root')!)

async function start(): Promise<void> {
  const p = getPlatform()
  const { load, db } = await bootOrRecover(p, () => new Date())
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
