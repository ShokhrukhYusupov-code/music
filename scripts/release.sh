#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
signing=${MUSIC_SIGNING_DIR:-$HOME/.android/music-release}
[[ -s "$signing/music.p12" && -s "$signing/password" ]] || {
    echo "Missing release credentials" >&2
    exit 1
}
./gradlew --dependency-verification strict --no-configuration-cache --max-workers=2 "$@" :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
bash scripts/verify-release.sh
