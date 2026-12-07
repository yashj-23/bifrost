// Type tests (vitest --typecheck): the stack type makes a 4th level, or a wrong level, impossible to write.
import { expectTypeOf, test } from 'vitest'
import type { L2, L3, Stack } from './routes'

test('a 3rd route on the stack does not compile', () => {
  // @ts-expect-error: Home + 2 levels is the most there is (TECH-DESIGN §6)
  const s: Stack = [{ s: 'todo' }, { p: 'area', id: 'x' }, { p: 'notes' }]
  expectTypeOf(s).toEqualTypeOf<Stack>()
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
