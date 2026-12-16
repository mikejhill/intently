package io.github.mikejhill.activityworkbench.build.logic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** The single application module: the composition root that wires adapters to use cases. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit =
        with(target) {
            pluginManager.apply(libs.pluginId("android-application"))

            extensions.configure<ApplicationExtension> {
                compileSdk = libs.version("compileSdk").toInt()
                defaultConfig {
                    minSdk = libs.version("minSdk").toInt()
                    targetSdk = libs.version("targetSdk").toInt()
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

            configureKotlinCompiler(ApiStrictness.RELAXED)
            configureQuality()
            addAndroidUnitTestDependencies()
        }
}
