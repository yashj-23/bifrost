// Type tests (vitest --typecheck): the stack type makes a 4th level, or a wrong level, impossible to write.
import { expectTypeOf, test } from 'vitest'
import type { L2, L3, Stack } from './routes'

test('only folders go deeper than level 2', () => {
  // @ts-expect-error: a page that is not a folder cannot sit at level 3
  const s: Stack = [{ s: 'todo' }, { p: 'area', id: 'x' }, { p: 'notes' }]
  const deep: Stack = [{ s: 'playbook' }, { p: 'folder', id: 'a' }, { p: 'folder', id: 'b' }, { p: 'folder', id: 'c' }]
  expectTypeOf([s, deep]).toEqualTypeOf<Stack[]>()
})

test('levels cannot swap places', () => {
  // @ts-expect-error: an L3 page cannot sit at level 2
  const a: Stack = [{ p: 'notes' }]
  // @ts-expect-error: two sections cannot stack
  const b: Stack = [{ s: 'todo' }, { s: 'streaks' }]
  const ok: Stack = [{ s: 'todo' }, { p: 'area', id: 'x' }]
  expectTypeOf(ok[0]).toEqualTypeOf<L2>()
  expectTypeOf(ok[1]).toEqualTypeOf<L3>()
  expectTypeOf([a, b]).toEqualTypeOf<Stack[]>()
})
