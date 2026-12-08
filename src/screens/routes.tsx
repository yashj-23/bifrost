// What each route of the zoom stack shows. Sections that have not landed yet show the Placeholder.
import { isL2, type Route } from '../nav/routes'
import { CardsPage, NotesPage } from './cards/CardsPage'
import { OverviewSection } from './cards/OverviewSection'
import { PlaybookSection } from './cards/PlaybookSection'
import { PrioritiesPage } from './cards/PrioritiesPage'
import { IdentityPage } from './identity/IdentityPage'
import { IdentitySection } from './identity/IdentitySection'
import { Placeholder } from './sections/Placeholder'
import { BigStreak } from './streaks/BigStreak'
import { StreaksSection } from './streaks/StreaksSection'
import { AreaPage } from './todo/AreaPage'
import { RoutinesPage } from './todo/RoutinesPage'
import { TodoSection } from './todo/TodoSection'

export function screenFor(route: Route) {
  if (isL2(route)) return route.s === 'todo' ? <TodoSection /> : route.s === 'identity' ? <IdentitySection /> : route.s === 'streaks' ? <StreaksSection /> : route.s === 'playbook' ? <PlaybookSection /> : route.s === 'overview' ? <OverviewSection /> : <Placeholder route={route} />
  if (route.p === 'area') return <AreaPage id={route.id} />
  if (route.p === 'routines') return <RoutinesPage />
  if (route.p === 'identity') return <IdentityPage id={route.id} />
  if (route.p === 'streak') return <BigStreak id={route.id} />
  if (route.p === 'folder') return <CardsPage folderId={route.id} />
  if (route.p === 'notes') return <NotesPage />
  if (route.p === 'priorities') return <PrioritiesPage />
  return <Placeholder route={route} />
}
