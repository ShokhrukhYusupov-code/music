plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Run pinned distributions outside the Android plugin and compiler classpaths.
val qualityJava = System.getProperty("java.home")
val qualityCache = gradle.gradleUserHomeDir.resolve("music-quality")
val offlineTools = gradle.startParameter.isOffline

fun qualityTool(
    taskName: String,
    tool: String,
    version: String,
) = tasks.register<Exec>(taskName) {
    group = "verification"
    description = "Run $tool $version ($taskName)"
    environment("JAVA_HOME", qualityJava)
    commandLine("bash", "scripts/quality.sh", taskName, tool, version, qualityCache, offlineTools)
}

qualityTool("detekt", "detekt", libs.versions.detekt.get())
qualityTool("ktlintCheck", "ktlint", libs.versions.ktlint.get())
qualityTool("ktlintFormat", "ktlint", libs.versions.ktlint.get())
qualityTool("dependencyCheckUpdate", "owasp", libs.versions.owasp.get())
qualityTool("dependencyCheckAnalyze", "owasp", libs.versions.owasp.get()).configure {
    dependsOn(":app:stageSecurityDependencies")
    mustRunAfter("dependencyCheckUpdate")
}

tasks.register("qualityCheck") {
    group = "verification"
    description = "Check Kotlin, Android lint and debug unit tests"
    dependsOn("detekt", "ktlintCheck", ":app:lintDebug", ":app:testDebugUnitTest")
}
