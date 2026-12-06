import { createFakePlatform } from './fake'
import { getPlatform, setPlatformForTests } from './index'
import { createWebPlatform } from './web'

test('setPlatformForTests overrides getPlatform', () => {
  const fake = createFakePlatform()
  setPlatformForTests(fake)
  expect(getPlatform()).toBe(fake)
})

test('web haptics pattern uses navigator.vibrate', () => {
  const vibrate = vi.fn(() => true)
  Object.defineProperty(navigator, 'vibrate', { value: vibrate, configurable: true })
  const cancel = createWebPlatform().haptics.pattern([10, 40, 14])
  expect(vibrate).toHaveBeenCalledWith([10, 40, 14])
  cancel()
  expect(vibrate).toHaveBeenLastCalledWith(0)
})

test('web documents round-trip through localStorage', async () => {
  const web = createWebPlatform()
  await web.files.writeDocument('Becoming/b.json', '{}')
  expect(await web.files.listDocuments('Becoming')).toContain('b.json')
  await web.files.deleteDocument('Becoming/b.json')
  expect(await web.files.listDocuments('Becoming')).not.toContain('b.json')
})
