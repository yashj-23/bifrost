// Slice C Task 3: what changes when the streak rule is raised or lowered.
import { createSeed } from './seed'
import { previewRuleChange } from './streaks'
import { withRun } from '../test/streakRun'

const NOW = new Date(2026, 11, 8, 10)
const TODAY = '2026-12-08'

test('preview lists changed streaks only', () => {
  const s = withRun(withRun(createSeed(NOW), 'Strong Body', 40, 31), 'Good Friend', 5, 5)
  expect(previewRuleChange(s, 3, TODAY)).toEqual([{ id: s.identities.find((i) => i.name === 'Strong Body')!.id, name: 'Strong Body', from: 40, to: 31 }])
  expect(previewRuleChange(s, 1, TODAY)).toEqual([])
  expect(previewRuleChange(s, 4, TODAY).map((x) => [x.name, x.from, x.to])).toEqual([
    ['Strong Body', 40, 0],
    ['Good Friend', 5, 0],
  ])
})

test('archived identities are left out', () => {
  const s = withRun(createSeed(NOW), 'Strong Body', 4, 0)
  const hidden = { ...s, identities: s.identities.map((i) => (i.name === 'Strong Body' ? { ...i, archived: true } : i)) }
  expect(previewRuleChange(hidden, 2, TODAY)).toEqual([])
})
