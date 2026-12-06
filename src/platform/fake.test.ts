import { createFakePlatform } from './fake'

test('fake records calls and stores files', async () => {
  const p = createFakePlatform()
  await p.files.writeDocument('Becoming/a.json', 'x')
  expect(p.files.get('Becoming/a.json')).toBe('x')
  expect(await p.files.listDocuments('Becoming')).toEqual(['a.json'])
  expect(p.calls).toContainEqual({ name: 'files.writeDocument', args: ['Becoming/a.json', 'x'] })
})

test('fake lists only direct children of a folder', async () => {
  const p = createFakePlatform()
  await p.files.writeDocument('Becoming/a.json', 'x')
  await p.files.writeDocument('Other/b.json', 'y')
  await p.files.deleteDocument('Becoming/a.json')
  expect(await p.files.listDocuments('Becoming')).toEqual([])
  expect(await p.files.listDocuments('Other')).toEqual(['b.json'])
})

test('fake fires lifecycle', () => {
  const p = createFakePlatform()
  const cb = vi.fn()
  p.lifecycle.onPause(cb)
  p.fire('pause')
  expect(cb).toHaveBeenCalledTimes(1)
})

test('fake delivers notification taps', () => {
  const p = createFakePlatform()
  const cb = vi.fn()
  p.notify.onTap(cb)
  p.tap({ route: 'home' })
  expect(cb).toHaveBeenCalledWith({ route: 'home' })
})
