/** Max characters as the user sees them (TECH-DESIGN §3.4). Enforced where text enters, never on load. */
export const LIMITS = { line: 100, iam: 120, card: 280, name: 32 } as const

/** Cuts `s` to `max` characters, counting each code point (so an emoji) as one. */
export function clampText(s: string, max: number): { text: string; cut: boolean } {
  const chars = [...s]
  if (chars.length <= max) return { text: s, cut: false }
  return { text: chars.slice(0, max).join(''), cut: true }
}
