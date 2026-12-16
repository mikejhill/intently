plugins {
    alias(libs.plugins.intently.android.library)
    alias(libs.plugins.intently.android.compose)
}

android {
    namespace = "io.github.mikejhill.intently.feature.common"
}

dependencies {
    api(projects.intentlyCoreApplication)
    implementation(libs.androidx.core.ktx)
}
