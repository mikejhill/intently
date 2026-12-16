plugins {
    `kotlin-dsl`
}

group = "io.github.mikejhill.intently"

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
            id = "intently.jvm.library"
            implementationClass = "io.github.mikejhill.intently.build.logic.JvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "intently.android.library"
            implementationClass = "io.github.mikejhill.intently.build.logic.AndroidLibraryConventionPlugin"
        }
        register("androidApplication") {
            id = "intently.android.application"
            implementationClass = "io.github.mikejhill.intently.build.logic.AndroidApplicationConventionPlugin"
        }
        register("androidCompose") {
            id = "intently.android.compose"
            implementationClass = "io.github.mikejhill.intently.build.logic.AndroidComposeConventionPlugin"
        }
    }
}
