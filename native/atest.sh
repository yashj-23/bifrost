#!/bin/zsh
# Device tests on the connected phone. ./atest.sh [TestClass ...]; prints "tests N failures F" and each failure.
cd "${0:A:h}"
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
adb shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1; adb shell wm dismiss-keyguard >/dev/null 2>&1
R=app/build/outputs/androidTest-results/connected/debug; rm -rf $R
args=()
[[ $# -gt 0 ]] && args=("-Pandroid.testInstrumentationRunnerArguments.class=${(j:,:)@}")
gradle -q connectedDebugAndroidTest $args > build/atest.log 2>&1
grep -E "^e:" build/atest.log | head -5
python3 - "$R" <<'PY'
import re,glob,sys
t=f=0
for p in glob.glob(sys.argv[1]+'/*.xml'):
    s=open(p).read(); m=re.search(r'tests="(\d+)" failures="(\d+)"',s)
    if m: t+=int(m[1]); f+=int(m[2])
    for m in re.finditer(r'<testcase name="([^"]+)"[^>]*>\s*<failure[^>]*>([^\n]{0,240})',s): print('FAIL',m[1],'::',m[2])
print(f'tests {t}, failures {f}'); sys.exit(1 if f or not t else 0)
PY
