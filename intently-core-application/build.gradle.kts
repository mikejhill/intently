plugins {
    alias(libs.plugins.intently.jvm.library)
}

dependencies {
    api(projects.intentlyCoreDomain)
    api(projects.intentlyCoreCatalogue)
    api(libs.kotlinx.coroutines.core)

    testImplementation(projects.intentlyCoreTesting)
}
