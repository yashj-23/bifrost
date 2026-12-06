export type NotifyPermission = 'granted' | 'denied' | 'prompt'

export interface ScheduledNotification {
  id: number
  title: string
  body: string
  at?: Date
  daily?: { hour: number; minute: number }
  extra?: Record<string, string>
}

export interface Platform {
  haptics: {
    impact(style: 'light' | 'medium'): Promise<void>
    /** Plays a vibration pattern (on, off, on... in ms). Returns a cancel function. */
    pattern(ms: number[]): () => void
  }
  notify: {
    permission(): Promise<NotifyPermission>
    request(): Promise<'granted' | 'denied'>
    schedule(items: ScheduledNotification[]): Promise<void>
    cancel(ids: number[]): Promise<void>
    onTap(cb: (extra: Record<string, string>) => void): void
    openSettings(): Promise<void>
  }
  files: {
    /** Writes under the public Documents/ folder. */
    writeDocument(path: string, text: string): Promise<void>
    /** File names in Documents/<dir>, any order. */
    listDocuments(dir: string): Promise<string[]>
    deleteDocument(path: string): Promise<void>
    /** Native: cache file + share sheet. Web: download. */
    shareText(fileName: string, text: string): Promise<void>
  }
  clipboard: { write(text: string): Promise<void> }
  lifecycle: {
    onPause(cb: () => void): void
    onResume(cb: () => void): void
    onBack(cb: () => void): void
    minimize(): Promise<void>
  }
  isNative: boolean
}

/** Splits 'A/B/c.json' into the folder and the name. */
export function splitPath(path: string): { dir: string; name: string } {
  const i = path.lastIndexOf('/')
  return i < 0 ? { dir: '', name: path } : { dir: path.slice(0, i), name: path.slice(i + 1) }
}
