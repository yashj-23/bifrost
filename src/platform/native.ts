// Android implementation over the Capacitor plugins. The only module allowed to import them.
import { App } from '@capacitor/app'
import { Clipboard } from '@capacitor/clipboard'
import { Directory, Encoding, Filesystem } from '@capacitor/filesystem'
import { Haptics, ImpactStyle } from '@capacitor/haptics'
import { LocalNotifications } from '@capacitor/local-notifications'
import { Share } from '@capacitor/share'
import type { Platform } from './types'

export function createNativePlatform(): Platform {
  const impact = (style: 'light' | 'medium') =>
    Haptics.impact({ style: style === 'light' ? ImpactStyle.Light : ImpactStyle.Medium })

  return {
    isNative: true,
    haptics: {
      impact,
      pattern(ms) {
        // Buzz at each "on" step (even index), offset by the running total.
        const timers: ReturnType<typeof setTimeout>[] = []
        let t = 0
        ms.forEach((d, i) => {
          if (i % 2 === 0) timers.push(setTimeout(() => void impact('light'), t))
          t += d
        })
        return () => timers.forEach(clearTimeout)
      },
    },
    notify: {
      async permission() {
        const { display } = await LocalNotifications.checkPermissions()
        return display === 'granted' || display === 'denied' ? display : 'prompt'
      },
      async request() { return (await LocalNotifications.requestPermissions()).display === 'granted' ? 'granted' : 'denied' },
      async schedule(items) {
        await LocalNotifications.schedule({
          notifications: items.map((n) => ({
            id: n.id,
            title: n.title,
            body: n.body,
            extra: n.extra,
            // Inexact on purpose (TECH-DESIGN 8.5): an exact alarm makes Android 12+ open the
            // "Alarms & reminders" screen on every schedule() until the user grants it.
            isExactNotification: false,
            schedule: n.daily
              ? { on: { hour: n.daily.hour, minute: n.daily.minute }, repeats: true, allowWhileIdle: true }
              : n.at ? { at: n.at, allowWhileIdle: true } : undefined,
          })),
        })
      },
      async cancel(ids) { await LocalNotifications.cancel({ notifications: ids.map((id) => ({ id })) }) },
      onTap(cb) {
        void LocalNotifications.addListener('localNotificationActionPerformed', (a) => cb((a.notification.extra ?? {}) as Record<string, string>))
      },
      async openSettings() {
        // [⚠ verify on phone] Capacitor core has no "open app settings" API. This opens the
        // exact-alarm screen on Android 12+; the UI also tells the user where the switch is.
        await LocalNotifications.changeExactNotificationSetting()
      },
    },
    files: {
      async writeDocument(path, text) {
        await Filesystem.writeFile({ directory: Directory.Documents, path, data: text, encoding: Encoding.UTF8, recursive: true })
      },
      async listDocuments(dir) {
        try {
          return (await Filesystem.readdir({ directory: Directory.Documents, path: dir })).files.map((f) => f.name)
        } catch {
          return [] // folder not made yet
        }
      },
      async deleteDocument(path) { await Filesystem.deleteFile({ directory: Directory.Documents, path }) },
      async shareText(fileName, text) {
        const { uri } = await Filesystem.writeFile({ directory: Directory.Cache, path: fileName, data: text, encoding: Encoding.UTF8 })
        await Share.share({ files: [uri] })
      },
    },
    clipboard: { async write(text) { await Clipboard.write({ string: text }) } },
    lifecycle: {
      onPause(cb) { void App.addListener('pause', cb) },
      onResume(cb) { void App.addListener('resume', cb) },
      onBack(cb) { void App.addListener('backButton', cb) },
      async minimize() { await App.minimizeApp() },
    },
  }
}
