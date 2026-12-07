// What each route of the zoom stack shows. Sections that have not landed yet show the Placeholder.
import { isL2, type Route } from '../nav/routes'
import { IdentityPage } from './identity/IdentityPage'
import { IdentitySection } from './identity/IdentitySection'
import { Placeholder } from './sections/Placeholder'
import { AreaPage } from './todo/AreaPage'
import { RoutinesPage } from './todo/RoutinesPage'
import { TodoSection } from './todo/TodoSection'

export function screenFor(route: Route) {
  if (isL2(route)) return route.s === 'todo' ? <TodoSection /> : route.s === 'identity' ? <IdentitySection /> : <Placeholder route={route} />
  if (route.p === 'area') return <AreaPage id={route.id} />
  if (route.p === 'routines') return <RoutinesPage />
  if (route.p === 'identity') return <IdentityPage id={route.id} />
  return <Placeholder route={route} />
}
