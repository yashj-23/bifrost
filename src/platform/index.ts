import { Capacitor } from '@capacitor/core'
import { createNativePlatform } from './native'
import type { Platform } from './types'
import { createWebPlatform } from './web'

export type { Platform, ScheduledNotification, NotifyPermission } from './types'
export { createFakePlatform } from './fake'

let current: Platform | undefined

export function getPlatform(): Platform {
  current ??= Capacitor.isNativePlatform() ? createNativePlatform() : createWebPlatform()
  return current
}

export function setPlatformForTests(p: Platform): void {
  current = p
}
