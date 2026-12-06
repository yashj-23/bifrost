// @vitest-environment node
import { versionCode, versionName } from './version.mjs'

test('versionCode', () => {
  expect(versionCode('0.1.0')).toBe(100)
  expect(versionCode('1.2.3')).toBe(10203)
  expect(versionCode('2.0.10')).toBe(20010)
  expect(() => versionCode('1.100.0')).toThrow(RangeError)
  expect(() => versionCode('1.2')).toThrow(RangeError)
})

test('versionName reads package.json', () => {
  expect(versionName()).toMatch(/^\d+\.\d+\.\d+$/)
})
