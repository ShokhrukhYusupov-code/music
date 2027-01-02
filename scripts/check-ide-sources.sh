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
    ivy {
        name = 'Gradle distributions'
        url = uri('https://services.gradle.org/distributions/')
        patternLayout { artifact '[artifact]-[revision]-[classifier].[ext]' }
        metadataSources { artifact() }
        content { includeModule 'gradle', 'gradle' }
    }
    gradlePluginPortal { content { includeGroup 'org.gradle.toolchains' } }
    mavenCentral()
}
configurations { ideSources }
def kotlinPlugins = [
    'compose-compiler-gradle-plugin', 'fus-statistics-gradle-plugin',
    'kotlin-gradle-plugin', 'kotlin-gradle-plugin-api', 'kotlin-serialization'
]
dependencies {
    kotlinPlugins.each { plugin ->
        ideSources("org.jetbrains.kotlin:${plugin}:2.4.20:gradle96-sources@jar") { transitive = false }
    }
    ideSources("gradle:gradle:${gradle.gradleVersion}:src@zip") { transitive = false }
    ideSources('org.gradle.toolchains:foojay-resolver:1.0.0:sources@jar') { transitive = false }
    ideSources('org.jetbrains.kotlin:kotlin-stdlib:2.4.21:sources@jar') { transitive = false }
    ideSources('org.jetbrains.kotlin:kotlin-reflect:2.4.21:sources@jar') { transitive = false }
}
// Resolve each version separately so conflict resolution cannot skip older Javadocs.
def metadata = new groovy.xml.XmlSlurper().parse(file('gradle/verification-metadata.xml'))
def docs = metadata.components.component.findAll { component ->
    component.artifact.any { it.@name.text().endsWith('-javadoc.jar') }
}.collect { component ->
    def coordinate = "${component.@group}:${component.@name}:${component.@version}:javadoc@jar"
    configurations.detachedConfiguration(dependencies.create(coordinate))
}
tasks.register('verifySources') {
    doLast {
        def archives = configurations.ideSources.files
        assert archives.size() == 4 + kotlinPlugins.size()
        archives.each { println it.name }
        assert !docs.empty
        docs.each { println it.singleFile.name }
    }
}
GRADLE
./gradlew -p "$probe" --dependency-verification strict --no-configuration-cache "$@" verifySources
