import { readFileSync } from 'node:fs'
import config from '../../capacitor.config'

test('capacitor config is pinned', () => {
  expect(config.appId).toBe('com.yashj.bifrost')
  expect(config.appName).toBe('Bifrost')
  expect(config.server?.hostname).toBe('localhost')
  expect(config.server?.androidScheme).toBe('https')
  expect(config.webDir).toBe('dist')
})

test('gradle keeps the app id', () => {
  const g = readFileSync('android/app/build.gradle', 'utf8')
  expect(g).toContain('applicationId "com.yashj.bifrost"')
  const debug = g.slice(g.indexOf('debug {'))
  expect(debug).toMatch(/^debug \{[^}]*applicationIdSuffix "\.debug"/)
})

test('manifest permissions', () => {
  const m = readFileSync('android/app/src/main/AndroidManifest.xml', 'utf8')
  expect(m).toContain('android.permission.POST_NOTIFICATIONS')
  expect(m).toContain('android.permission.VIBRATE')
  expect(m).toContain('android:allowBackup="true"')
})

test('app names: release "Bifrost", debug "Bifrost Dev", without resValue', () => {
  const main = readFileSync('android/app/src/main/res/values/strings.xml', 'utf8')
  const debug = readFileSync('android/app/src/debug/res/values/strings.xml', 'utf8')
  expect(main).toContain('<string name="app_name">Bifrost</string>')
  expect(debug).toContain('<string name="app_name">Bifrost Dev</string>')
  // AGP 9 disables custom resource values by default; resValue breaks the build.
  expect(readFileSync('android/app/build.gradle', 'utf8')).not.toContain('resValue')
})

test('no exact-alarm permission: reminders are inexact (TECH-DESIGN 8.5)', () => {
  const m = readFileSync('android/app/src/main/AndroidManifest.xml', 'utf8')
  // The plugin's own manifest adds SCHEDULE_EXACT_ALARM; ours must strip it.
  expect(m).toMatch(/<uses-permission android:name="android\.permission\.SCHEDULE_EXACT_ALARM"\s+tools:node="remove"\s*\/>/)
  expect(m).toContain('xmlns:tools="http://schemas.android.com/tools"')
})
