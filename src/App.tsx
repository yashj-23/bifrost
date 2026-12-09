// The app shell: the zoom stack with Home at the bottom and a section placeholder per level 2 route, the + button,
// the sheets, the save-failed banner and the toast. main.tsx boots the store first and passes the load result;
// an unreadable or newer document gets its own screen instead. The skeleton stays at ?skeleton.
import { useEffect, useState } from 'react'
import { createFeedback, type Feedback } from './feedback/feedback'
import { createSound } from './feedback/sound'
import { Stack } from './nav/Stack'
import { getPlatform } from './platform'
import { DumpItSheet } from './screens/home/DumpItSheet'
import { Home } from './screens/home/Home'
import { Newer } from './screens/recovery/Newer'
import { Player } from './screens/player/Player'
import { Recovery } from './screens/recovery/Recovery'
import { screenFor } from './screens/routes'
import { Settings } from './screens/settings/Settings'
import type { AppState } from './domain/types'
import { adopt } from './store/boot'
import type { Db } from './store/db'
import { shareBackup } from './store/exports'
import type { LoadResult } from './store/load'
import { useApp } from './store/store'
import { Fab } from './ui/Fab'
import { FeedbackProvider } from './ui/feedbackContext'
import { GlyphDefs } from './ui/glyphs.svg'
import { SaveBanner } from './ui/SaveBanner'
import { Sheet } from './ui/Sheet'
import { Toast } from './ui/Toast'

/** The one Feedback instance (TECH-DESIGN §7). App warms its AudioContext early (see WARM_MS). */
function makeFeedback(): Feedback {
  return createFeedback(createSound(() => new AudioContext()), getPlatform().haptics)
}

/** Making the AudioContext blocks a slow phone for ~150 ms. Made on the first sound it froze the first zoom; made at
 * start-up it stuttered the intro. So: just after the intro (about 2.2 s), or at the first touch if that is sooner. */
const WARM_MS = 2600

export interface AppProps {
  /** boot()'s result; without one (tests) the store's document is shown as it is. */
  load?: LoadResult
  /** The open database; null when it could not be opened (or in tests that need none). */
  db?: Db | null
  now?: () => Date
}

const realNow = () => new Date()
const fixedLine = (n: number) => `We fixed ${n} small ${n === 1 ? 'problem' : 'problems'} in your data`
/** Load results whose repair notice was already shown (StrictMode runs effects twice). */
const noticed = new WeakSet<LoadResult>()

/** One element for the app's life: React then skips Home when a push or a landing re-renders App (M13: the tap
 * re-rendered all of Home, docs/perf/m13.md). Home reads the store itself. */
const HOME_PAGE = <Home />

export default function App({ load, db = null, now = realNow }: AppProps) {
  const [feedback] = useState(makeFeedback)
  const [recovered, setRecovered] = useState(false)
  const home = useApp((s) => s.ui.stack.length === 0)
  const sheet = useApp((s) => s.ui.sheet)
  const banner = useApp((s) => s.ui.banner)
  const playing = useApp((s) => s.ui.playing)
  const toast = useApp((s) => s.toast)
  const setUi = useApp((s) => s.setUi)
  const platform = getPlatform()

  useEffect(() => {
    const warm = () => feedback.warm()
    const t = setTimeout(warm, WARM_MS)
    document.addEventListener('pointerdown', warm, { once: true, capture: true })
    return () => {
      clearTimeout(t)
      document.removeEventListener('pointerdown', warm, { capture: true })
    }
  }, [feedback])

  // The repair notice (§4.2): a toast with the fix count; its Show button opens the list.
  useEffect(() => {
    if (load?.kind !== 'ok' || load.fixes.length === 0 || noticed.has(load)) return
    noticed.add(load)
    const { fixes } = load
    useApp.getState().toast(fixedLine(fixes.length), {
      label: 'Show',
      run: () => useApp.getState().setUi({ sheet: { kind: 'fixes', props: fixes } }),
    })
  }, [load])

  async function useCopy(state: AppState) {
    if (!db) return
    await adopt(platform, db, state, now)
    setRecovered(true)
  }

  async function exportBackup() {
    try {
      await shareBackup(platform, db, useApp.getState().data, now())
    } catch {
      toast("Couldn't make the backup")
    }
  }

  if (load?.kind === 'unreadable' && !recovered) {
    return <Recovery snapshots={load.snapshots} pinned={load.pinned !== false} db={db} platform={platform} now={now} onUse={useCopy} />
  }
  if (load?.kind === 'newer') return <Newer version={load.version} db={db} platform={platform} now={now} />

  const closeSheet = () => setUi({ sheet: null })
  const fixes = sheet?.kind === 'fixes' ? (sheet.props as string[]) : []

  return (
    <FeedbackProvider value={feedback}>
      <GlyphDefs />
      <Stack home={HOME_PAGE} render={screenFor} />
      <div inert={!home}>
        {/* A tap is Dump it (quick capture into the brain dump); holding + opens Settings. */}
        <Fab onTap={() => setUi({ sheet: { kind: 'dump' } })} onHold={() => setUi({ sheet: { kind: 'settings' } })} />
      </div>
      <DumpItSheet open={sheet?.kind === 'dump'} onClose={closeSheet} />
      <Sheet open={sheet?.kind === 'settings'} onClose={closeSheet} title="Settings" accent="#3B82F6">
        <Settings db={db} platform={platform} now={now} />
      </Sheet>
      <Sheet open={sheet?.kind === 'fixes'} onClose={closeSheet} title={fixedLine(fixes.length)} accent="#3B82F6">
        <ul>
          {fixes.map((f, i) => (
            <li key={i}>{f}</li>
          ))}
        </ul>
      </Sheet>
      {playing && <Player key={playing} folderId={playing} />}
      {banner === 'save-failed' && <SaveBanner onExport={() => void exportBackup()} />}
      <Toast />
    </FeedbackProvider>
  )
}
