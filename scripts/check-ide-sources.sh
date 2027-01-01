#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/ide-probe
probe=$(mktemp -d "$PWD/build/ide-probe/source.XXXXXXXX")
mkdir "$probe/gradle"
cp gradle/verification-metadata.xml "$probe/gradle/"
touch "$probe/settings.gradle"
cat > "$probe/build.gradle" <<'GRADLE'
repositories {
    gradlePluginPortal { content { includeGroup 'org.gradle.toolchains' } }
    mavenCentral { content { includeGroup 'org.jetbrains.kotlin' } }
}
configurations { ideSources }
dependencies {
    ideSources('org.gradle.toolchains:foojay-resolver:1.0.0:sources@jar') { transitive = false }
    ideSources('org.jetbrains.kotlin:kotlin-stdlib:2.4.21:sources@jar') { transitive = false }
    ideSources('org.jetbrains.kotlin:kotlin-reflect:2.4.21:sources@jar') { transitive = false }
}
tasks.register('verifySources') {
    doLast {
        def archives = configurations.ideSources.files
        assert archives.size() == 3
        archives.each { println it.name }
    }
}
GRADLE
./gradlew -p "$probe" --dependency-verification strict --no-configuration-cache "$@" verifySources
