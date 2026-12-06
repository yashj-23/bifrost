import { increment, openCounterDb, readCount } from './counter'

test('counter persists', async () => {
  const db = await openCounterDb()
  expect(await increment(db)).toBe(1)
  expect(await increment(db)).toBe(2)
  db.close()
  const fresh = await openCounterDb()
  expect(await readCount(fresh)).toBe(2)
})
