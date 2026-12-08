// The Playbook's daily plan: a few cards a day, every card coming back in turn (plan 04).
import { addDays } from './dates'
import { childFolders, topFolders } from './folders'
import type { AppState, Card, DayKey, Folder } from './types'

/** Every Playbook card in folder order: a folder's own cards, then its sub-folders' cards, depth first. */
export function playbookCards(s: AppState): Card[] {
  const out: Card[] = []
  const walk = (folders: Folder[]) => {
    for (const f of folders) {
      out.push(...s.cards.filter((c) => c.folderId === f.id).sort((a, b) => a.order - b.order))
      walk(childFolders(s, f.id))
    }
  }
  walk(topFolders(s, 'playbook'))
  return out
}

/**
 * Keeps days already planned (minus deleted cards), drops past days, and fills each
 * missing day from today on with `settings.dailyCount` cards: never-planned first,
 * then the longest unseen. Picked cards get that day stamped, so the next day moves on.
 */
export function planDays(s: AppState, today: DayKey, days = 7): AppState {
  const live = new Set(s.cards.map((c) => c.id))
  const kept = s.dailyPlan
    .filter((p) => p.day >= today)
    .map((p) => ({ ...p, cardIds: p.cardIds.filter((id) => live.has(id)) }))
  const stamp = new Map<string, DayKey>()
  const plan = []
  for (let i = 0; i < days; i++) {
    const day = addDays(today, i)
    const have = kept.find((p) => p.day === day)
    if (have) { plan.push(have); continue }
    const seen = (c: Card) => stamp.get(c.id) ?? c.lastPlannedOn ?? ''
    // Stable sort keeps folder and card order among equally old cards.
    const picked = playbookCards(s)
      .sort((a, b) => (seen(a) < seen(b) ? -1 : seen(a) > seen(b) ? 1 : 0))
      .slice(0, s.settings.dailyCount)
    for (const c of picked) stamp.set(c.id, day)
    plan.push({ day, cardIds: picked.map((c) => c.id) })
  }
  return {
    ...s,
    dailyPlan: plan,
    cards: stamp.size ? s.cards.map((c) => (stamp.has(c.id) ? { ...c, lastPlannedOn: stamp.get(c.id)! } : c)) : s.cards,
  }
}

/** Today's planned cards, skipping any deleted since. */
export function todaysCards(s: AppState, today: DayKey): Card[] {
  const ids = s.dailyPlan.find((p) => p.day === today)?.cardIds ?? []
  return ids.flatMap((id) => s.cards.find((c) => c.id === id) ?? [])
}
