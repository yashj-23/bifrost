// One source for the app version: package.json. Gradle mirrors versionCode() in Groovy.
import { readFileSync } from 'node:fs'

export function versionCode(semver) {
  const m = /^(\d+)\.(\d+)\.(\d+)$/.exec(semver)
  if (!m) throw new RangeError(`Not a x.y.z version: ${semver}`)
  const [major, minor, patch] = m.slice(1).map(Number)
  if (minor >= 100 || patch >= 100) throw new RangeError(`minor and patch must be < 100: ${semver}`)
  return major * 10000 + minor * 100 + patch
}

export function versionName() {
  return JSON.parse(readFileSync(new URL('../package.json', import.meta.url), 'utf8')).version
}
