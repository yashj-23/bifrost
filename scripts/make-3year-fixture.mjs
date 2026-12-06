// Writes the backup fixtures used by src/domain/backup.test.ts (TECH-DESIGN §4.4, §4.6):
//   backup-3year.json        20 identities × 1,095 days of random ticks + 10 small JPEG photos (about 1 MB)
//   backup-valid.json        the frozen v1 seed with one PNG photo
//   backup-newer.json        made by a newer app (schemaVersion 99)
//   backup-not-bifrost.json  someone else's JSON file
//   backup-bad-photo.json    one good photo and one that is not a JPEG/PNG data URL
// Deterministic: the same output on every run. Run: node scripts/make-3year-fixture.mjs
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const FIXTURES = resolve(dirname(fileURLToPath(import.meta.url)), '../tests/fixtures')
const base = JSON.parse(readFileSync(resolve(FIXTURES, 'state-v1.json'), 'utf8'))

// 8×8 images made with `sips` from a plain icon.
const JPEG = 'data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAASABIAAD/4QBMRXhpZgAATU0AKgAAAAgAAYdpAAQAAAABAAAAGgAAAAAAA6ABAAMAAAABAAEAAKACAAQAAAABAAAACKADAAQAAAABAAAACAAAAAD/7QA4UGhvdG9zaG9wIDMuMAA4QklNBAQAAAAAAAA4QklNBCUAAAAAABDUHYzZjwCyBOmACZjs+EJ+/8AAEQgACAAIAwEiAAIRAQMRAf/EAB8AAAEFAQEBAQEBAAAAAAAAAAABAgMEBQYHCAkKC//EALUQAAIBAwMCBAMFBQQEAAABfQECAwAEEQUSITFBBhNRYQcicRQygZGhCCNCscEVUtHwJDNicoIJChYXGBkaJSYnKCkqNDU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVmZ2hpanN0dXZ3eHl6g4SFhoeIiYqSk5SVlpeYmZqio6Slpqeoqaqys7S1tre4ubrCw8TFxsfIycrS09TV1tfY2drh4uPk5ebn6Onq8fLz9PX29/j5+v/EAB8BAAMBAQEBAQEBAQEAAAAAAAABAgMEBQYHCAkKC//EALURAAIBAgQEAwQHBQQEAAECdwABAgMRBAUhMQYSQVEHYXETIjKBCBRCkaGxwQkjM1LwFWJy0QoWJDThJfEXGBkaJicoKSo1Njc4OTpDREVGR0hJSlNUVVZXWFlaY2RlZmdoaWpzdHV2d3h5eoKDhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uLj5OXm5+jp6vLz9PX29/j5+v/bAEMABAQEBAQEBgQEBgkGBgYJDAkJCQkMDwwMDAwMDxIPDw8PDw8SEhISEhISEhUVFRUVFRkZGRkZHBwcHBwcHBwcHP/bAEMBBAUFBwcHDAcHDB0UEBQdHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHR0dHf/dAAQAAf/aAAwDAQACEQMRAD8A+sBH4p/4STyy0P8AZnl7toil8/fu/v8A3evfOMDoDXU+XqH92T8zWx/zEf8Atj/7NV2hRtfUzS1bP//Z'
const PNG = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAgAAAAICAYAAADED76LAAAAAXNSR0IArs4c6QAAAERlWElmTU0AKgAAAAgAAYdpAAQAAAABAAAAGgAAAAAAA6ABAAMAAAABAAEAAKACAAQAAAABAAAACKADAAQAAAABAAAACAAAAACVhHtSAAAA9klEQVQYGU2PsUoDQRRF33szsxNNslkwYKFYSBAsRIiFiIUWNimsgn+QT7D3A/wQW62ChbVgIYJI1IBFCIKI6JLo7uzMvJHt9sJpzqkudno9XTN6FUkEqCywx1ybKZWRScSPxPOZo7/Gc/JjR/VUsmqWTVqpeC/w/L5pWwfbL6fTvhknG/EdDZc+5UPby4mDYrBg91/Rn8e5SD7CosAvNXPLxQn/wpjWJERDpttvB9fkRRrp6B1FuOLLlSdsWSVlAWIClJ9luwOf3nQjb7sS7QWQazhHhDuHx20r9CZTyAJjR2TooEZvoHxdGTOqHAPYOuqvl1TlP+y5ZQCNuaXQAAAAAElFTkSuQmCC'

const EXPORTED_AT = '2026-12-07T09:00:00.000Z'
const backup = (state, photos, extra = {}) => ({
  app: 'bifrost',
  schemaVersion: 1,
  exportedAt: EXPORTED_AT,
  appVersion: '0.1.1',
  ...extra,
  state,
  photos,
})

// mulberry32: a small seeded PRNG so the fixture never changes between runs.
function rng(seed) {
  let a = seed >>> 0
  return () => {
    a = (a + 0x6d2b79f5) >>> 0
    let t = a
    t = Math.imul(t ^ (t >>> 15), t | 1)
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61)
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}

const dayKey = (ms) => new Date(ms).toISOString().slice(0, 10)

function threeYear() {
  const rand = rng(20261207)
  const template = base.identities[0]
  const areaIds = base.areas.map((a) => a.id)
  const DAYS = 1095
  const end = Date.UTC(2026, 11, 6)
  const days = Array.from({ length: DAYS }, (_, i) => dayKey(end - (DAYS - 1 - i) * 86_400_000))

  const identities = []
  const checkins = {}
  const photos = {}
  for (let i = 0; i < 20; i++) {
    const id = base.identities[i]?.id ?? `three${String(i).padStart(5, '0')}` // seed ids first: cards link to them
    const photoId = i < 10 ? `photo${String(i).padStart(5, '0')}` : null
    if (photoId) photos[photoId] = JPEG
    identities.push({
      ...structuredClone(template),
      id,
      name: `Identity ${i + 1}`,
      areaId: areaIds[i % areaIds.length],
      photoId,
      onHome: i < 4,
      order: i,
    })
    const log = {}
    for (const d of days) log[d] = [rand() < 0.7, rand() < 0.6, rand() < 0.5, rand() < 0.4]
    checkins[id] = log
  }
  return backup({ ...base, identities, checkins }, photos)
}

function write(name, doc) {
  writeFileSync(resolve(FIXTURES, name), JSON.stringify(doc) + '\n')
}

const withPhoto = (state, id) => ({
  ...state,
  identities: state.identities.map((x, i) => (i === 0 ? { ...x, photoId: id } : x)),
})

write('backup-3year.json', threeYear())
write('backup-valid.json', backup(withPhoto(base, 'photo00001'), { photo00001: PNG }))
write('backup-newer.json', backup({ ...base, schemaVersion: 99 }, {}, { schemaVersion: 99 }))
write('backup-not-bifrost.json', { app: 'notes-app', version: 3, items: [{ id: 1, text: 'hello' }] })
write(
  'backup-bad-photo.json',
  backup(
    {
      ...base,
      identities: base.identities.map((x, i) => (i === 0 ? { ...x, photoId: 'photo00001' } : i === 1 ? { ...x, photoId: 'photo00002' } : x)),
    },
    { photo00001: JPEG, photo00002: 'data:image/gif;base64,R0lGODlhAQABAAAAACw=' },
  ),
)
