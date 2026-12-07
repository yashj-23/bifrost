import type { Feedback } from './feedback'

/** A Feedback that does nothing: the default before the app wires the real one, and in tests. */
export const silentFeedback: Feedback = { play: () => {}, hold: () => () => {}, warm: () => {} }
