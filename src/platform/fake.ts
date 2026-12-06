import { splitPath, type Platform } from './types'

type LifecycleEvent = 'pause' | 'resume' | 'back'

export type FakePlatform = Platform & {
  calls: { name: string; args: unknown[] }[]
  files: Map<string, string>
  fire(event: LifecycleEvent): void
  tap(extra: Record<string, string>): void
}

export function createFakePlatform(): FakePlatform {
  const calls: { name: string; args: unknown[] }[] = []
  const listeners: Record<LifecycleEvent, (() => void)[]> = { pause: [], resume: [], back: [] }
  const tapListeners: ((extra: Record<string, string>) => void)[] = []
  const rec = (name: string, args: unknown[]) => calls.push({ name, args })
  const store = new Map<string, string>()

  const files = Object.assign(store, {
    async writeDocument(path: string, text: string) { rec('files.writeDocument', [path, text]); store.set(path, text) },
    async listDocuments(dir: string) {
      rec('files.listDocuments', [dir])
      return [...store.keys()].map(splitPath).filter((p) => p.dir === dir).map((p) => p.name)
    },
    async deleteDocument(path: string) { rec('files.deleteDocument', [path]); store.delete(path) },
    async shareText(fileName: string, text: string) { rec('files.shareText', [fileName, text]) },
  })

  return {
    calls,
    files,
    isNative: false,
    fire(event) { listeners[event].forEach((cb) => cb()) },
    tap(extra) { tapListeners.forEach((cb) => cb(extra)) },
    haptics: {
      async impact(style) { rec('haptics.impact', [style]) },
      pattern(ms) { rec('haptics.pattern', [ms]); return () => rec('haptics.cancel', []) },
    },
    notify: {
      async permission() { rec('notify.permission', []); return 'granted' },
      async request() { rec('notify.request', []); return 'granted' },
      async schedule(items) { rec('notify.schedule', [items]) },
      async cancel(ids) { rec('notify.cancel', [ids]) },
      onTap(cb) { tapListeners.push(cb) },
      async openSettings() { rec('notify.openSettings', []) },
    },
    clipboard: { async write(text) { rec('clipboard.write', [text]) } },
    lifecycle: {
      onPause(cb) { listeners.pause.push(cb) },
      onResume(cb) { listeners.resume.push(cb) },
      onBack(cb) { listeners.back.push(cb) },
      async minimize() { rec('lifecycle.minimize', []) },
    },
  }
}
