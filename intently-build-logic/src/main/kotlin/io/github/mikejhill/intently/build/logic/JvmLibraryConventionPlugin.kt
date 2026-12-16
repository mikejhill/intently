package io.github.mikejhill.activityworkbench.build.logic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * Pure Kotlin/JVM module: no Android framework on the classpath, JUnit Jupiter tests,
 * explicit API mode and the shared quality gates.
 */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-jvm"))

            extensions.configure<KotlinJvmProjectExtension> {
                jvmToolchain(libs.version("jvmTarget").toInt())
            }
            configureKotlinCompiler(ApiStrictness.EXPLICIT)
            configureQuality()

            dependencies {
                add("testImplementation", platform(libs.library("junit-bom")))
                add("testImplementation", libs.library("junit-jupiter"))
                add("testImplementation", libs.library("kotlinx-coroutines-test"))
                add("testImplementation", libs.library("turbine"))
                add("testImplementation", libs.library("kotlin-test-junit5"))
                add("testRuntimeOnly", libs.library("junit-platform-launcher"))
            }

            tasks.withType<Test>().configureEach {
                useJUnitPlatform()
            }
        }
}
