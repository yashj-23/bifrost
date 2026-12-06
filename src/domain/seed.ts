import { addDays, dayKey } from './dates'
import { newId } from './ids'
import { PALETTE } from './palette'
import { DEFAULT_SETTINGS } from './schema'
import type { AppState, Area, Card, Folder, Identity, Routine, Step } from './types'

// First-run content, ported from design/prototype2/index.html (AREAS, IDS, CUE, ROUT, RULES, NOTES, PRIO, DUMP).

const AREAS = [
  { key: 'study', n: 'Study', c: '#3B82F6', ic: 'book', steps: ['Open Chapter 1, solve question 1', 'Make 5 flash cards', 'Explain it out loud once'], later: ['Chapter 1 exercises', 'Solve 2023 PYQ paper', 'Revise formulas sheet', 'Chapter 2 reading'], done: 1, rule: 'Phone goes in the other room before I study.', keywords: ['chapter', 'exam', 'pyq', 'revise', 'study'] },
  { key: 'coding', n: 'Coding', c: '#8B5CF6', ic: 'code', steps: ['Fix the login bug', 'Write my guess before asking AI', 'Push one commit'], later: ['Add a settings screen', 'Read about indexes'], done: 0, rule: 'No AI until I write my own guess.', keywords: ['code', 'bug', 'commit', 'app', 'deploy'] },
  { key: 'gym', n: 'Gym', c: '#F97316', ic: 'gym', steps: ['Leg day: 4 × 10 squats', 'Stretch 10 minutes'], later: ['Book a form check'], done: 0, rule: 'Gym bag packed the night before.', keywords: ['gym', 'workout', 'squat', 'run', 'stretch'] },
  { key: 'friends', n: 'Friends', c: '#EC4899', ic: 'users', steps: ['Call Rahul at 7 pm'], later: ['Plan Sunday cricket'], done: 0, rule: 'Reply to messages after work, not during.', keywords: ['call', 'message', 'meet', 'birthday'] },
] as const

type Cue = { 'Thought cues': string[]; Choices: string[]; Behaviors: string[]; 'Feel instead': string[]; 'Old emotions to drop': string[] }

const IDS: { n: string; area: string; c: string; iam: string; cue: Cue }[] = [
  { n: 'Independent Engineer', area: 'coding', c: '#8B5CF6', iam: 'I am a software engineer who solves problems on my own.', cue: { 'Thought cues': ['What do I know so far?', 'Bugs are puzzles, not proof I\'m bad'], Choices: ['My guess before AI', 'Read the error message fully'], Behaviors: ['Code 25 min, mood or not', 'Push one commit a day'], 'Feel instead': ['Curious, not scared'], 'Old emotions to drop': ['Fear of looking stupid', 'Panic when nothing works'] } },
  { n: 'Focused Student', area: 'study', c: '#3B82F6', iam: 'I am a student who starts before I feel ready.', cue: { 'Thought cues': ['Starting is the hard part, not the work'], Choices: ['Open the book before the phone'], Behaviors: ['Study 25 min, then a break'], 'Feel instead': ['Calm and steady'], 'Old emotions to drop': ['Guilt about yesterday'] } },
  { n: 'Calm Learner', area: 'study', c: '#06B6D4', iam: 'I am a learner who stays calm when it gets hard.', cue: { 'Thought cues': ['Hard means I am learning'], Choices: ['Slow down instead of quitting'], Behaviors: ['Re-read once, then try again'], 'Feel instead': ['Patient with myself'], 'Old emotions to drop': ['Shame when I don\'t get it fast'] } },
  { n: 'Strong Body', area: 'gym', c: '#F97316', iam: 'I am someone who shows up for my body.', cue: { 'Thought cues': ['Showing up is the workout'], Choices: ['Gym bag over the snooze button'], Behaviors: ['Warm up, then the first set'], 'Feel instead': ['Proud of the effort'], 'Old emotions to drop': ['Comparing myself to others'] } },
  { n: 'Good Friend', area: 'friends', c: '#EC4899', iam: 'I am a friend people can count on.', cue: { 'Thought cues': ['People remember who checked in'], Choices: ['Reply today, not "later"'], Behaviors: ['One message or call a day'], 'Feel instead': ['Warm and present'], 'Old emotions to drop': ['Awkward about the long gap'] } },
]

