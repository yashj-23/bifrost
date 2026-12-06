import { useEffect, useRef, useState } from 'react'
import type { IDBPDatabase } from 'idb'
import { getPlatform, type ScheduledNotification } from '../platform'
import { increment, openCounterDb, readCount } from './counter'

const TEST_FILE = 'Becoming/skeleton-test.json'
const LABELS = ['Vibrate', 'Notify in 10 s', 'Write backup file', 'Share', 'Copy', 'Tick'] as const
type Label = (typeof LABELS)[number]

function testNotification(): ScheduledNotification {
  return { id: 999, title: 'Becoming', body: 'Skeleton test notification', at: new Date(Date.now() + 10_000) }
}

export function Skeleton() {
  const [count, setCount] = useState<number | null>(null)
  const [status, setStatus] = useState('')
  const db = useRef<IDBPDatabase | null>(null)

  useEffect(() => {
    let alive = true
    void openCounterDb().then(async (d) => {
      db.current = d
      const n = await readCount(d)
      if (alive) setCount(n)
    })
    return () => { alive = false }
  }, [])

  async function handle(label: Label) {
    const p = getPlatform()
    try {
      switch (label) {
        case 'Vibrate': p.haptics.pattern([10, 40, 14]); break
        case 'Notify in 10 s':
          if ((await p.notify.request()) !== 'granted') throw new Error('permission denied')
          await p.notify.schedule([testNotification()])
          break
        case 'Write backup file':
          await p.files.writeDocument(TEST_FILE, JSON.stringify({ skeleton: true, at: new Date().toISOString() }))
          break
        case 'Share': await p.files.shareText('skeleton-test.json', '{"skeleton":true}'); break
        case 'Copy': await p.clipboard.write('Becoming skeleton'); break
        case 'Tick': if (db.current) setCount(await increment(db.current)); break
      }
      setStatus(`${label}: ok`)
    } catch (e) {
      setStatus(`${label}: failed (${e instanceof Error ? e.message : String(e)})`)
    }
  }

  return (
    <main>
      <h1>Becoming</h1>
      <p>v{import.meta.env.APP_VERSION}</p>
      <p>Count: <span data-testid="count">{count ?? '…'}</span></p>
      <ul>
        {LABELS.map((label) => (
          <li key={label}><button type="button" onClick={() => void handle(label)}>{label}</button></li>
        ))}
      </ul>
      <p role="status">{status}</p>
    </main>
  )
}
