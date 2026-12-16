// Root build: declares plugin versions once; modules apply them through convention plugins.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

// Everything a change must pass before it merges, except device tests.
tasks.register("verifyAll") {
    group = "verification"
    description = "Lint, static analysis and all JVM-hosted tests."
    dependsOn(subprojects.map { "${it.path}:check" })
}
