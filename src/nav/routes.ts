// The zoom stack's types (TECH-DESIGN §6), typed so it can't break the 3-level rule.
// Task 15 adds the push/pop behaviour.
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
/** Home is the empty stack. */
export type Stack = [] | [L2] | [L2, L3]
export type Route = L2 | L3
