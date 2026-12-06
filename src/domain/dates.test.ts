import { addDays, dayKey, daysBetween, lastNDays, monthCells, weekday } from './dates'

describe('dates', () => {
  it('before day start counts as yesterday', () => {
    expect(dayKey(new Date(2026, 11, 7, 1, 0), 4)).toBe('2026-12-06')
    expect(dayKey(new Date(2026, 11, 7, 4, 0), 4)).toBe('2026-12-07')
    expect(dayKey(new Date(2026, 11, 7, 3, 59), 4)).toBe('2026-12-06')
    expect(dayKey(new Date(2027, 0, 1, 2, 0), 4)).toBe('2026-12-31')
    expect(dayKey(new Date(2026, 11, 7, 0, 0), 0)).toBe('2026-12-07')
  })

  it('addDays across month and year', () => {
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01')
    expect(addDays('2027-03-01', -1)).toBe('2027-02-28')
    expect(addDays('2028-03-01', -1)).toBe('2028-02-29')
    expect(addDays('2026-12-07', 0)).toBe('2026-12-07')
    expect(addDays('2026-12-07', 365)).toBe('2027-12-07')
  })

  it('daysBetween', () => {
    expect(daysBetween('2026-12-01', '2026-12-31')).toBe(30)
    expect(daysBetween('2026-12-31', '2026-12-01')).toBe(-30)
    expect(daysBetween('2026-12-31', '2027-01-01')).toBe(1)
  })

  it('weekday is 0 for Sunday', () => {
    expect(weekday('2026-12-06')).toBe(0)
    expect(weekday('2026-12-07')).toBe(1)
    expect(weekday('2027-01-02')).toBe(6)
  })

  it('lastNDays has length 31 and ends with today', () => {
    const days = lastNDays('2026-12-07', 31)
    expect(days).toHaveLength(31)
    expect(days[30]).toBe('2026-12-07')
    expect(days[0]).toBe('2026-11-07')
    expect(lastNDays('2026-12-07', 0)).toEqual([])
  })

  it('monthCells are the last n days with their weekday', () => {
    const cells = monthCells('2026-12-07')
    expect(cells).toHaveLength(31)
    expect(cells[30]).toEqual({ day: '2026-12-07', weekday: 1 })
    expect(cells[29]).toEqual({ day: '2026-12-06', weekday: 0 })
    expect(monthCells('2026-12-07', 7)).toHaveLength(7)
  })
})
