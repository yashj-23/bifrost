// The zoom stack's types (TECH-DESIGN §6), typed so it can't break the 3-level rule.
// Stack.tsx adds the push/pop behaviour.
import type { Id } from '../domain/types'

export type L2 = { s: 'overview' } | { s: 'identity' } | { s: 'todo' } | { s: 'streaks' } | { s: 'playbook' }
export type L3 =
  | { p: 'area'; id: Id }
  | { p: 'routines' }
  | { p: 'identity'; id: Id }
  | { p: 'streak'; id: Id }
  | { p: 'folder'; id: Id }
  | { p: 'priorities' }
  | { p: 'notes' }
/** Home is the empty stack. Folders can open inside folders, so a folder page can sit on another page. */
export type Stack = [] | [L2] | [L2, L3, ...FolderRoute[]]
export type FolderRoute = Extract<L3, { p: 'folder' }>
export type Route = L2 | L3

export function isL2(r: Route): r is L2 {
  return 's' in r
}

/** The data-nav key of the card that opens `r`, so pop() can find that card again after a re-render. */
export function navKey(r: Route): string {
  if (isL2(r)) return r.s
  return 'id' in r ? `${r.p}:${r.id}` : r.p
}
