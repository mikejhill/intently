plugins {
    `kotlin-dsl`
}

group = "io.github.mikejhill.activityworkbench"

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
    compileOnly(libs.ktlint.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "workbench.jvm.library"
            implementationClass = "io.github.mikejhill.activityworkbench.build.logic.JvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "workbench.android.library"
            implementationClass = "io.github.mikejhill.activityworkbench.build.logic.AndroidLibraryConventionPlugin"
        }
        register("androidApplication") {
            id = "workbench.android.application"
            implementationClass = "io.github.mikejhill.activityworkbench.build.logic.AndroidApplicationConventionPlugin"
        }
        register("androidCompose") {
            id = "workbench.android.compose"
            implementationClass = "io.github.mikejhill.activityworkbench.build.logic.AndroidComposeConventionPlugin"
        }
    }
}
