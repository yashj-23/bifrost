import type { z } from 'zod'
import type {
  AppStateSchema,
  AreaSchema,
  CardSchema,
  DumpItemSchema,
  FolderSchema,
  IdentitySchema,
  RoutineSchema,
  SettingsSchema,
  StepSchema,
  TicksSchema,
} from './schema'

/** 'YYYY-MM-DD' in local time; the day starts at settings.dayStartHour. */
export type DayKey = string
export type Id = string

export type AppState = z.infer<typeof AppStateSchema>
export type Area = z.infer<typeof AreaSchema>
export type Step = z.infer<typeof StepSchema>
export type Routine = z.infer<typeof RoutineSchema>
export type Identity = z.infer<typeof IdentitySchema>
export type Ticks = z.infer<typeof TicksSchema>
export type Folder = z.infer<typeof FolderSchema>
export type Card = z.infer<typeof CardSchema>
export type DumpItem = z.infer<typeof DumpItemSchema>
export type Settings = z.infer<typeof SettingsSchema>