const ROUT: [string, string][] = [['Water 2 L', '#22D3EE'], ['Morning sunlight', '#FACC15'], ['Read 10 pages', '#A78BFA'], ['Walk 20 min', '#34D399'], ['No reels before noon', '#F472B6']]

const OVERVIEW: { n: string; c: string; icon: string; kind: Folder['kind'] }[] = [
  { n: 'Priorities', c: '#F59E0B', icon: 'star', kind: 'priorities' },
  { n: 'Notes', c: '#A78BFA', icon: 'note', kind: 'notes' },
]

const RULES: { n: string; c: string; icon: string; cards: string[] }[] = [
  { n: 'Environment', c: '#14B8A6', icon: 'home', cards: ['Work at the desk, never on the bed.', 'Phone in another room while studying.', 'Water bottle filled before I sit down.'] },
  { n: 'Past mistakes', c: '#F59E0B', icon: 'mist', cards: ['I planned 10 tasks and did none. Max 3.', 'I waited to feel ready. Start before ready.'] },
  { n: 'Knowledge', c: '#60A5FA', icon: 'bulb', cards: ['Same thoughts lead to the same choices.', 'Identity grows from small votes, daily.', 'Never miss twice.'] },
  { n: 'Rules', c: '#E879F9', icon: 'rule', cards: ['If I open my phone in study time, it goes in the other room.', 'No coding with AI before my own guess.'] },
]
/** The prototype pins playbook card i to ['Study', 'All areas', 'Coding'][i % 3]. */
const PIN_CYCLE = ['study', 'all', 'coding'] as const

const NOTES = [
  { t: 'Engineers I admire debug calmly. Copy that.', tag: 'Independent Engineer' },
  { t: 'Exam dates: maths 2 Jan, physics 5 Jan.', tag: 'General' },
  { t: 'My best study time is 7 to 9 am.', tag: 'Focused Student' },
]
const PRIO = [
  { area: 'study', line: 'Exam in 3 weeks. Chapter 1 first.' },
  { area: 'coding', line: 'Ship the login fix this week.' },
  { area: 'gym', line: '4 days a week, legs included.' },
]
const DUMP: { t: string; type: 'Task' | 'Idea' | 'Worry' | 'Note' | 'Question' }[] = [
  { t: 'Buy a new notebook', type: 'Task' },
  { t: 'App idea: streaks for water', type: 'Idea' },
  { t: 'Did I reply to Rahul?', type: 'Worry' },
  { t: 'Ask sir how chapter 4 is marked', type: 'Question' },
]

/**
 * Keeps each prototype colour on its first use; a repeat takes the first palette
 * colour that nothing in the seed wants, so seeded colours never repeat (§3.3).
 */
function uniqueColors(wanted: string[]): string[] {
  const taken = new Set(wanted.map((c) => c.toUpperCase()))
  const seen = new Set<string>()
  return wanted.map((c) => {
    const key = c.toUpperCase()
    if (!seen.has(key)) {
      seen.add(key)
      return c
    }
    const free = PALETTE.find((p) => !taken.has(p))!
    taken.add(free)
    return free
  })
}

