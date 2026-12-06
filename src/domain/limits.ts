/** Max characters as the user sees them (TECH-DESIGN §3.4). Enforced where text enters, never on load. */
export const LIMITS = { line: 100, iam: 120, card: 280, name: 32 } as const

const segmenter = new Intl.Segmenter(undefined, { granularity: 'grapheme' })

function graphemes(s: string): string[] {
  return Array.from(segmenter.segment(s), (x) => x.segment)
}

/** Characters as the user sees them: grapheme clusters, so a ZWJ family emoji, a flag or 'स्ते' each count as one. */
export function graphemeCount(s: string): number {
  return graphemes(s).length
}

/** Cuts `s` to `max` characters as the user sees them (grapheme clusters), never splitting an emoji, flag or conjunct. */
export function clampText(s: string, max: number): { text: string; cut: boolean } {
  const segs = graphemes(s)
  if (segs.length <= max) return { text: s, cut: false }
  return { text: segs.slice(0, max).join(''), cut: true }
}
