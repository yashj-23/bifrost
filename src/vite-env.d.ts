/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** package.json version, injected by vite.config.ts `define`. */
  readonly APP_VERSION: string
}