/** The first-run document: the prototype's content, with no history (TECH-DESIGN §3.2). */
export function createSeed(now: Date): AppState {
  const createdAt = now.toISOString()
  const yesterday = addDays(dayKey(now, DEFAULT_SETTINGS.dayStartHour), -1)

  const colors = uniqueColors([
    ...AREAS.map((a) => a.c),
    ...IDS.map((i) => i.c),
    ...ROUT.map(([, c]) => c),
    ...OVERVIEW.map((f) => f.c),
    ...RULES.map((f) => f.c),
  ])
  const nextSeedColor = () => colors.shift()!

  const areaId = new Map<string, string>()
  const areas: Area[] = AREAS.map((a) => {
    const id = newId()
    areaId.set(a.key, id)
    return { id, name: a.n, color: nextSeedColor(), icon: a.ic, keywords: [...a.keywords], archived: false, createdAt }
  })

  const steps: Step[] = AREAS.flatMap((a) =>
    [...a.steps, ...a.later].map((text, order) => ({
      id: newId(),
      areaId: areaId.get(a.key)!,
      text,
      order,
      doneOn: order < a.done ? yesterday : null,
    })),
  )

  const identities: Identity[] = IDS.map((d, order) => ({
    id: newId(),
    name: d.n,
    areaId: areaId.get(d.area)!,
    color: nextSeedColor(),
    iam: d.iam,
    lists: {
      thought: [...d.cue['Thought cues']],
      choice: [...d.cue.Choices],
      behavior: [...d.cue.Behaviors],
      feel: [...d.cue['Feel instead']],
      drop: [...d.cue['Old emotions to drop']],
    },
    photoId: null,
    onHome: order < 4,
    order,
    archived: false,
    createdAt,
  }))

  const routines: Routine[] = ROUT.map(([name], order) => ({
    id: newId(),
    name,
    color: nextSeedColor(),
    days: [0, 1, 2, 3, 4, 5, 6],
    order,
    archived: false,
    createdAt,
  }))

  const overview: Folder[] = OVERVIEW.map((f, order) => ({
    id: newId(), section: 'overview', name: f.n, color: nextSeedColor(), icon: f.icon, kind: f.kind, order,
  }))
  const playbook: Folder[] = RULES.map((f, order) => ({
    id: newId(), section: 'playbook', name: f.n, color: nextSeedColor(), icon: f.icon, kind: 'cards', order,
  }))

  const card = (folderId: string, text: string, order: number, extra: Partial<Card> = {}): Card => ({
    id: newId(),
    folderId,
    text,
    identityId: null,
    pinAreaIds: [],
    lastPinnedOn: null,
    lastPlannedOn: null,
    order,
    createdAt,
    ...extra,
  })
  const pinOf = (i: number): Card['pinAreaIds'] => {
    const p = PIN_CYCLE[i % 3]!
    return p === 'all' ? 'all' : [areaId.get(p)!]
  }

  const notesFolder = overview.find((f) => f.kind === 'notes')!
  const noteCards = NOTES.map((n, order) =>
    card(notesFolder.id, n.t, order, { identityId: identities.find((i) => i.name === n.tag)?.id ?? null }),
  )
  const playbookCards = playbook.flatMap((f, fi) => {
    const own = RULES[fi]!.cards.map((t, i) => card(f.id, t, i, { pinAreaIds: pinOf(i) }))
    if (f.name !== 'Rules') return own
    const areaRules = AREAS.map((a, i) => card(f.id, a.rule, own.length + i, { pinAreaIds: [areaId.get(a.key)!] }))
    return [...own, ...areaRules]
  })

  return {
    schemaVersion: 1,
    createdAt,
    areas,
    steps,
    routines,
    routineLog: {},
    identities,
    checkins: {},
    priorities: PRIO.map((p) => ({ areaId: areaId.get(p.area)!, line: p.line })),
    folders: [...overview, ...playbook],
    cards: [...noteCards, ...playbookCards],
    dump: DUMP.map((d) => ({ id: newId(), text: d.t, type: d.type, createdAt })),
    dailyPlan: [],
    pinSeen: {},
    ritual: { doneOn: null, day: null, areaIds: [] },
    settings: { ...DEFAULT_SETTINGS, reminders: { ...DEFAULT_SETTINGS.reminders } },
  }
}
