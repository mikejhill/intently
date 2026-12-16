plugins {
    alias(libs.plugins.workbench.jvm.library)
}

dependencies {
    api(projects.activityWorkbenchCoreDomain)
    api(projects.activityWorkbenchCoreCatalogue)
    api(libs.kotlinx.coroutines.core)

    testImplementation(projects.activityWorkbenchCoreTesting)
}
