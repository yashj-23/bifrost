import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import pkg from './package.json' with { type: 'json' }

export default defineConfig({
  plugins: [react()],
  define: { 'import.meta.env.APP_VERSION': JSON.stringify(pkg.version) },
})
