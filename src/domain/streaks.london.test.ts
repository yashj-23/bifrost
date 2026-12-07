// Runs in Europe/London so a streak crosses the spring clock change in local time.
process.env.TZ = 'Europe/London'

import { addDays } from './dates'
import { createIdentity, toggleTick } from './identities'
import { createSeed } from './seed'
import { allIdentityDays, streakStats } from './streaks'

test('a 10-day run across the DST change → current 10', () => {
  const today = '2027-04-02' // the clocks went forward on 2027-03-28
  const s0 = createIdentity(createSeed(new Date(2027, 2, 1, 10)), { name: 'New', iam: '', areaId: 'x', color: undefined }, new Date(2027, 2, 1, 10))
  const id = s0.identities.at(-1)!.id
  let s = s0
  for (let i = 0; i < 10; i++) s = toggleTick(s, id, 0, addDays(today, -i))
  expect(streakStats(allIdentityDays(s, id, today), 1, today)).toMatchObject({ current: 10, best: 10 })
})
