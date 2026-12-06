import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { buildBackup, readBackup } from './backup'
import { createSeed } from './seed'

const NOW = new Date(2026, 11, 7, 9, 0)
const fixture = (name: string) => readFileSync(resolve(__dirname, '../../tests/fixtures', name), 'utf8')

describe('buildBackup / readBackup', () => {
  it('round trip', async () => {
    const seed = createSeed(NOW)
    const text = buildBackup(seed, {}, NOW, '0.1.1')
    const file = JSON.parse(text)
    expect(file).toMatchObject({ app: 'bifrost', schemaVersion: 1, exportedAt: NOW.toISOString(), appVersion: '0.1.1', photos: {} })
    const r = await readBackup(text)
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.state).toEqual(seed)
    expect(r.notes).toEqual([])
    expect(r.preview).toEqual({ areas: 4, identities: 5, checkins: 0, since: null })
  })

  it('reads the valid fixture with its photo as a Blob', async () => {
    const r = await readBackup(fixture('backup-valid.json'))
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.notes).toEqual([])
    expect(Object.keys(r.photos)).toEqual(['photo00001'])
    expect(r.photos.photo00001).toBeInstanceOf(Blob)
    expect(r.photos.photo00001?.type).toBe('image/png')
    expect(r.state.identities[0]?.photoId).toBe('photo00001')
  })

  it('rejects too big', async () => {
    expect(await readBackup('x'.repeat(31 * 1024 * 1024))).toEqual({ ok: false, error: 'too-big' })
  })

  it('rejects not-json', async () => {
    expect(await readBackup('{"app": "bifrost", ')).toEqual({ ok: false, error: 'not-json' })
  })

  it('rejects not-bifrost', async () => {
    expect(await readBackup(fixture('backup-not-bifrost.json'))).toEqual({ ok: false, error: 'not-bifrost' })
  })

  it('rejects newer', async () => {
    expect(await readBackup(fixture('backup-newer.json'))).toEqual({ ok: false, error: 'newer' })
  })

  it('rejects a bifrost file whose state cannot be repaired as invalid', async () => {
    const text = JSON.stringify({ app: 'bifrost', schemaVersion: 1, exportedAt: '', appVersion: '', state: 'garbage', photos: {} })
    expect(await readBackup(text)).toEqual({ ok: false, error: 'invalid' })
  })

  it('drops a bad photo with a note', async () => {
    const r = await readBackup(fixture('backup-bad-photo.json'))
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.notes).toContain('Dropped 1 broken photo')
    expect(Object.keys(r.photos)).toEqual(['photo00001'])
    expect(r.photos.photo00001?.type).toBe('image/jpeg')
    expect(r.state.identities[0]?.photoId).toBe('photo00001')
    expect(r.state.identities[1]?.photoId).toBeNull()
  })

  it('drops a photo over 2 MB or that is not base64', async () => {
    const seed = createSeed(NOW)
    seed.identities[0]!.photoId = 'big'
    seed.identities[1]!.photoId = 'junk'
    // valid JPEG magic, 2 MB + 1 byte: only the size rule can reject it
    const big = 'data:image/jpeg;base64,' + Buffer.concat([Buffer.from([0xff, 0xd8, 0xff]), Buffer.alloc(2 * 1024 * 1024 - 2, 0)]).toString('base64')
    const r = await readBackup(buildBackup(seed, { big, junk: 'data:image/png;base64,%%%not base64%%%' }, NOW, '0.1.1'))
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.notes).toContain('Dropped 2 broken photos')
    expect(r.photos).toEqual({})
    expect(r.state.identities[0]?.photoId).toBeNull()
    expect(r.state.identities[1]?.photoId).toBeNull()
  })

  it('keeps a JPEG of exactly 2 MB', async () => {
    const seed = createSeed(NOW)
    seed.identities[0]!.photoId = 'edge'
    const edge = 'data:image/jpeg;base64,' + Buffer.concat([Buffer.from([0xff, 0xd8, 0xff]), Buffer.alloc(2 * 1024 * 1024 - 3, 0)]).toString('base64')
    const r = await readBackup(buildBackup(seed, { edge }, NOW, '0.1.1'))
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.notes.some((n) => n.startsWith('Dropped'))).toBe(false)
    expect(r.photos.edge?.size).toBe(2 * 1024 * 1024)
    expect(r.photos.edge?.type).toBe('image/jpeg')
    expect(r.state.identities[0]?.photoId).toBe('edge')
  })

  it('strips unknown keys and cuts long text with notes', async () => {
    const seed = createSeed(NOW)
    const doc = JSON.parse(buildBackup(seed, {}, NOW, '0.1.1'))
    doc.state.evil = '<script>'
    doc.state.areas[0].extra = 1
    doc.state.steps[0].text = 'a'.repeat(150)
    doc.state.identities[0].iam = 'b'.repeat(200)
    const r = await readBackup(JSON.stringify(doc))
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.state).not.toHaveProperty('evil')
    expect(r.state.areas[0]).not.toHaveProperty('extra')
    expect(r.state.steps[0]?.text).toBe('a'.repeat(100))
    expect(r.state.identities[0]?.iam).toBe('b'.repeat(120))
    expect(r.notes).toContain('Shortened 2 long lines')
  })

  it('imports the 3-year fixture', async () => {
    const text = fixture('backup-3year.json')
    const t0 = performance.now()
    const r = await readBackup(text)
    const ms = performance.now() - t0
    expect(r.ok).toBe(true)
    if (!r.ok) return
    expect(r.preview.identities).toBe(20)
    expect(r.preview.checkins).toBe(21900)
    expect(r.preview.areas).toBe(4)
    expect(r.preview.since).toBe('2023-12-08')
    expect(Object.keys(r.photos)).toHaveLength(10)
    expect(r.notes).toEqual([])
    expect(ms).toBeLessThan(2000)
  })
})
