// Runs in Europe/London so the spring and autumn clock changes happen in local time.
// Node re-reads TZ when process.env.TZ is assigned; each test file runs in its own isolated worker.
process.env.TZ = 'Europe/London'

import { addDays, dayKey, daysBetween } from './dates'

describe('dates in Europe/London', () => {
  it('runs in a time zone with DST', () => {
    const winter = new Date(2027, 2, 27, 12, 0).getTimezoneOffset()
    const summer = new Date(2027, 2, 29, 12, 0).getTimezoneOffset()
    expect(winter).toBe(0)
    expect(summer).toBe(-60)
  })

  it('addDays across the DST change', () => {
    expect(addDays('2027-03-27', 1)).toBe('2027-03-28')
    expect(addDays('2027-03-28', 1)).toBe('2027-03-29')
    expect(addDays('2027-10-30', 1)).toBe('2027-10-31')
    expect(addDays('2027-10-31', 1)).toBe('2027-11-01')
    expect(daysBetween('2027-03-27', '2027-03-29')).toBe(2)
  })

  it('dayKey on the 23-hour day before day start is the day before', () => {
    // 01:30 does not exist on 28 March 2027 (clocks jump 01:00 -> 02:00); Date resolves it into that night.
    expect(dayKey(new Date(2027, 2, 28, 1, 30), 4)).toBe('2027-03-27')
    expect(dayKey(new Date(2027, 2, 28, 3, 59), 4)).toBe('2027-03-27')
    expect(dayKey(new Date(2027, 2, 28, 4, 30), 4)).toBe('2027-03-28')
  })

  it('dayKey on the 25-hour day', () => {
    expect(dayKey(new Date(2027, 9, 31, 3, 30), 4)).toBe('2027-10-30')
    expect(dayKey(new Date(2027, 9, 31, 4, 0), 4)).toBe('2027-10-31')
  })
})
