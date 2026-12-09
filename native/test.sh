#!/bin/sh
# JVM tests for the native app. Usage: ./test.sh [--tests 'com.yashj.bifrost.domain.*'] — full output in build/test.log
cd "$(dirname "$0")" || exit 1
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
gradle --console=plain -q processReleaseMainManifest testDebugUnitTest "$@" > build/test.log 2>&1
code=$?
grep -E "^e: |FAILED|AssertionError|expected:|What went wrong" -A3 build/test.log | head -40
for f in app/build/test-results/testDebugUnitTest/*.xml; do grep -ho 'tests="[0-9]*" skipped="[0-9]*" failures="[0-9]*" errors="[0-9]*"' "$f"; done | awk -F'"' '{t+=$2;f+=$6;e+=$8} END {print "tests " t ", failures " f ", errors " e}'
exit $code
