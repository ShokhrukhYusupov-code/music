#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export LC_ALL=C
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
expected=5c495816b98c2a9614f0a072290c97dad3de55b805a37246fae8d5ef37d3a69e
apk=app/build/outputs/apk/release/app-release.apk
bundle=app/build/outputs/bundle/release/app-release.aab
certs=$("$sdk/build-tools/37.0.0/apksigner" verify --print-certs "$apk")
actual=$(awk '/certificate SHA-256 digest:/ {print $NF}' <<< "$certs")
[[ "$actual" == "$expected" ]] || { echo 'Unexpected APK signer'; exit 1; }
echo "APK verified $actual"
report=$(jarsigner -J-Duser.language=en -verify "$bundle")
grep -q 'jar verified\.' <<< "$report"
if grep -q 'unsigned entries' <<< "$report"; then exit 1; fi
actual=$(keytool -J-Duser.language=en -printcert -jarfile "$bundle" | awk '/SHA256:/ {print $2}' | tr -d ':' | tr A-F a-f)
[[ "$actual" == "$expected" ]] || { echo 'Unexpected bundle signer'; exit 1; }
echo "AAB verified $actual"
for package in "$apk" "$bundle"; do
    files=$(unzip -Z1 "$package")
    if grep -Ei '\.(mp3|jks|p12|keystore)$' <<< "$files"; then
        echo "Unexpected bundled file" >&2
        exit 1
    fi
done
