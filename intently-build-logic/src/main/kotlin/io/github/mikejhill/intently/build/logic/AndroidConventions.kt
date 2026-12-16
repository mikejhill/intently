package io.github.mikejhill.activityworkbench.build.logic

import com.android.build.api.dsl.CompileOptions
import com.android.build.api.dsl.Lint
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

internal val Project.javaVersion: JavaVersion
    get() = JavaVersion.toVersion(libs.version("jvmTarget"))

internal fun Project.configureJavaCompatibility(options: CompileOptions) {
    options.sourceCompatibility = javaVersion
    options.targetCompatibility = javaVersion
}

/**
 * Android Lint is strict everywhere: any warning fails the build. Only checks that nag about
 * newer dependency or SDK versions are disabled, because those depend on the date, not the code.
 */
internal fun configureStrictLint(lint: Lint) {
    lint.warningsAsErrors = true
    lint.abortOnError = true
    lint.checkReleaseBuilds = true
    lint.checkDependencies = true
    // SARIF feeds GitHub code scanning in CI.
    lint.sarifReport = true
    lint.disable +=
        setOf(
            "GradleDependency",
            "NewerVersionAvailable",
            "AndroidGradlePluginVersion",
            "OldTargetApi",
            "ObsoleteSdkInt",
        )
}

/** JVM-hosted Android tests: Robolectric for framework behaviour, JUnit 4 as Robolectric requires. */
internal fun Project.addAndroidUnitTestDependencies() {
    tasks.withType<Test>().configureEach {
        // Robolectric's SDK 36 shadows reach into JDK internals for shared-memory file descriptors.
        jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED", "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED")
        // Robolectric forks are memory-hungry; modules already test in parallel with each other.
        maxParallelForks = 1
        maxHeapSize = "2g"
    }
    dependencies {
        add("testImplementation", libs.library("junit4"))
        add("testImplementation", libs.library("robolectric"))
        add("testImplementation", libs.library("androidx-test-core"))
        add("testImplementation", libs.library("androidx-test-ext-junit"))
        add("testImplementation", libs.library("kotlinx-coroutines-test"))
        add("testImplementation", libs.library("turbine"))
        add("testImplementation", libs.library("kotlin-test-junit"))
    }
}
