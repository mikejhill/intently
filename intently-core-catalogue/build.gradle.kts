plugins {
    alias(libs.plugins.intently.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.intentlyCoreIntent)
    api(libs.kotlinx.serialization.json)
}

// The repository's catalogue/ directory, so tests can check every contributed file.
tasks.withType<Test>().configureEach {
    val catalogueDir = rootProject.layout.projectDirectory.dir("catalogue")
    inputs.dir(catalogueDir).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("intently.catalogueDir", catalogueDir.asFile.absolutePath)
}
