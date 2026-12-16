plugins {
    alias(libs.plugins.workbench.android.library)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.platform.packages"
}

dependencies {
    implementation(projects.activityWorkbenchCoreApplication)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.core.ktx)
}
