import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { AppStateSchema } from './schema'
import { createSeed } from './seed'

// Local 09:00, so the day key is 2026-12-07 in any timezone.
const NOW = new Date(2026, 11, 7, 9, 0)
const FIXTURE = resolve(__dirname, '../../tests/fixtures/state-v1.json')

describe('createSeed', () => {
  it('seed parses with the schema', () => {
    expect(() => AppStateSchema.parse(createSeed(NOW))).not.toThrow()
  })

  it('seed counts', () => {
    const s = createSeed(NOW)
    expect(s.areas).toHaveLength(4)
    expect(s.identities).toHaveLength(5)
    expect(s.routines).toHaveLength(5)
    const overview = s.folders.filter((f) => f.section === 'overview')
    expect(overview.map((f) => f.kind).sort()).toEqual(['notes', 'priorities'])
    expect(s.folders.filter((f) => f.section === 'playbook')).toHaveLength(4)
    expect(s.folders).toHaveLength(6)
    expect(s.priorities).toHaveLength(3)
    expect(s.dump).toHaveLength(4)
  })

  it('no history', () => {
    const s = createSeed(NOW)
    expect(s.checkins).toEqual({})
    expect(s.routineLog).toEqual({})
  })

  it('colours are unique', () => {
    const s = createSeed(NOW)
    const colors = [
      ...s.areas.filter((a) => !a.archived),
      ...s.identities.filter((i) => !i.archived),
      ...s.routines.filter((r) => !r.archived),
      ...s.folders,
    ].map((x) => x.color.toUpperCase())
    expect(new Set(colors).size).toBe(colors.length)
  })

  it('exactly 4 onHome identities', () => {
    const s = createSeed(NOW)
    expect(s.identities.filter((i) => i.onHome)).toHaveLength(4)
    expect(s.identities.slice(0, 4).every((i) => i.onHome)).toBe(true)
  })

  it('every pinAreaIds id exists, and every card identityId exists or is null', () => {
    const s = createSeed(NOW)
    const areaIds = new Set(s.areas.map((a) => a.id))
    const identityIds = new Set(s.identities.map((i) => i.id))
    for (const c of s.cards) {
      if (c.pinAreaIds !== 'all') for (const id of c.pinAreaIds) expect(areaIds.has(id)).toBe(true)
      if (c.identityId !== null) expect(identityIds.has(c.identityId)).toBe(true)
    }
    expect(s.cards.some((c) => c.identityId !== null)).toBe(true)
    expect(s.cards.some((c) => Array.isArray(c.pinAreaIds) && c.pinAreaIds.length > 0)).toBe(true)
  })

  it('ports the prototype content', () => {
    const s = createSeed(NOW)
    const study = s.areas.find((a) => a.name === 'Study')!
    expect(study.keywords).toEqual(['chapter', 'exam', 'pyq', 'revise', 'study'])
    const studySteps = s.steps.filter((x) => x.areaId === study.id).sort((a, b) => a.order - b.order)
    expect(studySteps).toHaveLength(7)
    expect(studySteps[0]).toMatchObject({ text: 'Open Chapter 1, solve question 1', doneOn: '2026-12-06' })
    expect(studySteps.slice(1).every((x) => x.doneOn === null)).toBe(true)
    expect(s.steps.filter((x) => x.doneOn !== null)).toHaveLength(1)
    const engineer = s.identities.find((i) => i.name === 'Independent Engineer')!
    expect(engineer.lists.drop).toEqual(['Fear of looking stupid', 'Panic when nothing works'])
    const rulesFolder = s.folders.find((f) => f.name === 'Rules')!
    const rules = s.cards.filter((c) => c.folderId === rulesFolder.id)
    expect(rules).toHaveLength(6)
    expect(rules.find((c) => c.text === 'Phone goes in the other room before I study.')!.pinAreaIds).toEqual([study.id])
    expect(s.priorities.map((p) => s.areas.find((a) => a.id === p.areaId)!.name)).toEqual(['Study', 'Coding', 'Gym'])
  })

  it('fixture', () => {
    // Frozen v1 fixture: written once, never edited after release.
    if (!existsSync(FIXTURE)) {
      mkdirSync(dirname(FIXTURE), { recursive: true })
      writeFileSync(FIXTURE, JSON.stringify(createSeed(new Date('2026-12-07T09:00:00.000Z')), null, 2) + '\n')
    }
    const fixture: unknown = JSON.parse(readFileSync(FIXTURE, 'utf8'))
    expect(() => AppStateSchema.parse(fixture)).not.toThrow()
  })
})
