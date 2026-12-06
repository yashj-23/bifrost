// Transient UI types held in the store's `ui` slice (never saved).
export type SheetSpec = { kind: string; props?: unknown }
export type Toast = { id: string; text: string; action?: { label: string; run: () => void } }
