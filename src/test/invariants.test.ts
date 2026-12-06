import { readFileSync } from 'node:fs'
import config from '../../capacitor.config'

test('capacitor config is pinned', () => {
  expect(config.appId).toBe('com.yashj.becoming')
  expect(config.appName).toBe('Becoming')
  expect(config.server?.hostname).toBe('localhost')
  expect(config.server?.androidScheme).toBe('https')
  expect(config.webDir).toBe('dist')
})

test('gradle keeps the app id', () => {
  const g = readFileSync('android/app/build.gradle', 'utf8')
  expect(g).toContain('applicationId "com.yashj.becoming"')
  const debug = g.slice(g.indexOf('debug {'))
  expect(debug).toMatch(/^debug \{[^}]*applicationIdSuffix "\.debug"/)
})

test('manifest permissions', () => {
  const m = readFileSync('android/app/src/main/AndroidManifest.xml', 'utf8')
  expect(m).toContain('android.permission.POST_NOTIFICATIONS')
  expect(m).toContain('android.permission.VIBRATE')
  expect(m).toContain('android:allowBackup="true"')
})
