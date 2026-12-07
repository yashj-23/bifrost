// The app shell: the zoom stack with Home at the bottom and a section placeholder per level 2 route, the + button,
// and the toast. main.tsx boots the store first and passes the load result; the skeleton stays at ?skeleton.
import { useState } from 'react'
import { createFeedback, type Feedback } from './feedback/feedback'
import { createSound } from './feedback/sound'
import { Stack } from './nav/Stack'
import { getPlatform } from './platform'
import { Home } from './screens/home/Home'
import { Placeholder } from './screens/sections/Placeholder'
import type { LoadResult } from './store/load'
import { useApp } from './store/store'
import { Fab } from './ui/Fab'
import { FeedbackProvider } from './ui/feedbackContext'
import { Toast } from './ui/Toast'

/** The one Feedback instance (TECH-DESIGN §7); the AudioContext is only made on the first sound. */
function makeFeedback(): Feedback {
  return createFeedback(
    createSound(() => new AudioContext()),
    getPlatform().haptics,
    () => useApp.getState().data.settings,
  )
}

export interface AppProps {
  /** boot()'s result; without one (tests) the store's document is shown as it is. */
  load?: LoadResult
}

export default function App({ load }: AppProps) {
  const [feedback] = useState(makeFeedback)
  const home = useApp((s) => s.ui.stack.length === 0)
  const toast = useApp((s) => s.toast)

  // Task 17 replaces these two lines with the Recovery and Newer screens.
  if (load?.kind === 'unreadable') return <main><h1>Your data couldn&apos;t be read.</h1></main>
  if (load?.kind === 'newer') return <main><h1>This data is from a newer version. Install the latest app.</h1></main>

  return (
    <FeedbackProvider value={feedback}>
      <Stack home={<Home />} render={(route) => <Placeholder route={route} />} />
      <div inert={!home}>
        {/* Quick capture is wired in plan 02. */}
        <Fab onClick={() => toast('Coming in the next build')} />
      </div>
      <Toast />
    </FeedbackProvider>
  )
}
