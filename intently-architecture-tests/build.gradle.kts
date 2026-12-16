plugins {
    alias(libs.plugins.intently.jvm.library)
}

dependencies {
    testImplementation(libs.konsist)
}

tasks.named<Test>("test") {
    // Konsist reads the source tree, so the rules re-run whenever any module's sources change.
    inputs
        .files(
            rootProject.fileTree(rootDir) {
                include("**/src/**/*.kt")
                exclude("**/build/**")
            },
        ).withPathSensitivity(PathSensitivity.RELATIVE)
}
