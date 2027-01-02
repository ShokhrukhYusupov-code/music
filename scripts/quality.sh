#!/usr/bin/env bash
set -euo pipefail
task=$1 tool=$2 version=$3 cache=$4 offline=$5
# Digests from Maven Central (.sha256) and the publishers' GitHub release assets.
case "$tool-$version" in
  detekt-1.23.8)
    url="https://repo.maven.apache.org/maven2/io/gitlab/arturbosch/detekt/detekt-cli/$version/detekt-cli-$version-all.jar"
    sha=3afe89a11120303c73c9bdda3d8fe558dd9070a6937d27819ddc04b275381245 ;;
  ktlint-2.0.0)
    url="https://github.com/ktlint/ktlint/releases/download/$version/ktlint"
    sha=863fb449dff3d682a28eef9d00efec86e7da80228a413a11d235eda7472478e5 ;;
  owasp-13.1.0)
    url="https://github.com/dependency-check/DependencyCheck/releases/download/v$version/dependency-check-$version-release.zip"
    sha=978733c2db2c55f60638deb2ea35f5dd05873e8417f408493f1e54aa7b4a525d ;;
  *) echo "Unpinned tool: $tool-$version" >&2; exit 1 ;;
esac

out="build/reports/$tool"
mkdir -p "$cache" "$out"
bin="$cache/$tool-$version"
tmp=$(mktemp -d "$cache/run.XXXXXXXX")
trap 'rm -rf "$tmp"' EXIT
verify() { printf '%s  %s\n' "$sha" "$1" | sha256sum -c -; }
if [[ ! -f "$bin" ]]; then
  [[ $offline == false ]] || { echo "Missing offline tool: $bin" >&2; exit 1; }
  curl --proto '=https' --proto-redir '=https' -fsSL --retry 2 "$url" -o "$tmp/download"
  verify "$tmp/download"
  mv "$tmp/download" "$bin"
fi
verify "$bin"
export PATH="$JAVA_HOME/bin:$PATH"
case "$task" in
  detekt)
    java -jar "$bin" --input app/src --config config/detekt.yml --base-path "$PWD" \
      --excludes '**/build/**,**/generated/**' \
      --report "html:$out/index.html" --report "xml:$out/issues.xml" ;;
  ktlint*)
    flags=()
    if [[ $task == ktlintFormat ]]; then flags+=(-F); fi
    java -jar "$bin" "${flags[@]}" --reporter="checkstyle,output=$out/issues.xml" \
      --reporter="html,output=$out/index.html" 'app/src/**/*.kt' '*.gradle.kts' 'app/*.gradle.kts' \
      '!**/generated/**' '!**/build/**' ;;
  dependencyCheck*)
    [[ $offline == false ]] || { echo 'OWASP requires an online update' >&2; exit 1; }
    unzip -q "$bin" -d "$tmp"
    args=(--data "$cache/nvd-$version" --nvdValidForHours 4)
    if [[ -n ${NVD_API_KEY:-} ]]; then
      [[ $NVD_API_KEY =~ ^[a-zA-Z0-9-]+$ ]] || exit 1
      printf 'nvd.api.key=%s\n' "$NVD_API_KEY" > "$tmp/nvd.properties"
      unset NVD_API_KEY
      args+=(-P "$tmp/nvd.properties")
    else
      args+=(--nvdApiDelay 10000)
    fi
    if [[ $task == dependencyCheckUpdate ]]; then
      args+=(--updateonly)
    else
      args+=(--project Music --scan app/build/security/runtime --zipExtensions aar --format HTML --format JSON --out "$out")
    fi
    # The CLI may continue with partial data even when its update fails.
    bash "$tmp/dependency-check/bin/dependency-check.sh" "${args[@]}" 2>&1 | tee "$tmp/scan.log"
    if grep -Ei 'Error updating|Unable to update|using local data instead' "$tmp/scan.log" >&2; then
      echo "Dependency data incomplete. Do not use this report for release decisions." >&2
      exit 1
    fi ;;
esac
