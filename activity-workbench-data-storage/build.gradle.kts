plugins {
    alias(libs.plugins.workbench.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.data.storage"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(projects.activityWorkbenchCoreApplication)
    // WorkbenchDatabase is part of this module's API (the app opens it).
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(projects.activityWorkbenchCoreTesting)
}
