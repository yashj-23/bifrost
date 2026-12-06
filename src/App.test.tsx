import { render, screen } from '@testing-library/react'
import { axe } from 'vitest-axe'
import { spawnSync } from 'node:child_process'
import App from './App'

test('renders the app name', () => {
  render(<App />)
  expect(screen.getByText('Becoming')).toBeInTheDocument()
})

test('has no axe violations', async () => {
  const { container } = render(<App />)
  expect(await axe(container)).toHaveNoViolations()
})

test('eslint blocks capacitor in domain', () => {
  const r = spawnSync('npx', ['eslint', '--stdin', '--stdin-filename', 'src/domain/x.ts'], {
    input: "import '@capacitor/core'\n",
    encoding: 'utf8',
  })
  expect(r.status).not.toBe(0)
  expect(r.stdout).toContain('no-restricted-imports')
})

test('eslint allows capacitor in platform', () => {
  const r = spawnSync('npx', ['eslint', '--stdin', '--stdin-filename', 'src/platform/x.ts'], {
    input: "import '@capacitor/core'\n",
    encoding: 'utf8',
  })
  expect(r.status).toBe(0)
})
