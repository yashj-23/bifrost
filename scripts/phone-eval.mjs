// Evaluates a JS expression in "Bifrost Dev" on the USB phone and prints the JSON result. Dev tool only.
import { _android as android } from '@playwright/test'
const [device] = await android.devices()
const page = await (await device.webView({ pkg: 'com.yashj.bifrost.debug' })).page()
console.log(JSON.stringify(await page.evaluate(process.argv[2]), null, 1))
await device.close()
