package io.github.mikejhill.activityworkbench.build.logic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Android library module (an adapter or feature): Robolectric unit tests and strict lint. */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        with(target) {
            pluginManager.apply(libs.pluginId("android-library"))

            extensions.configure<LibraryExtension> {
                compileSdk = libs.version("compileSdk").toInt()
                defaultConfig {
                    minSdk = libs.version("minSdk").toInt()
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                configureJavaCompatibility(compileOptions)
                testOptions {
                    unitTests {
                        isIncludeAndroidResources = true
                    }
                }
                configureStrictLint(lint)
            }

            configureKotlinCompiler(ApiStrictness.EXPLICIT)
            configureQuality()
            addAndroidUnitTestDependencies()
        }
}
