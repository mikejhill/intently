plugins {
    alias(libs.plugins.intently.android.library)
    alias(libs.plugins.intently.android.compose)
}

android {
    namespace = "io.github.mikejhill.intently.feature.browse"
}

dependencies {
    implementation(projects.intentlyFeatureCommon)

    testImplementation(projects.intentlyCoreTesting)
}
