// Browser stand-in for dev and Playwright. Documents live in localStorage (dev only).
import { splitPath, type Platform } from './types'

const DOC_PREFIX = 'becoming-doc:'

export function createWebPlatform(): Platform {
  const onVisibility = (state: DocumentVisibilityState, cb: () => void) =>
    document.addEventListener('visibilitychange', () => { if (document.visibilityState === state) cb() })

  return {
    isNative: false,
    haptics: {
      async impact(style) { navigator.vibrate?.(style === 'light' ? 10 : 20) },
      pattern(ms) {
        navigator.vibrate?.(ms)
        return () => { navigator.vibrate?.(0) }
      },
    },
    notify: {
      async permission() { return 'granted' },
      async request() { return 'granted' },
      async schedule(items) { console.info('[web] notify.schedule', items.map((i) => i.id)) },
      async cancel(ids) { console.info('[web] notify.cancel', ids) },
      onTap() {},
      async openSettings() {},
    },
    files: {
      async writeDocument(path, text) { localStorage.setItem(DOC_PREFIX + path, text) },
      async listDocuments(dir) {
        return Object.keys(localStorage)
          .filter((k) => k.startsWith(DOC_PREFIX))
          .map((k) => splitPath(k.slice(DOC_PREFIX.length)))
          .filter((p) => p.dir === dir)
          .map((p) => p.name)
      },
      async deleteDocument(path) { localStorage.removeItem(DOC_PREFIX + path) },
      async shareText(fileName, text) {
        const url = URL.createObjectURL(new Blob([text], { type: 'application/json' }))
        const a = Object.assign(document.createElement('a'), { href: url, download: fileName })
        a.click()
        setTimeout(() => URL.revokeObjectURL(url), 1000)
      },
    },
    clipboard: { async write(text) { await navigator.clipboard.writeText(text) } },
    lifecycle: {
      onPause(cb) { onVisibility('hidden', cb) },
      onResume(cb) { onVisibility('visible', cb) },
      onBack() {},
      async minimize() {},
    },
  }
}
