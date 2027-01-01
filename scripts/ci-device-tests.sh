#!/usr/bin/env bash
# Ephemeral, isolated Android SDK for GitHub's Linux runner only.
set -euo pipefail
: "${ANDROID_HOME:?}"
: "${RUNNER_TEMP:?}"
[[ "${GITHUB_ACTIONS:-}" == true && "${RUNNER_OS:-}" == Linux ]] || exit 1
api=${1:?Pass an Android API level}
[[ "$api" =~ ^[0-9]+$ ]] || exit 1
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd-$api"
mkdir -p "$ANDROID_AVD_HOME"
tag=default
# The default API 28 image requires a separate preview license.
if [[ "$api" == 28 ]]; then tag=google_apis; fi
image="system-images;android-$api;$tag;x86_64"
tools="$ANDROID_HOME/cmdline-tools/latest/bin"
"$tools/sdkmanager" emulator platform-tools "$image"
"$tools/avdmanager" create avd --name "music-$api" --package "$image" <<<no
adb="$ANDROID_HOME/platform-tools/adb"
export ANDROID_SERIAL=emulator-5554
"$ANDROID_HOME/emulator/emulator" -avd "music-$api" -port 5554 -no-window -no-audio \
    -no-boot-anim -no-snapshot -gpu swiftshader_indirect >"$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
timeout 180 "$adb" wait-for-device || { tail -50 "$RUNNER_TEMP/emulator.log"; exit 1; }
for attempt in {1..120}; do
    if [[ $("$adb" shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then break; fi
    sleep 2
done
[[ $("$adb" shell getprop sys.boot_completed | tr -d '\r') == 1 ]]
[[ $("$adb" shell getprop ro.build.version.sdk | tr -d '\r') == "$api" ]]
"$adb" shell input keyevent 82
"$adb" install app/build/outputs/apk/debug/app-debug.apk
"$adb" install app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
"$adb" shell am instrument -w com.example.music.test/androidx.test.runner.AndroidJUnitRunner | tee "$RUNNER_TEMP/instrumentation.log"
grep -Eq '^OK \([1-9][0-9]* tests?\)' "$RUNNER_TEMP/instrumentation.log"
