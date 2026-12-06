import { LocalNotifications } from '@capacitor/local-notifications'
import { createNativePlatform } from './native'

vi.mock('@capacitor/local-notifications', () => ({
  LocalNotifications: { schedule: vi.fn(async () => ({ notifications: [] })) },
}))

test('notifications are inexact, so Android never sends the user to the exact-alarm screen', async () => {
  await createNativePlatform().notify.schedule([
    { id: 1, title: 't', body: 'b', at: new Date(2030, 0, 1) },
    { id: 2, title: 't', body: 'b', daily: { hour: 8, minute: 0 } },
  ])
  const arg = vi.mocked(LocalNotifications.schedule).mock.calls[0]![0]
  expect(arg.notifications).toHaveLength(2)
  for (const n of arg.notifications) {
    expect(n.schedule?.allowWhileIdle).toBe(true)
    expect(n.isExactNotification).toBe(false)
  }
})
