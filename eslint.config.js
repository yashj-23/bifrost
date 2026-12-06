import js from '@eslint/js'
import globals from 'globals'
import reactHooks from 'eslint-plugin-react-hooks'
import tseslint from 'typescript-eslint'

const capacitor = { group: ['@capacitor/*'], message: 'Native calls go through src/platform (TECH-DESIGN §2).' }

export default tseslint.config(
  { ignores: ['dist', 'android', 'design', 'coverage', 'playwright-report', 'test-results', '.superpowers'] },
  {
    extends: [js.configs.recommended, ...tseslint.configs.recommended],
    files: ['**/*.{ts,tsx,js,mjs}'],
    languageOptions: { ecmaVersion: 2023, globals: { ...globals.browser, ...globals.node } },
    plugins: { 'react-hooks': reactHooks },
    rules: { ...reactHooks.configs.recommended.rules },
  },
  {
    files: ['src/domain/**'],
    rules: {
      'no-restricted-imports': ['error', {
        paths: ['react', 'zustand'],
        patterns: [capacitor, { group: ['**/store', '**/store/**', '**/platform', '**/platform/**'], message: 'Domain code stays pure (TECH-DESIGN §2).' }],
      }],
    },
  },
  {
    files: ['src/screens/**', 'src/ui/**', 'src/nav/**'],
    rules: {
      'no-restricted-imports': ['error', {
        patterns: [capacitor, { group: ['**/store/persist', '**/store/persist.*'], message: 'Screens never touch persistence directly.' }],
      }],
    },
  },
)
