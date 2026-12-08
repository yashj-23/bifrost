import { createSeed } from './seed'
import { finishRitual } from './ritual'

test('Start marks the ritual done for today and keeps the rest', () => {
  const s = createSeed(new Date(2026, 11, 8, 8))
  const r = finishRitual(s, '2026-12-08')
  expect(r.ritual).toEqual({ ...s.ritual, doneOn: '2026-12-08' })
})
