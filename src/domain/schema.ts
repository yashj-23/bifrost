import { z } from 'zod'

// Structural schema only: types and shapes, never text limits (TECH-DESIGN §3.4, §4.2).
// Every object uses Zod's default behaviour: unknown keys are stripped.

const Id = z.string()
const DayKey = z.string()
const Color = z.string()
const IsoTime = z.string()

export const AreaSchema = z.object({
  id: Id,
  name: z.string(),
  color: Color,
  icon: z.string(),
  keywords: z.array(z.string()),
  archived: z.boolean(),
  createdAt: IsoTime,
})

export const StepSchema = z.object({
  id: Id,
  areaId: Id,
  text: z.string(),
  order: z.number(),
  doneOn: DayKey.nullable(),
  origin: z.enum(['leftNote', 'smaller']).optional(),
  activeFrom: DayKey.optional(),
})

export const RoutineSchema = z.object({
  id: Id,
  name: z.string(),
  color: Color,
  days: z.array(z.number().int().min(0).max(6)),
  order: z.number(),
  archived: z.boolean(),
  createdAt: IsoTime,
})

export const IdentitySchema = z.object({
  id: Id,
  name: z.string(),
  areaId: Id,
  color: Color,
  iam: z.string(),
  lists: z.object({
    thought: z.array(z.string()),
    choice: z.array(z.string()),
    behavior: z.array(z.string()),
    feel: z.array(z.string()),
    drop: z.array(z.string()),
  }),
  photoId: Id.nullable(),
  onHome: z.boolean(),
  order: z.number(),
  archived: z.boolean(),
  createdAt: IsoTime,
})

/** Thought, Choice, Behavior, Feeling. */
export const TicksSchema = z.tuple([z.boolean(), z.boolean(), z.boolean(), z.boolean()])

export const FolderSchema = z.object({
  id: Id,
  section: z.enum(['overview', 'playbook']),
  name: z.string(),
  color: Color,
  icon: z.string(),
  kind: z.enum(['notes', 'priorities', 'cards']),
  order: z.number(),
  /** The folder it sits inside, or null at the top of its section (schema 2). */
  parentId: Id.nullable(),
})

export const CardSchema = z.object({
  id: Id,
  folderId: Id,
  text: z.string(),
  identityId: Id.nullable(),
  pinAreaIds: z.union([z.array(Id), z.literal('all')]),
  lastPinnedOn: DayKey.nullable(),
  lastPlannedOn: DayKey.nullable(),
  order: z.number(),
  createdAt: IsoTime,
})

export const DumpItemSchema = z.object({
  id: Id,
  text: z.string(),
  type: z.enum(['Task', 'Idea', 'Worry', 'Note', 'Question']),
  createdAt: IsoTime,
})

const HhMm = z.string()

export const SettingsSchema = z.object({
  sound: z.boolean(),
  volume: z.number().min(0).max(1),
  vibration: z.boolean(),
  dayStartHour: z.number().int().min(0).max(23),
  streakMinTicks: z.union([z.literal(1), z.literal(2), z.literal(3), z.literal(4)]),
  dailyCount: z.number().int().min(0),
  ritualUntilHour: z.number().int().min(0).max(24),
  reminders: z.object({ morning: HhMm.nullable(), night: HhMm.nullable() }),
  autoBackup: z.boolean(),
  lastBackupAt: IsoTime.nullable(),
  todoTab: z.enum(['areas', 'dump']),
  streakMode: z.enum(['dots', 'flowers']),
})

export const AppStateSchema = z.object({
  schemaVersion: z.literal(2),
  createdAt: IsoTime,
  areas: z.array(AreaSchema),
  steps: z.array(StepSchema),
  routines: z.array(RoutineSchema),
  routineLog: z.record(Id, z.array(DayKey)),
  identities: z.array(IdentitySchema),
  checkins: z.record(Id, z.record(DayKey, TicksSchema)),
  priorities: z.array(z.object({ areaId: Id, line: z.string() })),
  folders: z.array(FolderSchema),
  cards: z.array(CardSchema),
  dump: z.array(DumpItemSchema),
  dailyPlan: z.array(z.object({ day: DayKey, cardIds: z.array(Id) })),
  pinSeen: z.record(Id, DayKey),
  ritual: z.object({ doneOn: DayKey.nullable(), day: DayKey.nullable(), areaIds: z.array(Id) }),
  settings: SettingsSchema,
})

export const DEFAULT_SETTINGS: z.infer<typeof SettingsSchema> = {
  sound: true,
  volume: 0.9,
  vibration: true,
  dayStartHour: 4,
  streakMinTicks: 1,
  dailyCount: 3,
  ritualUntilHour: 12,
  reminders: { morning: '08:00', night: '21:30' },
  autoBackup: true,
  lastBackupAt: null,
  todoTab: 'areas',
  streakMode: 'flowers',
}
