plugins {
    alias(libs.plugins.workbench.android.library)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.platform.launcher"
}

dependencies {
    implementation(projects.activityWorkbenchCoreApplication)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(projects.activityWorkbenchCoreTesting)
}
