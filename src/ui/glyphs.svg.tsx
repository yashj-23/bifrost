// The 5 growth stages of a day, copied from prototype 2's <symbol>s (plan 03 Global Constraints):
// g0 an empty day (a grey flower, like the grey dots; it was a dashed ring in the prototype), g1 a sprout, g2 two leaves, g3 a bud, g4 a full flower with a glow.
// Rendered once by App; every Glyph points at them with <use href="#gN">.

export const GROW = ['Slipped', '1 · sprout', '2 · leaves', '3 · bud', '4 · bloom'] as const

export function GlyphDefs() {
  return (
    <svg width="0" height="0" style={{ position: 'absolute' }} aria-hidden="true">
      <symbol id="g0" viewBox="0 0 24 24"><g fill="#ffffff26"><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(45 12 12)"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(90 12 12)"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(135 12 12)"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(180 12 12)"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(225 12 12)"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(270 12 12)"/><ellipse cx="12" cy="6.4" rx="2.7" ry="3.9" transform="rotate(315 12 12)"/></g><circle cx="12" cy="12" r="2.8" fill="#ffffff33"/></symbol>
      <symbol id="g1" viewBox="0 0 24 24"><ellipse cx="12" cy="20" rx="4" ry="1.2" fill="currentColor" opacity=".35"/><path d="M12 19.5v-5.5" stroke="#4ADE80" strokeWidth="1.8" strokeLinecap="round"/><path d="M12 15.2c-3.8.2-5.4-2-5.4-4.6 3.1-.2 5.4 1.6 5.4 4.6z" fill="#4ADE80"/></symbol>
      <symbol id="g2" viewBox="0 0 24 24"><ellipse cx="12" cy="20.5" rx="4.4" ry="1.2" fill="currentColor" opacity=".35"/><path d="M12 20v-10" stroke="#4ADE80" strokeWidth="1.8" strokeLinecap="round"/><path d="M12 16.6c-3.8.2-5.4-2-5.4-4.6 3.1-.2 5.4 1.6 5.4 4.6z" fill="#4ADE80"/><path d="M12 13.4c3.8.2 5.4-2 5.4-4.6-3.1-.2-5.4 1.6-5.4 4.6z" fill="#22C55E"/></symbol>
      <symbol id="g3" viewBox="0 0 24 24"><path d="M12 21.5v-9" stroke="#4ADE80" strokeWidth="1.7" strokeLinecap="round"/><path d="M12 18.6c-3.2.2-4.6-1.7-4.6-3.9 2.7-.2 4.6 1.3 4.6 3.9z" fill="#4ADE80"/><path d="M12 3c-3 1.8-4.2 4.2-4.2 6.4 0 2.4 1.9 3.9 4.2 3.9s4.2-1.5 4.2-3.9C16.2 7.2 15 4.8 12 3z" fill="currentColor"/><path d="M12 5.5v7" stroke="#ffffff59" strokeWidth="1"/><path d="M8.3 10.8c1.1 2.1 2.4 2.6 3.7 2.6s2.6-.5 3.7-2.6c-1.3.6-2.4.9-3.7.9s-2.4-.3-3.7-.9z" fill="#22C55E"/></symbol>
      <symbol id="g4" viewBox="0 0 24 24"><circle cx="12" cy="12" r="11.5" fill="currentColor" opacity=".2"/><g fill="currentColor"><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(45 12 12)"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(90 12 12)"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(135 12 12)"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(180 12 12)"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(225 12 12)"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(270 12 12)"/><ellipse cx="12" cy="5.6" rx="3.1" ry="4.4" transform="rotate(315 12 12)"/></g><circle cx="12" cy="12" r="3.4" fill="#FFC93C"/><circle cx="12" cy="12" r="1.3" fill="#B5462B"/></symbol>
    </svg>
  )
}
