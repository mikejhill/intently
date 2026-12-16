plugins {
    alias(libs.plugins.workbench.android.library)
    alias(libs.plugins.workbench.android.compose)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.feature.common"
}

dependencies {
    api(projects.activityWorkbenchCoreApplication)
    implementation(libs.androidx.core.ktx)
}
