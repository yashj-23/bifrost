// PINNED FOREVER: changing appId, hostname or androidScheme hides all saved data (TECH-DESIGN §4.1).
import type { CapacitorConfig } from '@capacitor/cli'

const config: CapacitorConfig = {
  appId: 'com.yashj.bifrost',
  appName: 'Bifrost',
  webDir: 'dist',
  server: { hostname: 'localhost', androidScheme: 'https' },
}

export default config
