plugins {
    alias(libs.plugins.intently.android.library)
}

android {
    namespace = "io.github.mikejhill.intently.platform.packages"
}

dependencies {
    implementation(projects.intentlyCoreApplication)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.core.ktx)
}
