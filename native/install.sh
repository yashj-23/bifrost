#!/bin/zsh
# Builds the release APK, installs it on the phone, compiles it ahead of time, and opens it.
cd "${0:A:h}"
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
gradle -q assembleRelease 2>&1 | grep -v "^w:" | tail -3
adb install -r app/build/outputs/apk/release/app-release.apk >/dev/null && adb shell cmd package compile -m speed -f com.yashj.bifrost.next >/dev/null
adb shell am start -S -n com.yashj.bifrost.next/com.yashj.bifrost.MainActivity >/dev/null
