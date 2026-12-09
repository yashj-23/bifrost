#!/bin/zsh
# Device tests on the connected phone. ./atest.sh [TestClass ...] (none = all); prints "tests N, failures F" and each
# failure, and exits non-zero on any failure. AGP runs only the first of a comma list, so classes run one at a time.
cd "${0:A:h}"
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
adb shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1; adb shell wm dismiss-keyguard >/dev/null 2>&1
R=app/build/outputs/androidTest-results/connected/debug
OUT=build/atest-results; rm -rf $OUT; mkdir -p $OUT
: > build/atest.log
run() {
  rm -rf $R
  gradle -q connectedDebugAndroidTest "$@" >> build/atest.log 2>&1
  for f in $R/*.xml(N); do cp "$f" "$OUT/$RANDOM-${f:t}"; done
}
if [[ $# -eq 0 ]]; then run; else for c in "$@"; do run "-Pandroid.testInstrumentationRunnerArguments.class=$c"; done; fi
grep -E "^e:" build/atest.log | head -5
python3 - "$OUT" <<'PY'
import re,glob,sys
t=f=0
for p in glob.glob(sys.argv[1]+'/*.xml'):
    s=open(p).read(); t+=s.count('<testcase '); f+=s.count('<failure')
    for m in re.finditer(r'<testcase name="([^"]+)"[^>]*>\s*<failure[^>]*>([^\n]{0,240})',s): print('FAIL',m[1],'::',m[2])
print(f'tests {t}, failures {f}'); sys.exit(1 if f or not t else 0)
PY
