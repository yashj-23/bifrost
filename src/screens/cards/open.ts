// Props that let a card or folder open a level-3 route with the zoom (pre-render on press, push on tap).
import { navKey, type L3 } from '../../nav/routes'
import { prepare, push } from '../../nav/Stack'

export function opener(route: L3) {
  return { nav: navKey(route), onPrepare: () => prepare(route), onOpen: (from: HTMLElement) => push(route, from) }
}
