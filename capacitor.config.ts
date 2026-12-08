// PINNED FOREVER: changing appId, hostname or androidScheme hides all saved data (TECH-DESIGN §4.1).
import type { CapacitorConfig } from '@capacitor/cli'

// BIFROST_LIVE=1 is only for the "Bifrost Dev" phone probe (debug build, id com.yashj.bifrost.debug, built by
// .github/workflows/preview.yml): it loads the app from the Mac over `adb reverse tcp:4173 tcp:4173`, so a motion
// fix is one reload, not a new APK. Release builds never set it.
const live = process.env.BIFROST_LIVE === '1'

const config: CapacitorConfig = {
  appId: 'com.yashj.bifrost',
  appName: 'Bifrost',
  webDir: 'dist',
  server: live ? { url: 'http://localhost:4173', cleartext: true } : { hostname: 'localhost', androidScheme: 'https' },
}

export default config
