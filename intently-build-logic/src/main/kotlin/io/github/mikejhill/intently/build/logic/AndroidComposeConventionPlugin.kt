package io.github.mikejhill.activityworkbench.build.logic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.findByType

/** Adds Jetpack Compose to an Android module that already applies an Activity Workbench Android convention. */
class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-compose"))

            extensions.findByType<LibraryExtension>()?.buildFeatures?.compose = true
            extensions.findByType<ApplicationExtension>()?.buildFeatures?.compose = true

            dependencies {
                val bom = platform(libs.library("androidx-compose-bom"))
                add("implementation", bom)
                add("testImplementation", bom)
                add("androidTestImplementation", bom)
                add("implementation", libs.library("androidx-compose-ui"))
                add("implementation", libs.library("androidx-compose-material3"))
                add("implementation", libs.library("androidx-compose-material-icons-core"))
                add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-compose-ui-tooling-preview"))
                add("debugImplementation", libs.library("androidx-compose-ui-tooling"))
                add("debugImplementation", libs.library("androidx-compose-ui-test-manifest"))
                add("testImplementation", libs.library("androidx-compose-ui-test-junit4"))
                // Compose's Robolectric idling goes through Espresso; older Espresso breaks on SDK 36.
                add("testImplementation", libs.library("androidx-test-espresso-core"))
            }
        }
}
