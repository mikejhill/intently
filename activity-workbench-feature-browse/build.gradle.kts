plugins {
    alias(libs.plugins.workbench.android.library)
    alias(libs.plugins.workbench.android.compose)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.feature.browse"
}

dependencies {
    implementation(projects.activityWorkbenchFeatureCommon)

    testImplementation(projects.activityWorkbenchCoreTesting)
}
