package io.github.mikejhill.activityworkbench.build.logic

import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.reporter.ReporterType

/** The shared `libs` version catalog. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

internal fun VersionCatalog.pluginId(alias: String): String = findPlugin(alias).get().get().pluginId

/** How strictly the Kotlin compiler treats a module's public surface. */
internal enum class ApiStrictness {
    /** Library modules: every public declaration must state its visibility and type. */
    EXPLICIT,

    /** Leaf modules (the app): nothing is consumed downstream, so explicit API adds noise. */
    RELAXED,
}

/** Strict compiler settings shared by every Kotlin module. */
internal fun Project.configureKotlinCompiler(strictness: ApiStrictness) {
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.version("jvmTarget")))
            allWarningsAsErrors.set(true)
            progressiveMode.set(true)
            freeCompilerArgs.addAll("-Xjsr305=strict", "-Xconsistent-data-class-copy-visibility")
            if (strictness == ApiStrictness.EXPLICIT && !name.contains("Test", ignoreCase = true)) {
                freeCompilerArgs.add("-Xexplicit-api=strict")
            }
        }
    }
}

/** Static analysis (detekt) and formatting (ktlint with Compose rules) for every module. */
internal fun Project.configureQuality() {
    pluginManager.apply(libs.pluginId("detekt"))
    pluginManager.apply(libs.pluginId("ktlint"))

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        parallel.set(true)
    }

    extensions.configure<KtlintExtension> {
        version.set(libs.version("ktlint"))
        android.set(true)
        ignoreFailures.set(false)
        reporters {
            reporter(ReporterType.PLAIN)
            reporter(ReporterType.SARIF)
        }
        filter {
            exclude { it.file.path.contains("generated") }
        }
    }

    dependencies {
        add("ktlintRuleset", libs.library("compose-rules-ktlint"))
    }
}
