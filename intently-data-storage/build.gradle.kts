plugins {
    alias(libs.plugins.intently.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "io.github.mikejhill.intently.data.storage"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(projects.intentlyCoreApplication)
    // IntentlyDatabase is part of this module's API (the app opens it).
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(projects.intentlyCoreTesting)
}
