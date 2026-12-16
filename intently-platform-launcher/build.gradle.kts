plugins {
    alias(libs.plugins.intently.android.library)
}

android {
    namespace = "io.github.mikejhill.intently.platform.launcher"
}

dependencies {
    implementation(projects.intentlyCoreApplication)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(projects.intentlyCoreTesting)
}
