import '@testing-library/jest-dom/vitest'
import 'fake-indexeddb/auto'
import * as axeMatchers from 'vitest-axe/matchers'
import { expect } from 'vitest'

expect.extend(axeMatchers)

// jsdom has no canvas; axe probes it for colour checks. Return null quietly.
if (typeof HTMLCanvasElement !== 'undefined') {
  HTMLCanvasElement.prototype.getContext = (() => null) as typeof HTMLCanvasElement.prototype.getContext
}
