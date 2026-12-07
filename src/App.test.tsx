import { render, screen } from '@testing-library/react'
import { axe } from 'vitest-axe'
import { spawnSync } from 'node:child_process'
import App from './App'

test('renders the app name', () => {
  render(<App />)
  expect(screen.getByText('Bifrost')).toBeInTheDocument()
})

test('has no axe violations', async () => {
  const { container } = render(<App />)
  expect(await axe(container)).toHaveNoViolations()
})

// v0.2.2: making the AudioContext froze a slow phone for ~150 ms. Not at start-up (the intro), not on the first sound
// (the first zoom): just after the intro, or at the first touch if that comes sooner.
describe('warming the sound', () => {
  let made: number
  beforeEach(() => {
    made = 0
    vi.useFakeTimers()
    vi.stubGlobal('AudioContext', function () { made++; throw new Error('no audio in tests') })
  })
  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  test('waits for the intro to end', () => {
    render(<App />)
    expect(made).toBe(0)
    vi.advanceTimersByTime(2500)
    expect(made).toBe(0)
    vi.advanceTimersByTime(200)
    expect(made).toBe(1)
  })

  test('or happens at the first touch', () => {
    render(<App />)
    document.body.dispatchEvent(new Event('pointerdown', { bubbles: true }))
    expect(made).toBe(1)
  })
})

function lint(file: string, source: string) {
  return spawnSync('npx', ['eslint', '--stdin', '--stdin-filename', file], { input: source, encoding: 'utf8' })
}

// TECH-DESIGN §2: domain stays pure; screens never touch native code or persistence.
test.each([
  ['src/domain/x.ts', "import '@capacitor/core'"],
  ['src/domain/x.ts', "import 'react'"],
  ['src/domain/x.ts', "import 'zustand'"],
  ['src/domain/x.ts', "import '../platform'"],
  ['src/domain/x.ts', "import '../platform/native'"],
  ['src/domain/x.ts', "import '../store'"],
  ['src/domain/x.ts', "import '../store/persist'"],
  ['src/screens/X.tsx', "import '@capacitor/core'"],
  ['src/screens/X.tsx', "import '../store/persist'"],
  ['src/ui/X.tsx', "import '../store/persist'"],
])('eslint blocks %s: %s', (file, source) => {
  const r = lint(file, source + '\n')
  expect(r.status).not.toBe(0)
  expect(r.stdout).toContain('no-restricted-imports')
})

test.each([
  ['src/platform/x.ts', "import '@capacitor/core'"],
  ['src/screens/X.tsx', "import '../store'"],
])('eslint allows %s: %s', (file, source) => {
  expect(lint(file, source + '\n').status).toBe(0)
})
