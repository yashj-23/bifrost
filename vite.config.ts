import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import pkg from './package.json' with { type: 'json' }

export default defineConfig({
  plugins: [react()],
  // Fonts stay files: the CSP has no data: for fonts.
  build: { assetsInlineLimit: (file) => (file.endsWith('.woff2') ? false : undefined) },
  define: { 'import.meta.env.APP_VERSION': JSON.stringify(pkg.version) },
})
