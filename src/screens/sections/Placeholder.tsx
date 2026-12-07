// A section (or page) that has not landed yet: its TopBar and one line. Each slice replaces one of these.
import { pop } from '../../nav/Stack'
import { isL2, type Route } from '../../nav/routes'
import { TopBar } from '../../ui/TopBar'

/** Title and the small line above it, from the prototype's topbar() calls. */
const SECTIONS: Record<string, [string, string]> = {
  overview: ['Overview', 'The big picture'],
  identity: ['Identity', "Who I'm becoming"],
  todo: ['To-do', 'Today'],
  streaks: ['Streaks', 'Day 0'],
  playbook: ['Playbook', 'Rules and knowledge'],
  area: ['Area', 'To-do'],
  routines: ['Routines', 'Every day'],
  streak: ['Streak', 'Streaks'],
  folder: ['Folder', 'Playbook'],
  priorities: ['Priorities', 'Overview'],
  notes: ['Notes', 'Overview'],
}

export function Placeholder({ route }: { route: Route }) {
  const key = isL2(route) ? route.s : route.p
  const [title, small] = SECTIONS[key] ?? [key, '']
  return (
    <>
      <TopBar title={title} small={small} onBack={pop} />
      <p className="intro">Coming in the next build</p>
    </>
  )
}
