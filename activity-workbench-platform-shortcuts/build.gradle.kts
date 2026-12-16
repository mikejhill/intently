plugins {
    alias(libs.plugins.workbench.android.library)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.platform.shortcuts"
}

dependencies {
    implementation(projects.activityWorkbenchCoreApplication)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
